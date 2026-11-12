package com.force.employee_management.payroll.service;

import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.auth.entity.User;
import com.force.employee_management.auth.repository.UserRepository;
import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.common.exception.ResourceNotFoundException;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.repository.EmployeeRepository;
import com.force.employee_management.payroll.dto.SalaryComponentResponse;
import com.force.employee_management.payroll.dto.SalaryStructureRequest;
import com.force.employee_management.payroll.dto.SalaryStructureResponse;
import com.force.employee_management.payroll.entity.SalaryComponentCode;
import com.force.employee_management.payroll.entity.SalaryStructure;
import com.force.employee_management.payroll.repository.SalaryStructureRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class SalaryStructureService {

    private final SalaryStructureRepository salaryStructureRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public SalaryStructureService(
            SalaryStructureRepository salaryStructureRepository,
            EmployeeRepository employeeRepository,
            UserRepository userRepository,
            AuditLogService auditLogService
    ) {
        this.salaryStructureRepository = salaryStructureRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<SalaryStructureResponse> getEmployeeStructures(Long employeeId) {
        Employee employee = getEmployee(employeeId);
        return salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(employeeId)
                .stream()
                .map(structure -> toResponse(structure, employee))
                .toList();
    }

    @Transactional(readOnly = true)
    public SalaryStructureResponse getMyCurrentStructure(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getEmployee() == null) {
            throw new ResourceNotFoundException("Employee record not found for this user");
        }
        LocalDate today = LocalDate.now();
        return salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(user.getEmployee().getId())
                .stream()
                .filter(structure -> !structure.getEffectiveFrom().isAfter(today))
                .filter(structure -> structure.getEffectiveTo() == null
                        || !structure.getEffectiveTo().isBefore(today))
                .findFirst()
                .map(structure -> toResponse(structure, user.getEmployee()))
                .orElseThrow(() -> new ResourceNotFoundException("No current salary structure is available"));
    }

    @Transactional
    public SalaryStructureResponse createStructure(
            Long employeeId,
            SalaryStructureRequest request,
            String actorUsername
    ) {
        Employee employee = employeeRepository.findByIdForUpdate(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));
        LocalDate effectiveFrom = request.getEffectiveFrom();
        if (effectiveFrom.isBefore(employee.getDateOfJoining())) {
            throw new BusinessException("Salary structure cannot start before the employee's joining date");
        }

        List<SalaryStructure> existing =
                salaryStructureRepository.findByEmployeeIdOrderByEffectiveFromDesc(employeeId);
        LocalDate nextStart = existing.stream()
                .map(SalaryStructure::getEffectiveFrom)
                .filter(date -> date.isAfter(effectiveFrom))
                .min(LocalDate::compareTo)
                .orElse(null);
        for (SalaryStructure oldStructure : existing) {
            if (oldStructure.getEffectiveFrom().equals(effectiveFrom)) {
                throw new BusinessException("A salary structure already starts on this date");
            }
            if (oldStructure.getEffectiveFrom().isBefore(effectiveFrom)
                    && (oldStructure.getEffectiveTo() == null
                    || !oldStructure.getEffectiveTo().isBefore(effectiveFrom))) {
                if (nextStart != null) {
                    throw new BusinessException(
                            "This date is already covered by a salary structure; choose an uncovered date"
                    );
                }
                oldStructure.setEffectiveTo(effectiveFrom.minusDays(1));
            }
        }

        Map<SalaryComponentCode, BigDecimal> components = validateComponents(request.getComponents());
        if (SalaryCalculator.calculate(components).estimatedNetPay().signum() < 0) {
            throw new BusinessException("Employee deductions cannot exceed gross earnings");
        }
        SalaryStructure structure = new SalaryStructure();
        structure.setEmployee(employee);
        structure.setEffectiveFrom(effectiveFrom);
        if (nextStart != null) {
            structure.setEffectiveTo(nextStart.minusDays(1));
        }
        structure.setCreatedBy(actorUsername);
        structure.setComponents(components);
        SalaryStructure saved = salaryStructureRepository.save(structure);

        auditLogService.record(
                actorUsername,
                AuditEntityType.EMPLOYEE,
                employee.getId(),
                "SALARY_STRUCTURE_CREATED",
                Map.of(
                        "employeeId", employeeId,
                        "effectiveFrom", effectiveFrom.toString(),
                        "componentCodes", components.keySet().stream().map(Enum::name).toList()
                )
        );
        return toResponse(saved, employee);
    }

    private Map<SalaryComponentCode, BigDecimal> validateComponents(Map<String, BigDecimal> requested) {
        if (requested == null) {
            throw new BusinessException("Salary components are required");
        }

        Map<SalaryComponentCode, BigDecimal> components = new EnumMap<>(SalaryComponentCode.class);
        for (SalaryComponentCode code : SalaryComponentCode.values()) {
            components.put(code, BigDecimal.ZERO.setScale(2));
        }
        for (Map.Entry<String, BigDecimal> entry : requested.entrySet()) {
            SalaryComponentCode code;
            try {
                code = SalaryComponentCode.valueOf(entry.getKey());
            } catch (IllegalArgumentException | NullPointerException exception) {
                throw new BusinessException("Unknown salary component: " + entry.getKey());
            }
            BigDecimal amount = entry.getValue();
            if (!PayrollMoney.isValid(amount)) {
                throw new BusinessException(
                        "Salary component amounts must be non-negative and have at most 12 digits and 2 decimals"
                );
            }
            components.put(code, amount.setScale(2));
        }
        return components;
    }

    private Employee getEmployee(Long employeeId) {
        return employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));
    }

    private SalaryStructureResponse toResponse(SalaryStructure structure, Employee employee) {
        List<SalaryComponentResponse> components = new ArrayList<>();
        for (SalaryComponentCode code : SalaryComponentCode.values()) {
            BigDecimal amount = structure.getComponents().getOrDefault(code, BigDecimal.ZERO)
                    .setScale(2);
            components.add(new SalaryComponentResponse(
                    code,
                    code.getLabel(),
                    code.getCategory(),
                    amount
            ));
        }
        SalaryCalculator.Totals totals = SalaryCalculator.calculate(structure.getComponents());
        return new SalaryStructureResponse(
                structure.getId(),
                employee.getId(),
                employee.getEmployeeCode(),
                employee.getFullName(),
                employee.getDesignation(),
                employee.getDepartment().getLabel(),
                employee.getSalaryType(),
                employee.getSalary(),
                structure.getEffectiveFrom(),
                structure.getEffectiveTo(),
                components,
                totals.grossEarnings(),
                totals.employeeDeductions(),
                totals.estimatedNetPay(),
                totals.employerContributions(),
                true
        );
    }
}
