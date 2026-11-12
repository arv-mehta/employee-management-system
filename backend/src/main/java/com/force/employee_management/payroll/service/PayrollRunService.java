package com.force.employee_management.payroll.service;

import com.force.employee_management.attendance.entity.Attendance;
import com.force.employee_management.attendance.repository.AttendanceRepository;
import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.auth.entity.Role;
import com.force.employee_management.auth.entity.User;
import com.force.employee_management.auth.repository.UserRepository;
import com.force.employee_management.common.entity.AttendanceStatus;
import com.force.employee_management.common.entity.EmployeeStatus;
import com.force.employee_management.common.entity.LeaveStatus;
import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.common.exception.ResourceNotFoundException;
import com.force.employee_management.employee.dto.EmployeeBankDetailsResponse;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.repository.EmployeeRepository;
import com.force.employee_management.employee.service.EmployeeBankDetailsService;
import com.force.employee_management.leave.entity.LeaveRequest;
import com.force.employee_management.leave.repository.LeaveRequestRepository;
import com.force.employee_management.payroll.dto.AttendancePayrollSummary;
import com.force.employee_management.payroll.dto.EmployerProfileResponse;
import com.force.employee_management.payroll.dto.PayrollRunLineResponse;
import com.force.employee_management.payroll.dto.PayrollRunLineUpdateRequest;
import com.force.employee_management.payroll.dto.PayrollRunRequest;
import com.force.employee_management.payroll.dto.PayrollRunResponse;
import com.force.employee_management.payroll.dto.PayslipComponentSnapshot;
import com.force.employee_management.payroll.dto.PayslipEmployeeSnapshot;
import com.force.employee_management.payroll.dto.PayslipEmployerSnapshot;
import com.force.employee_management.payroll.dto.PayslipPayPeriodSnapshot;
import com.force.employee_management.payroll.dto.PayslipResponse;
import com.force.employee_management.payroll.entity.ComponentTaxTreatment;
import com.force.employee_management.payroll.entity.PayrollComponentCode;
import com.force.employee_management.payroll.entity.PayrollDeductionCode;
import com.force.employee_management.payroll.entity.PayrollDeductionRule;
import com.force.employee_management.payroll.entity.PayrollPayDateRule;
import com.force.employee_management.payroll.entity.PayrollPayFrequency;
import com.force.employee_management.payroll.entity.PayrollPolicy;
import com.force.employee_management.payroll.entity.PayrollProrationBasis;
import com.force.employee_management.payroll.entity.PayrollRoundingMode;
import com.force.employee_management.payroll.entity.PayrollRuleBasis;
import com.force.employee_management.payroll.entity.PayrollRun;
import com.force.employee_management.payroll.entity.PayrollRunLine;
import com.force.employee_management.payroll.entity.PayrollRunStatus;
import com.force.employee_management.payroll.entity.SalaryComponentCategory;
import com.force.employee_management.payroll.entity.SalaryComponentCode;
import com.force.employee_management.payroll.entity.SalaryStructure;
import com.force.employee_management.payroll.repository.EmployerProfileRepository;
import com.force.employee_management.payroll.repository.PayrollPolicyRepository;
import com.force.employee_management.payroll.repository.PayrollRunLineRepository;
import com.force.employee_management.payroll.repository.PayrollRunRepository;
import com.force.employee_management.payroll.repository.SalaryStructureRepository;
import com.force.employee_management.payroll.service.EmployerProfileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class PayrollRunService {

    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final List<SalaryComponentCode> VARIABLE_EARNINGS =
            Arrays.stream(SalaryComponentCode.values())
                    .filter(code -> code.getCategory() == SalaryComponentCategory.VARIABLE_EARNING)
                    .toList();

    private final PayrollRunRepository runRepository;
    private final PayrollRunLineRepository lineRepository;
    private final PayrollPolicyRepository policyRepository;
    private final SalaryStructureRepository salaryStructureRepository;
    private final EmployerProfileRepository employerProfileRepository;
    private final EmployerProfileService employerProfileService;
    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeBankDetailsService bankDetailsService;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final JsonMapper jsonMapper;

    public PayrollRunService(
            PayrollRunRepository runRepository,
            PayrollRunLineRepository lineRepository,
            PayrollPolicyRepository policyRepository,
            SalaryStructureRepository salaryStructureRepository,
            EmployerProfileRepository employerProfileRepository,
            EmployerProfileService employerProfileService,
            EmployeeRepository employeeRepository,
            AttendanceRepository attendanceRepository,
            LeaveRequestRepository leaveRequestRepository,
            EmployeeBankDetailsService bankDetailsService,
            UserRepository userRepository,
            AuditLogService auditLogService,
            JsonMapper jsonMapper
    ) {
        this.runRepository = runRepository;
        this.lineRepository = lineRepository;
        this.policyRepository = policyRepository;
        this.salaryStructureRepository = salaryStructureRepository;
        this.employerProfileRepository = employerProfileRepository;
        this.employerProfileService = employerProfileService;
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.bankDetailsService = bankDetailsService;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.jsonMapper = jsonMapper;
    }

    @Transactional
    public PayrollRunResponse createRun(PayrollRunRequest request, String actorUsername) {
        YearMonth yearMonth = YearMonth.of(request.getYear(), request.getMonth());
        LocalDate periodStart = yearMonth.atDay(1);
        LocalDate periodEnd = yearMonth.atEndOfMonth();
        if (request.getPayoutDate().isBefore(periodStart)) {
            throw new BusinessException("Payout date cannot be before the pay period starts");
        }
        if (runRepository.findByYearAndMonth(request.getYear(), request.getMonth()).isPresent()) {
            throw new BusinessException("A payroll run already exists for this month");
        }

        PayrollRun run = new PayrollRun();
        run.setYear(request.getYear());
        run.setMonth(request.getMonth());
        run.setPeriodStart(periodStart);
        run.setPeriodEnd(periodEnd);
        run.setPayoutDate(request.getPayoutDate());
        run.setCreatedBy(actorUsername);
        PayrollPolicy selectedPolicy = currentPolicy(periodEnd).orElse(null);
        if (selectedPolicy != null) run.setPolicyId(selectedPolicy.getId());
        PayrollRun saved;
        try {
            saved = runRepository.saveAndFlush(run);
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessException("A payroll run already exists for this month");
        }

        List<Employee> activeEmployees = employeeRepository.findAllByEmploymentStatus(EmployeeStatus.ACTIVE);
        for (Employee employee : activeEmployees) {
            if (employee.getDateOfJoining().isAfter(periodEnd)) continue;
            PayrollRunLine line = new PayrollRunLine();
            line.setPayrollRun(saved);
            line.setEmployee(employee);
            line.setAttendanceSummaryJson(writeJson(attendanceSummary(employee, periodStart, periodEnd)));
            line.setApprovedLeaveDays(approvedLeaveDays(employee, periodStart, periodEnd));
            BigDecimal defaultPaidDays = employeePeriodBasis(
                    employee, periodStart, periodEnd, selectedPolicy
            );
            line.setPaidDays(defaultPaidDays);
            line.setLossOfPayDays(ZERO);
            line.setVariableEarningsJson(writeJson(defaultVariableEarnings(
                    employee, periodStart, periodEnd, selectedPolicy
            )));
            line.setManualDeductionsJson(writeJson(defaultManualDeductions(
                    employee, periodStart, periodEnd, selectedPolicy
            )));
            line.setReviewed(false);
            lineRepository.save(line);
        }

        PayrollPolicy policy = policyForRun(saved).orElse(null);
        for (PayrollRunLine line : lineRepository.findByPayrollRunIdOrderByEmployeeFullNameAsc(saved.getId())) {
            calculateAndStorePreview(saved, line, policy);
        }

        auditLogService.record(
                actorUsername,
                AuditEntityType.PAYROLL_RUN,
                saved.getId(),
                "PAYROLL_RUN_CREATED",
                Map.of("year", saved.getYear(), "month", saved.getMonth())
        );
        return getRun(saved.getId());
    }

    @Transactional
    public PayrollRunResponse previewRun(Long runId) {
        PayrollRun run = getDraftRunForUpdate(runId);
        PayrollPolicy policy = policyForRun(run).orElse(null);
        for (PayrollRunLine line : lineRepository.findByPayrollRunIdOrderByEmployeeFullNameAsc(runId)) {
            calculateAndStorePreview(run, line, policy);
        }
        return getRun(runId);
    }

    @Transactional
    public void deleteDraftRun(Long runId, String actorUsername) {
        PayrollRun run = getDraftRunForUpdate(runId);
        lineRepository.deleteByRunId(runId);
        runRepository.delete(run);
        auditLogService.record(
                actorUsername,
                AuditEntityType.PAYROLL_RUN,
                runId,
                "PAYROLL_RUN_DRAFT_DELETED",
                Map.of("year", run.getYear(), "month", run.getMonth())
        );
    }

    @Transactional
    public PayrollRunResponse updateLine(
            Long runId,
            Long employeeId,
            PayrollRunLineUpdateRequest request
    ) {
        PayrollRun run = getDraftRunForUpdate(runId);
        PayrollRunLine line = lineRepository.findByPayrollRunIdAndEmployeeId(runId, employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee is not part of this payroll run"));
        PayrollPolicy policy = policyForRun(run).orElse(null);
        BigDecimal maxDays = employeePeriodBasis(
                line.getEmployee(), run.getPeriodStart(), run.getPeriodEnd(), policy
        );
        validateDays(request.getPaidDays(), request.getLossOfPayDays(), maxDays);
        line.setPaidDays(request.getPaidDays().setScale(2));
        line.setLossOfPayDays(request.getLossOfPayDays().setScale(2));
        line.setReviewed(request.isReviewed());
        line.setVariableEarningsJson(writeJson(validateAmounts(
                request.getVariableEarnings(),
                SalaryComponentCategory.VARIABLE_EARNING,
                "variable earning"
        )));
        line.setManualDeductionsJson(writeJson(validateAmounts(
                request.getManualDeductions(),
                SalaryComponentCategory.EMPLOYEE_DEDUCTION,
                "manual deduction"
        )));
        lineRepository.save(line);
        calculateAndStorePreview(run, line, policy);
        return getRun(runId);
    }

    @Transactional
    public PayrollRunResponse finalizeRun(Long runId, String actorUsername) {
        PayrollRun run = getDraftRunForUpdate(runId);
        PayrollPolicy policy = policyForRun(run)
                .orElseThrow(() -> new BusinessException("A payroll policy must cover the entire pay period"));
        List<String> globalWarnings = runWarnings(run, policy);
        if (!globalWarnings.isEmpty()) {
            throw new BusinessException(String.join("; ", globalWarnings));
        }

        List<PayrollRunLine> lines = lineRepository.findByPayrollRunIdOrderByEmployeeFullNameAsc(runId);
        if (lines.isEmpty()) {
            throw new BusinessException("Payroll run has no eligible employees");
        }
        LocalDateTime finalizedAt = LocalDateTime.now();
        run.setFinalizedBy(actorUsername);
        run.setFinalizedAt(finalizedAt);
        for (PayrollRunLine line : lines) {
            if (!line.isReviewed()) {
                throw new BusinessException("Review attendance and pay-day inputs for every employee before finalizing");
            }
            List<String> warnings = lineWarnings(run, line, policy);
            List<String> blockingWarnings = warnings.stream()
                    .filter(warning -> warning.startsWith("Missing salary structure")
                    || warning.startsWith("Salary structure gap")
                    || warning.startsWith("Overlapping salary structures")
                    || warning.startsWith("Paid and loss-of-pay days must equal")
                    || warning.startsWith("Estimated net pay is negative"))
                    .toList();
            if (!blockingWarnings.isEmpty()) {
                throw new BusinessException(
                        "Cannot finalize payroll for " + line.getEmployee().getEmployeeCode()
                                + ": " + String.join("; ", blockingWarnings)
                );
            }
            PayslipResponse snapshot = calculatePayslip(run, line, policy, warnings);
            if (snapshot.netPayableAmount().signum() < 0) {
                throw new BusinessException(
                        "Resolve negative net pay for " + line.getEmployee().getEmployeeCode()
                );
            }
            line.setPayslipSnapshotJson(writeJson(snapshot));
            line.setPreviewJson(writeJson(snapshot));
            line.setGrossEarnings(snapshot.grossEarnings());
            line.setTotalDeductions(snapshot.totalDeductions());
            line.setNetPayable(snapshot.netPayableAmount());
            line.setEmployerContributions(snapshot.employerContributionsTotal());
            lineRepository.save(line);
        }

        run.setStatus(PayrollRunStatus.FINALIZED);
        runRepository.save(run);
        auditLogService.record(
                actorUsername,
                AuditEntityType.PAYROLL_RUN,
                run.getId(),
                "PAYROLL_RUN_FINALIZED",
                Map.of("year", run.getYear(), "month", run.getMonth(), "employeeCount", lines.size())
        );
        return getRun(runId);
    }

    @Transactional(readOnly = true)
    public List<PayrollRunResponse> getRuns() {
        return runRepository.findAllByOrderByPeriodStartDesc()
                .stream()
                .map(run -> getRun(run.getId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public PayrollRunResponse getRun(Long runId) {
        PayrollRun run = getRunEntity(runId);
        PayrollPolicy policy = policyForRun(run).orElse(null);
        List<PayrollRunLineResponse> employees = lineRepository
                .findByPayrollRunIdOrderByEmployeeFullNameAsc(runId)
                .stream()
                .map(line -> toLineResponse(run, line, policy))
                .toList();
        return new PayrollRunResponse(
                run.getId(),
                run.getYear(),
                run.getMonth(),
                run.getPeriodStart(),
                run.getPeriodEnd(),
                run.getPayoutDate(),
                run.getStatus(),
                run.getPolicyId(),
                run.getFinalizedAt(),
                runWarnings(run, policy),
                employees
        );
    }

    @Transactional(readOnly = true)
    public List<PayslipResponse> getMyPayslips(String username) {
        Employee employee = getEmployeeForUser(username);
        return lineRepository.findFinalizedByEmployeeId(employee.getId()).stream()
                .filter(line -> line.getPayrollRun().getStatus() == PayrollRunStatus.FINALIZED)
                .map(this::readFinalizedPayslip)
                .toList();
    }

    @Transactional(readOnly = true)
    public PayslipResponse getMyPayslip(Long payslipId, String username) {
        Employee employee = getEmployeeForUser(username);
        PayrollRunLine line = lineRepository.findById(payslipId)
                .filter(candidate -> candidate.getEmployee().getId().equals(employee.getId()))
                .filter(candidate -> candidate.getPayrollRun().getStatus() == PayrollRunStatus.FINALIZED)
                .orElseThrow(() -> new ResourceNotFoundException("Payslip not found"));
        return readFinalizedPayslip(line);
    }

    @Transactional(readOnly = true)
    public PayslipResponse getAdminPayslip(Long runId, Long payslipId) {
        PayrollRunLine line = lineRepository.findById(payslipId)
                .filter(candidate -> candidate.getPayrollRun().getId().equals(runId))
                .filter(candidate -> candidate.getPayrollRun().getStatus() == PayrollRunStatus.FINALIZED)
                .orElseThrow(() -> new ResourceNotFoundException("Payslip not found"));
        return readFinalizedPayslip(line);
    }

    private PayrollRunLineResponse toLineResponse(
            PayrollRun run,
            PayrollRunLine line,
            PayrollPolicy policy
    ) {
        List<String> warnings = lineWarnings(run, line, policy);
        PayslipResponse slip = readPayslip(line);
        return new PayrollRunLineResponse(
                line.getId(),
                line.getEmployee().getId(),
                line.getEmployee().getEmployeeCode(),
                line.getEmployee().getFullName(),
                line.getEmployee().getDesignation(),
                line.getEmployee().getDepartment().getLabel(),
                readJson(line.getAttendanceSummaryJson(), AttendancePayrollSummary.class),
                line.getPaidDays(),
                line.getLossOfPayDays(),
                line.isReviewed(),
                toStringKeyMap(readAmountMap(line.getVariableEarningsJson())),
                toStringKeyMap(readAmountMap(line.getManualDeductionsJson())),
                warnings,
                line.getGrossEarnings(),
                line.getTotalDeductions(),
                line.getNetPayable(),
                line.getEmployerContributions(),
                slip
        );
    }

    private void calculateAndStorePreview(PayrollRun run, PayrollRunLine line, PayrollPolicy policy) {
        PayslipResponse preview = calculatePayslip(run, line, policy, lineWarnings(run, line, policy));
        line.setPreviewJson(writeJson(preview));
        line.setGrossEarnings(preview.grossEarnings());
        line.setTotalDeductions(preview.totalDeductions());
        line.setNetPayable(preview.netPayableAmount());
        line.setEmployerContributions(preview.employerContributionsTotal());
        lineRepository.save(line);
    }

    private PayslipResponse calculatePayslip(
            PayrollRun run,
            PayrollRunLine line,
            PayrollPolicy policy,
            List<String> warnings
    ) {
        Employee employee = line.getEmployee();
        List<SalaryStructure> structures =
                salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(employee.getId());
        StructureTotals structureTotals = getStructureTotals(
                employee,
                structures,
                run.getPeriodStart(),
                run.getPeriodEnd(),
                policy
        );
        Map<SalaryComponentCode, BigDecimal> variableInputs =
                readAmountMap(line.getVariableEarningsJson());
        Map<SalaryComponentCode, BigDecimal> manualDeductionInputs =
                readAmountMap(line.getManualDeductionsJson());
        Map<SalaryComponentCode, BigDecimal> amounts = new EnumMap<>(SalaryComponentCode.class);
        BigDecimal totalDays = periodBasis(run.getPeriodStart(), run.getPeriodEnd(), policy);
        BigDecimal employeeBasis = employeePeriodBasis(
                employee, run.getPeriodStart(), run.getPeriodEnd(), policy
        );

        for (SalaryComponentCode code : SalaryComponentCode.values()) {
            BigDecimal amount = structureTotals.components().getOrDefault(code, BigDecimal.ZERO);
            if (code.getCategory() == SalaryComponentCategory.VARIABLE_EARNING) {
                amount = variableInputs.getOrDefault(code, amount);
            }
            if (code.getCategory() == SalaryComponentCategory.EMPLOYEE_DEDUCTION) {
                amount = manualDeductionInputs.getOrDefault(code, amount);
            }
            amounts.put(code, amount);
        }

        applyPeriodAdjustments(amounts, policy, line.getPaidDays(), employeeBasis);

        RoundingMode roundingMode = roundingMode(policy);
        List<PayslipComponentSnapshot> earnings = new ArrayList<>();
        List<PayslipComponentSnapshot> deductions = new ArrayList<>();
        List<PayslipComponentSnapshot> employerContributions = new ArrayList<>();
        for (SalaryComponentCode code : SalaryComponentCode.values()) {
            BigDecimal rounded = amounts.getOrDefault(code, BigDecimal.ZERO).setScale(2, roundingMode);
            SalaryComponentCategory category = code.getCategory();
            PayslipComponentSnapshot component = new PayslipComponentSnapshot(
                    PayrollComponentCode.valueOf(code.name()),
                    code.getLabel(),
                    category,
                    rounded,
                    taxTreatment(code, policy),
                    isProratable(code, policy)
            );
            switch (category) {
                case FIXED_EARNING, VARIABLE_EARNING -> earnings.add(component);
                case EMPLOYEE_DEDUCTION -> deductions.add(component);
                case EMPLOYER_CONTRIBUTION -> employerContributions.add(component);
            }
        }

        BigDecimal gross = earnings.stream().map(PayslipComponentSnapshot::amount)
                .reduce(ZERO, BigDecimal::add).setScale(2, roundingMode);
        BigDecimal totalDeductions = deductions.stream().map(PayslipComponentSnapshot::amount)
                .reduce(ZERO, BigDecimal::add).setScale(2, roundingMode);
        BigDecimal employerTotal = employerContributions.stream().map(PayslipComponentSnapshot::amount)
                .reduce(ZERO, BigDecimal::add).setScale(2, roundingMode);
        BigDecimal netPayable = gross.subtract(totalDeductions).setScale(2, roundingMode);
        if (!PayrollMoney.isValid(gross) || !PayrollMoney.isValid(totalDeductions)
                || !PayrollMoney.isValid(employerTotal) || !PayrollMoney.isValid(netPayable.abs())) {
            throw new BusinessException("Payroll totals must have at most 12 digits and 2 decimals");
        }
        List<String> finalWarnings = new ArrayList<>(warnings);
        if (netPayable.signum() < 0 && !finalWarnings.contains("Estimated net pay is negative")) {
            finalWarnings.add("Estimated net pay is negative");
        }

        EmployerProfileResponse employer = employerProfileRepository
                .existsById(com.force.employee_management.payroll.entity.EmployerProfile.SINGLETON_ID)
                ? employerProfileService.getProfileForEdit()
                : null;
        EmployeeBankDetailsResponse bank = bankDetailsService.getEmployeeBankDetails(employee.getId());
        AttendancePayrollSummary attendance = readJson(line.getAttendanceSummaryJson(), AttendancePayrollSummary.class);
        PayslipEmployerSnapshot employerSnapshot = employer == null ? null : new PayslipEmployerSnapshot(
                employer.companyName(), employer.companyLogoUrl(), employer.registeredAddress(),
                employer.city(), employer.state(), employer.pinCode(), employer.contactEmail(),
                employer.contactPhone(), mask(employer.tan()), mask(employer.pan()), mask(employer.gstin()),
                mask(employer.cin()), mask(employer.pfEstablishmentCode())
        );
        PayslipEmployeeSnapshot employeeSnapshot = new PayslipEmployeeSnapshot(
                employee.getId(),
                employee.getEmployeeCode(),
                employee.getFullName(),
                employee.getDesignation(),
                employee.getDepartment().getLabel(),
                employee.getDateOfJoining(),
                employee.getWorkLocation(),
                employee.getSalaryType(),
                bank.getBankName(),
                mask(bank.getAccountNumber()),
                mask(bank.getIfscCode()),
                mask(bank.getPanNumber()),
                mask(bank.getPfUan()),
                mask(bank.getEsicNumber())
        );
        PayslipPayPeriodSnapshot payPeriod = new PayslipPayPeriodSnapshot(
                run.getMonth(),
                run.getYear(),
                run.getPeriodStart(),
                run.getPeriodEnd(),
                run.getPayoutDate(),
                totalDays,
                line.getPaidDays(),
                line.getLossOfPayDays(),
                attendance
        );
        Long structureId = structureTotals.lastStructureId();
        String payslipId = String.format(
                "BT-%04d%02d-%s",
                run.getYear(),
                run.getMonth(),
                employee.getEmployeeCode()
        );
        return new PayslipResponse(
                line.getId(),
                payslipId,
                policy == null ? "INR" : policy.getCurrency(),
                employerSnapshot,
                employeeSnapshot,
                payPeriod,
                earnings,
                deductions,
                employerContributions,
                gross,
                totalDeductions,
                netPayable,
                employerTotal,
                "INR".equals(policy == null ? "INR" : policy.getCurrency())
                        ? IndianAmountInWords.format(netPayable)
                        : netPayable.toPlainString() + " " + (policy == null ? "INR" : policy.getCurrency()),
                structureId,
                policy == null ? null : policy.getId(),
                run.getFinalizedAt()
        );
    }

    StructureTotals getStructureTotals(
            Employee employee,
            List<SalaryStructure> structures,
            LocalDate periodStart,
            LocalDate periodEnd,
            PayrollPolicy policy
    ) {
        Map<SalaryComponentCode, BigDecimal> totals = new EnumMap<>(SalaryComponentCode.class);
        for (SalaryComponentCode code : SalaryComponentCode.values()) totals.put(code, BigDecimal.ZERO);
        boolean hasGap = false;
        boolean hasOverlap = false;
        Long lastStructureId = null;
        BigDecimal totalBasis = periodBasis(periodStart, periodEnd, policy);

        for (LocalDate day = periodStart; !day.isAfter(periodEnd); day = day.plusDays(1)) {
            if (employee.getDateOfJoining().isAfter(day)) continue;
            LocalDate currentDay = day;
            List<SalaryStructure> activeStructures = structures.stream()
                    .filter(structure -> !structure.getEffectiveFrom().isAfter(currentDay))
                    .filter(structure -> structure.getEffectiveTo() == null
                            || !structure.getEffectiveTo().isBefore(currentDay))
                    .toList();
            if (activeStructures.isEmpty()) {
                hasGap = true;
                continue;
            }
            if (activeStructures.size() > 1) hasOverlap = true;
            SalaryStructure active = activeStructures.getFirst();
            lastStructureId = active.getId();
            BigDecimal dayWeight = salaryDayWeight(day, policy);
            for (SalaryComponentCode code : SalaryComponentCode.values()) {
                BigDecimal amount = active.getComponents().getOrDefault(code, BigDecimal.ZERO);
                if (isProratable(code, policy) && policy.getProrationBasis() != PayrollProrationBasis.NONE) {
                    if (isBasisDay(day, policy)) {
                        totals.merge(code, amount.multiply(dayWeight).divide(totalBasis, 10, RoundingMode.HALF_UP),
                                BigDecimal::add);
                    }
                } else {
                    totals.put(code, amount);
                }
            }
        }
        return new StructureTotals(totals, hasGap, hasOverlap, lastStructureId);
    }

    void applyConfiguredRules(
            Map<SalaryComponentCode, BigDecimal> amounts,
            PayrollPolicy policy,
            BigDecimal basic,
            BigDecimal gross
    ) {
        if (policy == null) return;
        for (PayrollDeductionCode deductionCode : PayrollDeductionCode.values()) {
            PayrollDeductionRule rule = policy.getDeductionRules().get(deductionCode);
            if (rule == null || !rule.isEnabled()) continue;
            SalaryComponentCode componentCode = SalaryComponentCode.valueOf(deductionCode.name());
            BigDecimal thresholdBase = switch (rule.getBasis()) {
                case PERCENT_OF_BASIC -> basic;
                case PERCENT_OF_GROSS, FIXED_AMOUNT -> gross;
            };
            if (thresholdBase.compareTo(rule.getThresholdAmount()) < 0) {
                amounts.put(componentCode, BigDecimal.ZERO);
                continue;
            }
            BigDecimal amount = rule.getBasis() == PayrollRuleBasis.FIXED_AMOUNT
                    ? rule.getFixedAmount()
                    : thresholdBase.multiply(rule.getRatePercent())
                    .divide(new BigDecimal("100"), 10, RoundingMode.HALF_UP);
            if (rule.getCapAmount().signum() > 0 && amount.compareTo(rule.getCapAmount()) > 0) {
                amount = rule.getCapAmount();
            }
            amounts.put(componentCode, amount);
        }
    }

    void applyPeriodAdjustments(
            Map<SalaryComponentCode, BigDecimal> amounts,
            PayrollPolicy policy,
            BigDecimal paidDays,
            BigDecimal eligibleBasis
    ) {
        applyLossOfPayProration(amounts, paidDays, eligibleBasis, policy);
        BigDecimal gross = sumCategory(amounts, SalaryComponentCategory.FIXED_EARNING)
                .add(sumCategory(amounts, SalaryComponentCategory.VARIABLE_EARNING));
        BigDecimal basic = amounts.getOrDefault(SalaryComponentCode.BASIC, BigDecimal.ZERO);
        applyConfiguredRules(amounts, policy, basic, gross);
        if (policy == null || !policy.isLopProrationEnabled() || eligibleBasis.signum() <= 0) return;
        policy.getDeductionRules().forEach((deductionCode, rule) -> {
            SalaryComponentCode code = SalaryComponentCode.valueOf(deductionCode.name());
            if (rule.isEnabled() && rule.getBasis() == PayrollRuleBasis.FIXED_AMOUNT
                    && isProratable(code, policy)) {
                amounts.computeIfPresent(code,
                        (key, amount) -> amount.multiply(paidDays).divide(eligibleBasis, 10, RoundingMode.HALF_UP));
            }
        });
    }

    private Map<SalaryComponentCode, BigDecimal> defaultVariableEarnings(
            Employee employee,
            LocalDate periodStart,
            LocalDate periodEnd,
            PayrollPolicy policy
    ) {
        List<SalaryStructure> structures =
                salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(employee.getId());
        Map<SalaryComponentCode, BigDecimal> values =
                getStructureTotals(employee, structures, periodStart, periodEnd, policy).components();
        Map<SalaryComponentCode, BigDecimal> variableValues = new EnumMap<>(SalaryComponentCode.class);
        for (SalaryComponentCode code : VARIABLE_EARNINGS) {
            variableValues.put(code, values.getOrDefault(code, BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
        }
        return variableValues;
    }

    private Map<SalaryComponentCode, BigDecimal> defaultManualDeductions(
            Employee employee,
            LocalDate periodStart,
            LocalDate periodEnd,
            PayrollPolicy policy
    ) {
        List<SalaryStructure> structures =
                salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(employee.getId());
        Map<SalaryComponentCode, BigDecimal> values =
                getStructureTotals(employee, structures, periodStart, periodEnd, policy).components();
        Map<SalaryComponentCode, BigDecimal> deductionValues = new EnumMap<>(SalaryComponentCode.class);
        Arrays.stream(SalaryComponentCode.values())
                .filter(code -> code.getCategory() == SalaryComponentCategory.EMPLOYEE_DEDUCTION)
                .forEach(code -> deductionValues.put(
                        code,
                        values.getOrDefault(code, BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
                ));
        return deductionValues;
    }

    private AttendancePayrollSummary attendanceSummary(Employee employee, LocalDate start, LocalDate end) {
        BigDecimal present = BigDecimal.ZERO;
        BigDecimal half = BigDecimal.ZERO;
        BigDecimal absent = BigDecimal.ZERO;
        BigDecimal leave = BigDecimal.ZERO;
        BigDecimal holiday = BigDecimal.ZERO;
        for (Attendance record : attendanceRepository
                .findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(employee.getId(), start, end)) {
            if (record.getStatus() == AttendanceStatus.PRESENT) present = present.add(BigDecimal.ONE);
            if (record.getStatus() == AttendanceStatus.HALF_DAY) half = half.add(BigDecimal.ONE);
            if (record.getStatus() == AttendanceStatus.ABSENT) absent = absent.add(BigDecimal.ONE);
            if (record.getStatus() == AttendanceStatus.LEAVE) leave = leave.add(BigDecimal.ONE);
        }
        return new AttendancePayrollSummary(
                present.setScale(2),
                half.setScale(2),
                absent.setScale(2),
                leave.setScale(2),
                holiday.setScale(2),
                approvedLeaveDays(employee, start, end)
        );
    }

    private BigDecimal approvedLeaveDays(Employee employee, LocalDate start, LocalDate end) {
        long days = 0;
        for (LeaveRequest leave : leaveRequestRepository
                .findByEmployeeIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        employee.getId(),
                        LeaveStatus.APPROVED,
                        end,
                        start
                )) {
            LocalDate overlapStart = leave.getStartDate().isBefore(start) ? start : leave.getStartDate();
            LocalDate overlapEnd = leave.getEndDate().isAfter(end) ? end : leave.getEndDate();
            days += ChronoUnit.DAYS.between(overlapStart, overlapEnd) + 1;
        }
        return BigDecimal.valueOf(days).setScale(2);
    }

    private List<String> runWarnings(PayrollRun run, PayrollPolicy policy) {
        List<String> warnings = new ArrayList<>();
        if (!employerProfileRepository.existsById(com.force.employee_management.payroll.entity.EmployerProfile.SINGLETON_ID)) {
            warnings.add("Employer profile is missing");
        }
        if (policy == null) {
            warnings.add("No confirmed payroll policy covers this pay period");
            return warnings;
        }
        if (!policy.isPayrollOwnerConfirmed()) warnings.add("Payroll policy is not owner-confirmed");
        if (policy.getPayFrequency() != PayrollPayFrequency.MONTHLY) {
            warnings.add("Only monthly payroll runs are supported");
        }
        if (!run.getPayoutDate().equals(expectedPayoutDate(run, policy))) {
            warnings.add("Payout date does not match the payroll policy");
        }
        if (policy.getEffectiveFrom().isAfter(run.getPeriodStart())
                || (policy.getEffectiveTo() != null && policy.getEffectiveTo().isBefore(run.getPeriodEnd()))) {
            warnings.add("A single payroll policy must cover the entire pay period");
        }
        if (hasOverlappingPolicies(run.getPeriodStart(), run.getPeriodEnd())) {
            warnings.add("Multiple payroll policies overlap during this pay period");
        }
        if (policy.getComponentTreatments().values().stream()
                .anyMatch(treatment -> treatment == ComponentTaxTreatment.NOT_CONFIGURED)) {
            warnings.add("Component tax treatment is not fully configured");
        }
        if (policy.getDeductionRules().values().stream()
                .anyMatch(rule -> rule.isEnabled() && !isRuleConfigured(rule))) {
            warnings.add("An enabled deduction rule is incomplete");
        }
        return warnings;
    }

    private List<String> lineWarnings(PayrollRun run, PayrollRunLine line, PayrollPolicy policy) {
        List<String> warnings = new ArrayList<>();
        if (!line.isReviewed()) warnings.add("Attendance and paid/LOP days need review");
        AttendancePayrollSummary attendance =
                readJson(line.getAttendanceSummaryJson(), AttendancePayrollSummary.class);
        if (attendance.presentDays().signum() == 0
                && attendance.halfDays().signum() == 0
                && attendance.absentDays().signum() == 0
                && attendance.attendanceLeaveDays().signum() == 0) {
            warnings.add("No attendance records were found for this employee in the period");
        }
        if (line.getApprovedLeaveDays().signum() > 0) {
            warnings.add("Approved leave is shown for review; classify paid versus unpaid days before confirming inputs");
        }
        if (line.getPaidDays().add(line.getLossOfPayDays())
                .compareTo(employeePeriodBasis(
                        line.getEmployee(), run.getPeriodStart(), run.getPeriodEnd(), policy
                )) != 0) {
            warnings.add("Paid and loss-of-pay days must equal the policy day basis");
        }
        List<SalaryStructure> structures =
                salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(line.getEmployee().getId());
        StructureTotals totals = getStructureTotals(
                line.getEmployee(),
                structures,
                run.getPeriodStart(),
                run.getPeriodEnd(),
                policy
        );
        if (totals.lastStructureId() == null) warnings.add("Missing salary structure for the pay period");
        if (totals.hasGap()) warnings.add("Salary structure gap exists during the pay period");
        if (totals.hasOverlap()) warnings.add("Overlapping salary structures exist during the pay period");
        if (!bankDetailsService.getEmployeeBankDetails(line.getEmployee().getId()).isPayrollReady()) {
            warnings.add("Bank payout details are not marked payroll-ready");
        }
        if (line.getNetPayable() != null && line.getNetPayable().signum() < 0) {
            warnings.add("Estimated net pay is negative");
        }
        return warnings;
    }

    private void validateDays(BigDecimal paid, BigDecimal lop, BigDecimal maxDays) {
        if (paid.signum() < 0 || lop.signum() < 0
                || paid.scale() > 2 || lop.scale() > 2
                || paid.add(lop).compareTo(maxDays) != 0) {
            throw new BusinessException("Paid days plus loss-of-pay days must equal the policy day basis");
        }
    }

    private Map<SalaryComponentCode, BigDecimal> validateAmounts(
            Map<String, BigDecimal> requested,
            SalaryComponentCategory expectedCategory,
            String label
    ) {
        Map<SalaryComponentCode, BigDecimal> amounts = new EnumMap<>(SalaryComponentCode.class);
        if (requested == null) return amounts;
        requested.forEach((key, amount) -> {
            SalaryComponentCode code;
            try {
                code = SalaryComponentCode.valueOf(key);
            } catch (IllegalArgumentException | NullPointerException exception) {
                throw new BusinessException("Unknown " + label + " component: " + key);
            }
            if (code.getCategory() != expectedCategory) {
                throw new BusinessException(code.getLabel() + " is not a " + label + " component");
            }
            if (!PayrollMoney.isValid(amount)) {
                throw new BusinessException(label + " amounts must be non-negative with at most 12 digits and 2 decimals");
            }
            amounts.put(code, amount.setScale(2));
        });
        return amounts;
    }

    private Map<SalaryComponentCode, BigDecimal> readAmountMap(String json) {
        try {
            Map<String, BigDecimal> values = jsonMapper.readValue(
                    json == null ? "{}" : json,
                    new tools.jackson.core.type.TypeReference<>() {
                    }
            );
            Map<SalaryComponentCode, BigDecimal> result = new EnumMap<>(SalaryComponentCode.class);
            values.forEach((key, value) -> result.put(SalaryComponentCode.valueOf(key), value));
            return result;
        } catch (JacksonException exception) {
            throw new IllegalStateException("Could not read payroll component inputs", exception);
        }
    }

    private Map<String, BigDecimal> toStringKeyMap(Map<SalaryComponentCode, BigDecimal> values) {
        Map<String, BigDecimal> result = new LinkedHashMap<>();
        values.forEach((code, amount) -> result.put(code.name(), amount));
        return result;
    }

    private String writeJson(Object value) {
        try {
            return jsonMapper.writeValueAsString(value);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Could not serialize payroll snapshot", exception);
        }
    }

    private <T> T readJson(String value, Class<T> targetType) {
        try {
            return jsonMapper.readValue(value, targetType);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Could not read payroll snapshot", exception);
        }
    }

    private PayslipResponse readPayslip(PayrollRunLine line) {
        String json = line.getPayrollRun().getStatus() == PayrollRunStatus.FINALIZED
                ? line.getPayslipSnapshotJson()
                : line.getPreviewJson();
        return json == null ? null : readJson(json, PayslipResponse.class);
    }

    private PayslipResponse readFinalizedPayslip(PayrollRunLine line) {
        if (line.getPayslipSnapshotJson() == null) {
            throw new ResourceNotFoundException("Payslip not found");
        }
        return readJson(line.getPayslipSnapshotJson(), PayslipResponse.class);
    }

    private Optional<PayrollPolicy> currentPolicy(LocalDate date) {
        return policyRepository.findAllByOrderByEffectiveFromDesc().stream()
                .filter(policy -> !policy.getEffectiveFrom().isAfter(date))
                .filter(policy -> policy.getEffectiveTo() == null || !policy.getEffectiveTo().isBefore(date))
                .findFirst();
    }

    private boolean hasOverlappingPolicies(LocalDate periodStart, LocalDate periodEnd) {
        List<PayrollPolicy> policies = policyRepository.findAllByOrderByEffectiveFromDesc();
        for (LocalDate day = periodStart; !day.isAfter(periodEnd); day = day.plusDays(1)) {
            LocalDate currentDay = day;
            long activePolicies = policies.stream()
                    .filter(policy -> !policy.getEffectiveFrom().isAfter(currentDay))
                    .filter(policy -> policy.getEffectiveTo() == null
                            || !policy.getEffectiveTo().isBefore(currentDay))
                    .limit(2)
                    .count();
            if (activePolicies > 1) return true;
        }
        return false;
    }

    private LocalDate expectedPayoutDate(PayrollRun run, PayrollPolicy policy) {
        return switch (policy.getPayDateRule()) {
            case DAY_OF_MONTH -> policy.getPayDayOfMonth() == null
                    ? null
                    : run.getPeriodStart().withDayOfMonth(
                    Math.min(policy.getPayDayOfMonth(), run.getPeriodEnd().getDayOfMonth())
            );
            case LAST_CALENDAR_DAY, PAY_PERIOD_END -> run.getPeriodEnd();
            case LAST_WORKING_DAY -> {
                LocalDate date = run.getPeriodEnd();
                while (date.getDayOfWeek() == DayOfWeek.SATURDAY
                        || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
                    date = date.minusDays(1);
                }
                yield date;
            }
        };
    }

    private Optional<PayrollPolicy> policyForRun(PayrollRun run) {
        return run.getPolicyId() == null
                ? Optional.empty()
                : policyRepository.findById(run.getPolicyId());
    }

    private PayrollRun getDraftRunForUpdate(Long runId) {
        PayrollRun run = runRepository.findByIdForUpdate(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll run not found"));
        if (run.getStatus() != PayrollRunStatus.DRAFT) {
            throw new BusinessException("Finalized payroll runs and payslips are immutable");
        }
        return run;
    }

    private PayrollRun getRunEntity(Long runId) {
        return runRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll run not found"));
    }

    private Employee getEmployeeForUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() != Role.EMPLOYEE || user.getEmployee() == null) {
            throw new ResourceNotFoundException("Payslip not found");
        }
        return user.getEmployee();
    }

    private BigDecimal periodBasis(LocalDate start, LocalDate end, PayrollPolicy policy) {
        if (policy != null && policy.getProrationBasis() == PayrollProrationBasis.FIXED_30_DAYS) {
            return new BigDecimal("30.00");
        }
        return basisDays(start, end, policy);
    }

    private BigDecimal employeePeriodBasis(
            Employee employee,
            LocalDate start,
            LocalDate end,
            PayrollPolicy policy
    ) {
        LocalDate employmentStart = employee.getDateOfJoining().isAfter(start)
                ? employee.getDateOfJoining()
                : start;
        if (policy != null && policy.getProrationBasis() == PayrollProrationBasis.FIXED_30_DAYS) {
            BigDecimal calendarDays = BigDecimal.valueOf(ChronoUnit.DAYS.between(start, end) + 1);
            BigDecimal eligibleCalendarDays =
                    BigDecimal.valueOf(ChronoUnit.DAYS.between(employmentStart, end) + 1);
            return new BigDecimal("30.00").multiply(eligibleCalendarDays)
                    .divide(calendarDays, 2, RoundingMode.HALF_UP);
        }
        return basisDays(employmentStart, end, policy);
    }

    private BigDecimal basisDays(LocalDate start, LocalDate end, PayrollPolicy policy) {
        if (policy != null && policy.getProrationBasis() == PayrollProrationBasis.NONE) {
            return BigDecimal.valueOf(ChronoUnit.DAYS.between(start, end) + 1).setScale(2);
        }
        long count = 0;
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            if (isBasisDay(date, policy)) count++;
        }
        return BigDecimal.valueOf(count).setScale(2);
    }

    private boolean isBasisDay(LocalDate date, PayrollPolicy policy) {
        return policy == null
                || policy.getProrationBasis() != PayrollProrationBasis.WORKING_DAYS
                || (date.getDayOfWeek() != DayOfWeek.SATURDAY && date.getDayOfWeek() != DayOfWeek.SUNDAY);
    }

    static void applyLossOfPayProration(
            Map<SalaryComponentCode, BigDecimal> amounts,
            BigDecimal paidDays,
            BigDecimal eligibleBasis,
            PayrollPolicy policy
    ) {
        if (policy == null || !policy.isLopProrationEnabled() || eligibleBasis.signum() <= 0) return;
        amounts.replaceAll((code, amount) -> isProratable(code, policy)
                ? amount.multiply(paidDays).divide(eligibleBasis, 10, RoundingMode.HALF_UP)
                : amount);
    }

    static BigDecimal salaryDayWeight(LocalDate day, PayrollPolicy policy) {
        return policy != null && policy.getProrationBasis() == PayrollProrationBasis.FIXED_30_DAYS
                ? new BigDecimal("30").divide(BigDecimal.valueOf(day.lengthOfMonth()), 10, RoundingMode.HALF_UP)
                : BigDecimal.ONE;
    }

    private static boolean isProratable(SalaryComponentCode code, PayrollPolicy policy) {
        return policy != null
                && policy.getComponentProration().getOrDefault(PayrollComponentCode.valueOf(code.name()), false);
    }

    private ComponentTaxTreatment taxTreatment(SalaryComponentCode code, PayrollPolicy policy) {
        return policy == null
                ? ComponentTaxTreatment.NOT_CONFIGURED
                : policy.getComponentTreatments().getOrDefault(
                        PayrollComponentCode.valueOf(code.name()),
                        ComponentTaxTreatment.NOT_CONFIGURED
                );
    }

    private RoundingMode roundingMode(PayrollPolicy policy) {
        if (policy == null) return RoundingMode.HALF_UP;
        return switch (policy.getRoundingMode()) {
            case HALF_UP -> RoundingMode.HALF_UP;
            case HALF_EVEN -> RoundingMode.HALF_EVEN;
            case DOWN -> RoundingMode.DOWN;
        };
    }

    private BigDecimal sumCategory(
            Map<SalaryComponentCode, BigDecimal> amounts,
            SalaryComponentCategory category
    ) {
        return amounts.entrySet().stream()
                .filter(entry -> entry.getKey().getCategory() == category)
                .map(Map.Entry::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean isRuleConfigured(PayrollDeductionRule rule) {
        return rule.getBasis() != null
                && (rule.getBasis() == PayrollRuleBasis.FIXED_AMOUNT
                ? rule.getFixedAmount().signum() > 0
                : rule.getRatePercent().signum() > 0);
    }

    private String mask(String value) {
        if (value == null || value.isBlank()) return value;
        if (value.length() <= 4) return "*".repeat(value.length());
        return "******" + value.substring(value.length() - 4);
    }

    record StructureTotals(
            Map<SalaryComponentCode, BigDecimal> components,
            boolean hasGap,
            boolean hasOverlap,
            Long lastStructureId
    ) {
    }
}
