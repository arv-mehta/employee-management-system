package com.force.employee_management.payroll.service;

import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.payroll.dto.PayrollConfigurationStatus;
import com.force.employee_management.payroll.dto.PayrollDeductionRuleRequest;
import com.force.employee_management.payroll.dto.PayrollPolicyRequest;
import com.force.employee_management.payroll.dto.PayrollPolicyResponse;
import com.force.employee_management.payroll.entity.ComponentTaxTreatment;
import com.force.employee_management.payroll.entity.EmployerProfile;
import com.force.employee_management.payroll.entity.PayrollPayDateRule;
import com.force.employee_management.payroll.entity.PayrollPayFrequency;
import com.force.employee_management.payroll.entity.PayrollPolicy;
import com.force.employee_management.payroll.entity.PayrollProrationBasis;
import com.force.employee_management.payroll.entity.PayrollRoundingMode;
import com.force.employee_management.payroll.entity.PayrollRuleBasis;
import com.force.employee_management.payroll.repository.EmployerProfileRepository;
import com.force.employee_management.payroll.repository.PayrollPolicyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PayrollPolicyServiceTest {

    @Mock
    private PayrollPolicyRepository policyRepository;
    @Mock
    private EmployerProfileRepository employerProfileRepository;
    @Mock
    private AuditLogService auditLogService;

    private PayrollPolicyService service;

    @BeforeEach
    void setUp() {
        service = new PayrollPolicyService(
                policyRepository,
                employerProfileRepository,
                auditLogService
        );
    }

    @Test
    void createsConfirmedEffectiveVersionAndKeepsOptionalRulesDisabled() {
        PayrollPolicy previous = new PayrollPolicy();
        previous.setEffectiveFrom(LocalDate.of(2027, 1, 1));
        LocalDate newStart = LocalDate.of(2028, 1, 1);
        when(policyRepository.findAllByOrderByEffectiveFromDesc()).thenReturn(List.of(previous));
        when(employerProfileRepository.findByIdForUpdate(EmployerProfile.SINGLETON_ID))
                .thenReturn(Optional.of(new EmployerProfile()));
        when(policyRepository.save(any(PayrollPolicy.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PayrollPolicyResponse response = service.createPolicyVersion(
                request(newStart, Map.of()),
                "admin"
        );

        assertEquals(newStart.minusDays(1), previous.getEffectiveTo());
        assertTrue(response.payrollOwnerConfirmed());
        assertEquals("INR", response.currency());
        assertFalse(response.deductionRules().get("TDS").enabled());
        assertEquals(0, BigDecimal.ZERO.compareTo(response.deductionRules().get("TDS").ratePercent()));
        assertEquals(
                ComponentTaxTreatment.NOT_CONFIGURED,
                response.componentTreatments().get("HRA")
        );
        verify(auditLogService).record(
                eq("admin"),
                eq(AuditEntityType.PAYROLL_POLICY),
                isNull(),
                eq("PAYROLL_POLICY_CREATED"),
                anyMap()
        );
    }

    @Test
    void validatesEnabledRulesAndDoesNotSaveInvalidPolicy() {
        PayrollDeductionRuleRequest invalidRule = new PayrollDeductionRuleRequest();
        invalidRule.setEnabled(true);
        invalidRule.setBasis(PayrollRuleBasis.PERCENT_OF_BASIC);
        invalidRule.setRatePercent(BigDecimal.ZERO);
        when(policyRepository.findAllByOrderByEffectiveFromDesc()).thenReturn(List.of());
        when(employerProfileRepository.findByIdForUpdate(EmployerProfile.SINGLETON_ID))
                .thenReturn(Optional.of(new EmployerProfile()));

        PayrollPolicyRequest request = request(
                LocalDate.of(2028, 1, 1),
                Map.of("EMPLOYEE_PF", invalidRule)
        );

        assertThrows(BusinessException.class, () -> service.createPolicyVersion(request, "admin"));
        verify(policyRepository, never()).save(any());
        verify(auditLogService, never()).record(anyString(), any(), any(), anyString(), anyMap());
    }

    @Test
    void rejectsRuleAmountsThatOverflowTheMoneyColumn() {
        PayrollDeductionRuleRequest rule = new PayrollDeductionRuleRequest();
        rule.setThresholdAmount(new BigDecimal("1E+12"));
        when(policyRepository.findAllByOrderByEffectiveFromDesc()).thenReturn(List.of());
        when(employerProfileRepository.findByIdForUpdate(EmployerProfile.SINGLETON_ID))
                .thenReturn(Optional.of(new EmployerProfile()));

        assertThrows(BusinessException.class, () -> service.createPolicyVersion(
                request(LocalDate.of(2028, 1, 1), Map.of("EMPLOYEE_PF", rule)), "admin"));
        verify(policyRepository, never()).save(any());
    }

    @Test
    void storesExplicitlyConfiguredRuleWithoutApplyingIt() {
        PayrollDeductionRuleRequest rule = new PayrollDeductionRuleRequest();
        rule.setEnabled(true);
        rule.setBasis(PayrollRuleBasis.PERCENT_OF_BASIC);
        rule.setRatePercent(new BigDecimal("12.0000"));
        rule.setThresholdAmount(new BigDecimal("15000.00"));
        rule.setCapAmount(new BigDecimal("2000.00"));
        when(policyRepository.findAllByOrderByEffectiveFromDesc()).thenReturn(List.of());
        when(employerProfileRepository.findByIdForUpdate(EmployerProfile.SINGLETON_ID))
                .thenReturn(Optional.of(new EmployerProfile()));
        when(policyRepository.save(any(PayrollPolicy.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PayrollPolicyResponse response = service.createPolicyVersion(
                request(LocalDate.of(2028, 1, 1), Map.of("EMPLOYEE_PF", rule)),
                "admin"
        );

        assertTrue(response.deductionRules().get("EMPLOYEE_PF").enabled());
        assertEquals(0, new BigDecimal("12.0000").compareTo(
                response.deductionRules().get("EMPLOYEE_PF").ratePercent()
        ));
        assertEquals(0, new BigDecimal("15000.00").compareTo(
                response.deductionRules().get("EMPLOYEE_PF").thresholdAmount()
        ));
    }

    @Test
    void reportsMissingEmployerAndPolicyConfiguration() {
        when(employerProfileRepository.findById(EmployerProfile.SINGLETON_ID)).thenReturn(Optional.empty());
        when(policyRepository.findAllByOrderByEffectiveFromDesc()).thenReturn(List.of());

        PayrollConfigurationStatus status = service.getConfigurationStatus();

        assertFalse(status.employerProfileConfigured());
        assertEquals("MISSING", status.policyState());
        assertFalse(status.hasCurrentPolicy());
        assertFalse(status.readyForPayrollPreview());
        assertEquals(List.of("employerProfile"), status.missingEmployerFields());
    }

    @Test
    void requiresEmployerProfileBeforeCreatingPolicyVersion() {
        when(employerProfileRepository.findByIdForUpdate(EmployerProfile.SINGLETON_ID))
                .thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.createPolicyVersion(
                request(LocalDate.of(2028, 1, 1), Map.of()),
                "admin"
        ));
        verify(policyRepository, never()).save(any());
    }

    private PayrollPolicyRequest request(
            LocalDate effectiveFrom,
            Map<String, PayrollDeductionRuleRequest> rules
    ) {
        PayrollPolicyRequest request = new PayrollPolicyRequest();
        request.setEffectiveFrom(effectiveFrom);
        request.setPayFrequency(PayrollPayFrequency.MONTHLY);
        request.setPayDateRule(PayrollPayDateRule.LAST_WORKING_DAY);
        request.setCurrency("INR");
        request.setProrationBasis(PayrollProrationBasis.CALENDAR_DAYS);
        request.setRoundingMode(PayrollRoundingMode.HALF_UP);
        request.setLopProrationEnabled(false);
        request.setPayrollOwnerConfirmed(true);
        request.setComponentTreatments(Map.of("BASIC", ComponentTaxTreatment.TAXABLE));
        request.setDeductionRules(rules);
        return request;
    }
}
