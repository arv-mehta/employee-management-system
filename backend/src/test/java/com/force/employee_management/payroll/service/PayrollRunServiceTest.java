package com.force.employee_management.payroll.service;

import com.force.employee_management.attendance.repository.AttendanceRepository;
import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.auth.entity.Role;
import com.force.employee_management.auth.entity.User;
import com.force.employee_management.auth.repository.UserRepository;
import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.common.exception.ResourceNotFoundException;
import com.force.employee_management.common.entity.Department;
import com.force.employee_management.employee.dto.EmployeeBankDetailsResponse;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.service.EmployeeBankDetailsService;
import com.force.employee_management.employee.repository.EmployeeRepository;
import com.force.employee_management.leave.repository.LeaveRequestRepository;
import com.force.employee_management.payroll.dto.PayrollRunLineUpdateRequest;
import com.force.employee_management.payroll.dto.PayrollRunRequest;
import com.force.employee_management.payroll.dto.PayslipResponse;
import com.force.employee_management.payroll.dto.EmployerProfileResponse;
import com.force.employee_management.payroll.entity.ComponentTaxTreatment;
import com.force.employee_management.payroll.entity.PayrollRun;
import com.force.employee_management.payroll.entity.PayrollRunLine;
import com.force.employee_management.payroll.entity.PayrollRunStatus;
import com.force.employee_management.payroll.entity.PayrollComponentCode;
import com.force.employee_management.payroll.entity.PayrollDeductionCode;
import com.force.employee_management.payroll.entity.PayrollDeductionRule;
import com.force.employee_management.payroll.entity.PayrollPolicy;
import com.force.employee_management.payroll.entity.PayrollPayDateRule;
import com.force.employee_management.payroll.entity.PayrollPayFrequency;
import com.force.employee_management.payroll.entity.PayrollProrationBasis;
import com.force.employee_management.payroll.entity.PayrollRuleBasis;
import com.force.employee_management.payroll.entity.PayrollRoundingMode;
import com.force.employee_management.payroll.entity.SalaryComponentCode;
import com.force.employee_management.payroll.entity.SalaryStructure;
import com.force.employee_management.payroll.repository.EmployerProfileRepository;
import com.force.employee_management.payroll.repository.PayrollPolicyRepository;
import com.force.employee_management.payroll.repository.PayrollRunLineRepository;
import com.force.employee_management.payroll.repository.PayrollRunRepository;
import com.force.employee_management.payroll.repository.SalaryStructureRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;
import java.util.EnumMap;
import java.util.Map;
import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PayrollRunServiceTest {

    private PayrollRunRepository runRepository;
    private PayrollRunLineRepository lineRepository;
    private UserRepository userRepository;
    private PayrollPolicyRepository policyRepository;
    private SalaryStructureRepository salaryStructureRepository;
    private EmployerProfileRepository employerProfileRepository;
    private EmployerProfileService employerProfileService;
    private EmployeeBankDetailsService bankDetailsService;
    private AuditLogService auditLogService;
    private PayrollRunService service;

    @BeforeEach
    void setUp() {
        runRepository = mock(PayrollRunRepository.class);
        lineRepository = mock(PayrollRunLineRepository.class);
        userRepository = mock(UserRepository.class);
        policyRepository = mock(PayrollPolicyRepository.class);
        salaryStructureRepository = mock(SalaryStructureRepository.class);
        employerProfileRepository = mock(EmployerProfileRepository.class);
        employerProfileService = mock(EmployerProfileService.class);
        bankDetailsService = mock(EmployeeBankDetailsService.class);
        auditLogService = mock(AuditLogService.class);
        service = new PayrollRunService(
                runRepository,
                lineRepository,
                policyRepository,
                salaryStructureRepository,
                employerProfileRepository,
                employerProfileService,
                mock(EmployeeRepository.class),
                mock(AttendanceRepository.class),
                mock(LeaveRequestRepository.class),
                bankDetailsService,
                userRepository,
                auditLogService,
                JsonMapper.builder().build()
        );
    }

    @Test
    void deletesDraftAndItsLinesWithAnAuditRecord() {
        PayrollRun run = new PayrollRun();
        run.setYear(2026);
        run.setMonth(11);
        when(runRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(run));

        service.deleteDraftRun(12L, "admin");

        var order = inOrder(lineRepository, runRepository, auditLogService);
        order.verify(lineRepository).deleteByRunId(12L);
        order.verify(runRepository).delete(run);
        order.verify(auditLogService).record("admin", AuditEntityType.PAYROLL_RUN, 12L,
                "PAYROLL_RUN_DRAFT_DELETED", Map.of("year", 2026, "month", 11));
    }

    @Test
    void rejectsDeletingFinalizedOrMissingRun() {
        PayrollRun finalized = new PayrollRun();
        finalized.setStatus(PayrollRunStatus.FINALIZED);
        when(runRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(finalized));
        when(runRepository.findByIdForUpdate(13L)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.deleteDraftRun(12L, "admin"));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteDraftRun(13L, "admin"));
        verify(lineRepository, never()).deleteByRunId(any());
        verify(runRepository, never()).delete(any());
        verifyNoInteractions(auditLogService);
    }

    @Test
    void rejectsDuplicateMonthlyRun() {
        PayrollRunRequest request = new PayrollRunRequest();
        request.setYear(2026);
        request.setMonth(11);
        request.setPayoutDate(LocalDate.of(2026, 11, 30));
        when(runRepository.findByYearAndMonth(2026, 11)).thenReturn(Optional.of(new PayrollRun()));

        assertThrows(BusinessException.class, () -> service.createRun(request, "admin"));
        verify(runRepository, never()).saveAndFlush(any());
    }

    @Test
    void finalizationSnapshotsStayUnchangedWhenSourcesChange() {
        PayrollRun run = new PayrollRun();
        ReflectionTestUtils.setField(run, "id", 12L);
        run.setYear(2026);
        run.setMonth(11);
        run.setPeriodStart(LocalDate.of(2026, 11, 1));
        run.setPeriodEnd(LocalDate.of(2026, 11, 30));
        run.setPayoutDate(LocalDate.of(2026, 11, 30));
        run.setPolicyId(3L);
        PayrollPolicy policy = new PayrollPolicy();
        ReflectionTestUtils.setField(policy, "id", 3L);
        policy.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        policy.setPayrollOwnerConfirmed(true);
        policy.setPayFrequency(PayrollPayFrequency.MONTHLY);
        policy.setPayDateRule(PayrollPayDateRule.LAST_CALENDAR_DAY);
        policy.setCurrency("INR");
        policy.setProrationBasis(PayrollProrationBasis.CALENDAR_DAYS);
        policy.setRoundingMode(PayrollRoundingMode.HALF_UP);
        Map<PayrollComponentCode, ComponentTaxTreatment> treatments = new EnumMap<>(PayrollComponentCode.class);
        for (PayrollComponentCode code : PayrollComponentCode.values()) treatments.put(code, ComponentTaxTreatment.TAXABLE);
        policy.setComponentTreatments(treatments);
        Employee employee = new Employee();
        employee.setId(7L);
        employee.setEmployeeCode("EMP-7");
        employee.setFullName("Original Name");
        employee.setDesignation("Supervisor");
        employee.setDepartment(Department.CONSTRUCTION);
        employee.setDateOfJoining(LocalDate.of(2020, 1, 1));
        SalaryStructure structure = new SalaryStructure();
        ReflectionTestUtils.setField(structure, "id", 5L);
        structure.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        structure.setComponents(Map.of(SalaryComponentCode.BASIC, new BigDecimal("30000.00")));
        PayrollRunLine line = new PayrollRunLine();
        ReflectionTestUtils.setField(line, "id", 44L);
        line.setPayrollRun(run);
        line.setEmployee(employee);
        line.setPaidDays(new BigDecimal("30.00"));
        line.setReviewed(true);
        line.setAttendanceSummaryJson("""
                {"presentDays":30,"halfDays":0,"absentDays":0,"attendanceLeaveDays":0,"holidayDays":0,"approvedLeaveDays":0}
                """);
        EmployeeBankDetailsResponse bank = new EmployeeBankDetailsResponse();
        bank.setPayrollReady(true);
        bank.setAccountNumber("******1234");

        when(runRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(run));
        when(runRepository.findById(12L)).thenReturn(Optional.of(run));
        when(policyRepository.findById(3L)).thenReturn(Optional.of(policy));
        when(policyRepository.findAllByOrderByEffectiveFromDesc()).thenReturn(List.of(policy));
        when(employerProfileRepository.existsById(any())).thenReturn(true);
        when(employerProfileService.getProfileForEdit()).thenReturn(new EmployerProfileResponse(
                "Original Employer", null, "Address", "City", "State", "123456",
                null, null, null, null, null, null, null));
        when(salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(7L)).thenReturn(List.of(structure));
        when(lineRepository.findByPayrollRunIdOrderByEmployeeFullNameAsc(12L)).thenReturn(List.of(line));
        when(bankDetailsService.getEmployeeBankDetails(7L)).thenReturn(bank);
        when(lineRepository.findById(44L)).thenReturn(Optional.of(line));

        structure.setEffectiveFrom(LocalDate.of(2026, 11, 11));
        BusinessException coverageError = assertThrows(BusinessException.class,
                () -> service.finalizeRun(12L, "admin"));
        assertTrue(coverageError.getMessage().contains("Salary structure gap exists during the pay period"));
        assertFalse(coverageError.getMessage().contains("negative"));
        structure.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        structure.setComponents(Map.of(
                SalaryComponentCode.BASIC, new BigDecimal("999999999999.99"),
                SalaryComponentCode.HRA, new BigDecimal("100.00")));
        assertThrows(BusinessException.class, () -> service.finalizeRun(12L, "admin"));
        verify(runRepository, never()).save(run);
        structure.setComponents(Map.of(SalaryComponentCode.BASIC, new BigDecimal("30000.00")));
        service.finalizeRun(12L, "admin");
        PayslipResponse before = service.getAdminPayslip(12L, 44L);
        employee.setFullName("Changed Name");
        structure.setComponents(Map.of(SalaryComponentCode.BASIC, new BigDecimal("50000.00")));
        when(employerProfileService.getProfileForEdit()).thenReturn(new EmployerProfileResponse(
                "Changed Employer", null, "Address", "City", "State", "123456",
                null, null, null, null, null, null, null));
        PayslipResponse after = service.getAdminPayslip(12L, 44L);

        assertEquals(PayrollRunStatus.FINALIZED, run.getStatus());
        assertEquals(before, after);
        assertEquals("Original Name", after.employee().fullName());
        assertEquals("Original Employer", after.employer().companyName());
        assertEquals(new BigDecimal("30000.00"), after.grossEarnings());
        assertTrue(after.employee().maskedAccountNumber().endsWith("1234"));
        assertThrows(BusinessException.class, () -> service.deleteDraftRun(12L, "admin"));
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
    void onlyProratesMarkedComponentsForMidMonthJoinersAndSalaryChanges() {
        PayrollPolicy policy = new PayrollPolicy();
        policy.setProrationBasis(PayrollProrationBasis.CALENDAR_DAYS);
        policy.setComponentProration(Map.of(PayrollComponentCode.HRA, true));
        Employee employee = new Employee();
        employee.setDateOfJoining(LocalDate.of(2026, 11, 16));
        SalaryStructure first = new SalaryStructure();
        first.setEffectiveFrom(LocalDate.of(2026, 11, 16));
        first.setEffectiveTo(LocalDate.of(2026, 11, 20));
        first.setComponents(Map.of(
                SalaryComponentCode.BASIC, new BigDecimal("30000"),
                SalaryComponentCode.HRA, new BigDecimal("12000")));
        SalaryStructure latest = new SalaryStructure();
        latest.setEffectiveFrom(LocalDate.of(2026, 11, 21));
        latest.setComponents(Map.of(
                SalaryComponentCode.BASIC, new BigDecimal("40000"),
                SalaryComponentCode.HRA, new BigDecimal("18000")));

        var totals = service.getStructureTotals(employee, List.of(latest, first),
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), policy);
        assertEquals(0, new BigDecimal("40000").compareTo(totals.components().get(SalaryComponentCode.BASIC)));
        assertEquals(0, new BigDecimal("8000").compareTo(totals.components().get(SalaryComponentCode.HRA)));

        policy.setProrationBasis(PayrollProrationBasis.NONE);
        var noProration = service.getStructureTotals(employee, List.of(latest, first),
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), policy);
        assertEquals(0, new BigDecimal("18000").compareTo(noProration.components().get(SalaryComponentCode.HRA)));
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

    @Test
    void appliesPercentageRulesToGrossAfterLossOfPayWithoutDoubleProration() {
        PayrollPolicy policy = new PayrollPolicy();
        policy.setLopProrationEnabled(true);
        policy.setComponentProration(Map.of(
                PayrollComponentCode.BASIC, true,
                PayrollComponentCode.EMPLOYEE_PF, true,
                PayrollComponentCode.PROFESSIONAL_TAX, true));
        PayrollDeductionRule percentage = new PayrollDeductionRule();
        percentage.setEnabled(true);
        percentage.setBasis(PayrollRuleBasis.PERCENT_OF_GROSS);
        percentage.setRatePercent(new BigDecimal("10"));
        PayrollDeductionRule fixed = new PayrollDeductionRule();
        fixed.setEnabled(true);
        fixed.setBasis(PayrollRuleBasis.FIXED_AMOUNT);
        fixed.setFixedAmount(new BigDecimal("200"));
        policy.setDeductionRules(Map.of(
                PayrollDeductionCode.EMPLOYEE_PF, percentage,
                PayrollDeductionCode.PROFESSIONAL_TAX, fixed));
        Map<SalaryComponentCode, BigDecimal> amounts = new EnumMap<>(SalaryComponentCode.class);
        amounts.put(SalaryComponentCode.BASIC, new BigDecimal("30000"));

        service.applyPeriodAdjustments(amounts, policy, new BigDecimal("15"), new BigDecimal("30"));

        assertEquals(0, new BigDecimal("15000").compareTo(amounts.get(SalaryComponentCode.BASIC)));
        assertEquals(0, new BigDecimal("1500").compareTo(amounts.get(SalaryComponentCode.EMPLOYEE_PF)));
        assertEquals(0, new BigDecimal("100").compareTo(amounts.get(SalaryComponentCode.PROFESSIONAL_TAX)));
    }
}
