package com.force.employee_management.payroll.service;

import com.force.employee_management.attendance.repository.AttendanceRepository;
import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.auth.entity.Role;
import com.force.employee_management.auth.entity.User;
import com.force.employee_management.auth.repository.UserRepository;
import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.common.exception.ResourceNotFoundException;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.service.EmployeeBankDetailsService;
import com.force.employee_management.employee.repository.EmployeeRepository;
import com.force.employee_management.leave.repository.LeaveRequestRepository;
import com.force.employee_management.payroll.dto.PayrollRunLineUpdateRequest;
import com.force.employee_management.payroll.entity.PayrollRun;
import com.force.employee_management.payroll.entity.PayrollRunLine;
import com.force.employee_management.payroll.entity.PayrollRunStatus;
import com.force.employee_management.payroll.entity.PayrollComponentCode;
import com.force.employee_management.payroll.entity.PayrollDeductionCode;
import com.force.employee_management.payroll.entity.PayrollDeductionRule;
import com.force.employee_management.payroll.entity.PayrollPolicy;
import com.force.employee_management.payroll.entity.PayrollProrationBasis;
import com.force.employee_management.payroll.entity.PayrollRuleBasis;
import com.force.employee_management.payroll.entity.SalaryComponentCode;
import com.force.employee_management.payroll.repository.EmployerProfileRepository;
import com.force.employee_management.payroll.repository.PayrollPolicyRepository;
import com.force.employee_management.payroll.repository.PayrollRunLineRepository;
import com.force.employee_management.payroll.repository.PayrollRunRepository;
import com.force.employee_management.payroll.repository.SalaryStructureRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;
import java.util.EnumMap;
import java.util.Map;
import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PayrollRunServiceTest {

    private PayrollRunRepository runRepository;
    private PayrollRunLineRepository lineRepository;
    private UserRepository userRepository;
    private PayrollRunService service;

    @BeforeEach
    void setUp() {
        runRepository = mock(PayrollRunRepository.class);
        lineRepository = mock(PayrollRunLineRepository.class);
        userRepository = mock(UserRepository.class);
        service = new PayrollRunService(
                runRepository,
                lineRepository,
                mock(PayrollPolicyRepository.class),
                mock(SalaryStructureRepository.class),
                mock(EmployerProfileRepository.class),
                mock(EmployerProfileService.class),
                mock(EmployeeRepository.class),
                mock(AttendanceRepository.class),
                mock(LeaveRequestRepository.class),
                mock(EmployeeBankDetailsService.class),
                userRepository,
                mock(AuditLogService.class),
                JsonMapper.builder().build()
        );
    }

    @Test
    void finalizedRunCannotBeChanged() {
        PayrollRun run = new PayrollRun();
        run.setStatus(PayrollRunStatus.FINALIZED);
        when(runRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(run));

        assertThrows(
                BusinessException.class,
                () -> service.updateLine(12L, 7L, new PayrollRunLineUpdateRequest())
        );
        verify(lineRepository, never()).findByPayrollRunIdAndEmployeeId(12L, 7L);
    }

    @Test
    void employeeCannotReadAnotherEmployeesPayslip() {
        Employee authenticatedEmployee = new Employee();
        authenticatedEmployee.setId(7L);
        User user = new User();
        user.setRole(Role.EMPLOYEE);
        user.setEmployee(authenticatedEmployee);

        Employee otherEmployee = new Employee();
        otherEmployee.setId(8L);
        PayrollRun finalizedRun = new PayrollRun();
        finalizedRun.setStatus(PayrollRunStatus.FINALIZED);
        PayrollRunLine line = new PayrollRunLine();
        line.setEmployee(otherEmployee);
        line.setPayrollRun(finalizedRun);

        when(userRepository.findByUsername("employee")).thenReturn(Optional.of(user));
        when(lineRepository.findById(44L)).thenReturn(Optional.of(line));

        assertThrows(ResourceNotFoundException.class, () -> service.getMyPayslip(44L, "employee"));
    }

    @Test
    void appliesLossOfPayOnlyToExplicitlyProratableComponents() {
        PayrollPolicy policy = new PayrollPolicy();
        policy.setLopProrationEnabled(true);
        policy.setComponentProration(Map.of(
                PayrollComponentCode.BASIC, true,
                PayrollComponentCode.HRA, false
        ));
        Map<SalaryComponentCode, BigDecimal> amounts = new EnumMap<>(SalaryComponentCode.class);
        amounts.put(SalaryComponentCode.BASIC, new BigDecimal("30000.00"));
        amounts.put(SalaryComponentCode.HRA, new BigDecimal("10000.00"));

        PayrollRunService.applyLossOfPayProration(
                amounts, new BigDecimal("15"), new BigDecimal("30"), policy
        );

        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("15000.0000000000"),
                amounts.get(SalaryComponentCode.BASIC));
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("10000.00"),
                amounts.get(SalaryComponentCode.HRA));
    }

    @Test
    void fixedThirtyDayBasisDistributesAFullMonthAcrossCalendarDays() {
        PayrollPolicy policy = new PayrollPolicy();
        policy.setProrationBasis(PayrollProrationBasis.FIXED_30_DAYS);
        BigDecimal weight = BigDecimal.ZERO;
        for (int day = 1; day <= 31; day++) {
            weight = weight.add(PayrollRunService.salaryDayWeight(
                    LocalDate.of(2026, 1, day), policy
            ));
        }

        org.junit.jupiter.api.Assertions.assertTrue(
                weight.subtract(new BigDecimal("30")).abs().compareTo(new BigDecimal("0.000000001")) < 0
        );
    }

    @Test
    void fixedDeductionRuleUsesGrossForItsThreshold() {
        PayrollPolicy policy = new PayrollPolicy();
        PayrollDeductionRule rule = new PayrollDeductionRule();
        rule.setEnabled(true);
        rule.setBasis(PayrollRuleBasis.FIXED_AMOUNT);
        rule.setFixedAmount(new BigDecimal("200.00"));
        rule.setThresholdAmount(new BigDecimal("30000.00"));
        policy.setDeductionRules(Map.of(PayrollDeductionCode.PROFESSIONAL_TAX, rule));
        Map<SalaryComponentCode, BigDecimal> amounts = new EnumMap<>(SalaryComponentCode.class);
        amounts.put(SalaryComponentCode.PROFESSIONAL_TAX, BigDecimal.ZERO);

        service.applyConfiguredRules(amounts, policy, new BigDecimal("25000"), new BigDecimal("25000"));
        org.junit.jupiter.api.Assertions.assertEquals(BigDecimal.ZERO,
                amounts.get(SalaryComponentCode.PROFESSIONAL_TAX));

        service.applyConfiguredRules(amounts, policy, new BigDecimal("25000"), new BigDecimal("35000"));
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("200.00"),
                amounts.get(SalaryComponentCode.PROFESSIONAL_TAX));
    }
}
