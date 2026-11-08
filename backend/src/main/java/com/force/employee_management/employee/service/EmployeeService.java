package com.force.employee_management.employee.service;

import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.common.entity.Department;
import com.force.employee_management.common.entity.LeaveStatus;
import com.force.employee_management.common.entity.EmployeeStatus;
import com.force.employee_management.common.entity.WorkerType;
import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.common.exception.ResourceNotFoundException;
import com.force.employee_management.employee.dto.EmployeeListStatus;
import com.force.employee_management.employee.dto.EmployeeOptionsResponse;
import com.force.employee_management.employee.dto.EmployeeRequest;
import com.force.employee_management.employee.dto.EmployeeResponse;
import com.force.employee_management.employee.dto.EmployeeStatusSummary;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.repository.EmployeeRepository;
import com.force.employee_management.employee.repository.EmployeeSpecifications;
import com.force.employee_management.leave.repository.LeaveRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.force.employee_management.auth.entity.Role;
import com.force.employee_management.auth.entity.User;
import com.force.employee_management.auth.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final LeaveRequestRepository leaveRequestRepository;
    private final AuditLogService auditLogService;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            LeaveRequestRepository leaveRequestRepository,
            AuditLogService auditLogService
    ) {

        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.leaveRequestRepository = leaveRequestRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public EmployeeResponse createEmployee(EmployeeRequest request, String actorUsername) {

        if (employeeRepository.existsByEmployeeCode(request.getEmployeeCode())) {
            throw new BusinessException("Employee code already exists");
        }

        if (employeeRepository.existsByMobileNumber(request.getMobileNumber())) {
            throw new BusinessException("Mobile number already exists");
        }

        if (userRepository.findByUsername(request.getEmployeeCode()).isPresent()) {
            throw new BusinessException("User account already exists");
        }

        Employee employee = mapToEntity(request);

        Employee savedEmployee = employeeRepository.save(employee);

        createEmployeeUser(savedEmployee);
        Map<String, Object> createdFields = new LinkedHashMap<>();
        createdFields.put("employeeCode", savedEmployee.getEmployeeCode());
        createdFields.put("department", savedEmployee.getDepartment().getLabel());
        createdFields.put("employmentStatus", savedEmployee.getEmploymentStatus().name());
        if (savedEmployee.getWorkerType() != null) {
            createdFields.put("workerType", savedEmployee.getWorkerType().name());
        }
        auditLogService.record(
                actorUsername,
                AuditEntityType.EMPLOYEE,
                savedEmployee.getId(),
                "EMPLOYEE_CREATED",
                createdFields
        );

        return mapToResponse(savedEmployee, false);
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> getAllEmployees(
            EmployeeListStatus status,
            Department department,
            WorkerType workerType,
            LocalDate joinedFrom,
            LocalDate joinedTo,
            String search
    ) {
        validateJoiningDateRange(joinedFrom, joinedTo);
        LocalDate today = LocalDate.now();
        var filters = EmployeeSpecifications.filters(
                status,
                department,
                workerType,
                joinedFrom,
                joinedTo,
                today,
                search
        );

        List<Employee> employees = employeeRepository.findAll(filters);
        Set<Long> employeesOnLeave = new HashSet<>(
                leaveRequestRepository.findEmployeeIdsOnLeave(
                        LeaveStatus.APPROVED,
                        today
                )
        );

        return employees.stream()
                .map(employee -> mapToResponse(
                        employee,
                        employeesOnLeave.contains(employee.getId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public EmployeeStatusSummary getStatusSummary() {
        LocalDate today = LocalDate.now();
        long all = employeeRepository.count();
        long active = employeeRepository.count(EmployeeSpecifications.filters(
                EmployeeListStatus.ACTIVE, null, null, null, null, today, null
        ));
        long inactive = employeeRepository.count(EmployeeSpecifications.filters(
                EmployeeListStatus.INACTIVE, null, null, null, null, today, null
        ));
        long onLeave = employeeRepository.count(EmployeeSpecifications.filters(
                EmployeeListStatus.ON_LEAVE, null, null, null, null, today, null
        ));
        return new EmployeeStatusSummary(all, active, inactive, onLeave);
    }

    public EmployeeOptionsResponse getOptions() {
        return new EmployeeOptionsResponse(
                List.of(EmployeeListStatus.values()),
                List.of(EmployeeStatus.values()),
                List.of(Department.values()),
                List.of(WorkerType.values())
        );
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));

        return mapToResponse(employee, isCurrentlyOnLeave(employee.getId()));
    }

    @Transactional
    public EmployeeResponse updateEmployee(
            Long id,
            EmployeeRequest request,
            String actorUsername
    ) {

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));

        Map<String, Object> changes = getChanges(employee, request);
        employee.setEmployeeCode(request.getEmployeeCode());
        employee.setFullName(request.getFullName());
        employee.setFatherName(request.getFatherName());
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setGender(request.getGender());
        employee.setMobileNumber(request.getMobileNumber());
        employee.setEmail(request.getEmail());
        employee.setCurrentAddress(request.getCurrentAddress());
        employee.setPermanentAddress(request.getPermanentAddress());
        employee.setDesignation(request.getDesignation());
        employee.setDepartment(request.getDepartment());
        employee.setSkillSet(request.getSkillSet());
        employee.setDateOfJoining(request.getDateOfJoining());
        employee.setEmploymentStatus(request.getEmploymentStatus());
        employee.setReportingManager(request.getReportingManager());
        employee.setWorkLocation(request.getWorkLocation());
        employee.setSalary(request.getSalary());
        employee.setSalaryType(request.getSalaryType());
        if (request.getWorkerType() != null) {
            employee.setWorkerType(request.getWorkerType());
        }

        Employee savedEmployee = employeeRepository.save(employee);
        if (!changes.isEmpty()) {
            String action = changes.containsKey("employmentStatus")
                    ? "EMPLOYEE_STATUS_CHANGED"
                    : "EMPLOYEE_UPDATED";
            auditLogService.record(
                    actorUsername,
                    AuditEntityType.EMPLOYEE,
                    savedEmployee.getId(),
                    action,
                    changes
            );
        }
        return mapToResponse(savedEmployee, isCurrentlyOnLeave(savedEmployee.getId()));
    }

    @Transactional
    public void deactivateEmployee(Long id, String actorUsername) {

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));

        EmployeeStatus previousStatus = employee.getEmploymentStatus();
        if (previousStatus == EmployeeStatus.INACTIVE) {
            return;
        }

        employee.setEmploymentStatus(EmployeeStatus.INACTIVE);
        employeeRepository.save(employee);
        auditLogService.record(
                actorUsername,
                AuditEntityType.EMPLOYEE,
                employee.getId(),
                "EMPLOYEE_DEACTIVATED",
                Map.of(
                        "employmentStatus",
                        Map.of("before", previousStatus.name(), "after", EmployeeStatus.INACTIVE.name())
                )
        );
    }

    private Employee mapToEntity(EmployeeRequest request) {

        Employee employee = new Employee();

        employee.setEmployeeCode(request.getEmployeeCode());
        employee.setFullName(request.getFullName());
        employee.setFatherName(request.getFatherName());
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setGender(request.getGender());
        employee.setMobileNumber(request.getMobileNumber());
        employee.setEmail(request.getEmail());
        employee.setCurrentAddress(request.getCurrentAddress());
        employee.setPermanentAddress(request.getPermanentAddress());
        employee.setDesignation(request.getDesignation());
        employee.setDepartment(request.getDepartment());
        employee.setSkillSet(request.getSkillSet());
        employee.setDateOfJoining(request.getDateOfJoining());
        employee.setEmploymentStatus(request.getEmploymentStatus());
        employee.setReportingManager(request.getReportingManager());
        employee.setWorkLocation(request.getWorkLocation());
        employee.setSalary(request.getSalary());
        employee.setSalaryType(request.getSalaryType());
        employee.setWorkerType(request.getWorkerType());

        return employee;
    }

    private EmployeeResponse mapToResponse(Employee employee, boolean currentlyOnLeave) {

        EmployeeResponse response = new EmployeeResponse();

        response.setId(employee.getId());
        response.setEmployeeCode(employee.getEmployeeCode());
        response.setFullName(employee.getFullName());
        response.setFatherName(employee.getFatherName());
        response.setDateOfBirth(employee.getDateOfBirth());
        response.setGender(employee.getGender());
        response.setMobileNumber(employee.getMobileNumber());
        response.setEmail(employee.getEmail());
        response.setCurrentAddress(employee.getCurrentAddress());
        response.setPermanentAddress(employee.getPermanentAddress());
        response.setDesignation(employee.getDesignation());
        response.setDepartment(employee.getDepartment());
        response.setSkillSet(employee.getSkillSet());
        response.setDateOfJoining(employee.getDateOfJoining());
        response.setEmploymentStatus(employee.getEmploymentStatus());
        response.setReportingManager(employee.getReportingManager());
        response.setWorkLocation(employee.getWorkLocation());
        response.setSalary(employee.getSalary());
        response.setSalaryType(employee.getSalaryType());
        response.setWorkerType(employee.getWorkerType());
        response.setCurrentlyOnLeave(currentlyOnLeave);
        response.setCreatedAt(employee.getCreatedAt());
        response.setUpdatedAt(employee.getUpdatedAt());

        return response;
    }

    private boolean isCurrentlyOnLeave(Long employeeId) {
        LocalDate today = LocalDate.now();
        return leaveRequestRepository
                .existsOnLeave(
                        employeeId,
                        EmployeeStatus.ACTIVE,
                        LeaveStatus.APPROVED,
                        today
                );
    }

    private void validateJoiningDateRange(LocalDate joinedFrom, LocalDate joinedTo) {
        if (joinedFrom != null && joinedTo != null && joinedFrom.isAfter(joinedTo)) {
            throw new IllegalArgumentException(
                    "Joining date start cannot be after joining date end"
            );
        }
    }

    private Map<String, Object> getChanges(Employee employee, EmployeeRequest request) {
        Map<String, Object> changes = new LinkedHashMap<>();
        addChange(changes, "employeeCode", employee.getEmployeeCode(), request.getEmployeeCode(), true);
        addChange(changes, "fullName", employee.getFullName(), request.getFullName(), false);
        addChange(changes, "fatherName", employee.getFatherName(), request.getFatherName(), false);
        addChange(changes, "dateOfBirth", employee.getDateOfBirth(), request.getDateOfBirth(), false);
        addChange(changes, "gender", employee.getGender(), request.getGender(), false);
        addChange(changes, "mobileNumber", employee.getMobileNumber(), request.getMobileNumber(), false);
        addChange(changes, "email", employee.getEmail(), request.getEmail(), false);
        addChange(changes, "currentAddress", employee.getCurrentAddress(), request.getCurrentAddress(), false);
        addChange(changes, "permanentAddress", employee.getPermanentAddress(), request.getPermanentAddress(), false);
        addChange(changes, "designation", employee.getDesignation(), request.getDesignation(), true);
        addChange(changes, "department", employee.getDepartment(), request.getDepartment(), true);
        addChange(changes, "skillSet", employee.getSkillSet(), request.getSkillSet(), true);
        addChange(changes, "dateOfJoining", employee.getDateOfJoining(), request.getDateOfJoining(), true);
        addChange(changes, "employmentStatus", employee.getEmploymentStatus(), request.getEmploymentStatus(), true);
        addChange(changes, "reportingManager", employee.getReportingManager(), request.getReportingManager(), true);
        addChange(changes, "workLocation", employee.getWorkLocation(), request.getWorkLocation(), true);
        addChange(changes, "salary", employee.getSalary(), request.getSalary(), false);
        addChange(changes, "salaryType", employee.getSalaryType(), request.getSalaryType(), true);
        if (request.getWorkerType() != null) {
            addChange(changes, "workerType", employee.getWorkerType(), request.getWorkerType(), true);
        }
        return changes;
    }

    private void addChange(
            Map<String, Object> changes,
            String field,
            Object before,
            Object after,
            boolean includeValues
    ) {
        if (Objects.equals(before, after)) {
            return;
        }

        if (includeValues) {
            Map<String, Object> values = new LinkedHashMap<>();
            values.put("before", before);
            values.put("after", after);
            changes.put(field, values);
        } else {
            changes.put(field, Map.of("changed", true));
        }
    }

    private void createEmployeeUser(Employee employee) {

        LocalDateTime now = LocalDateTime.now();

        User user = User.builder()
                .username(employee.getEmployeeCode())
                .password(passwordEncoder.encode(
                        employee.getEmployeeCode() + "@123"
                ))
                .role(Role.EMPLOYEE)
                .employee(employee)
                .enabled(true)
                .createdAt(now)
                .updatedAt(now)
                .build();

        userRepository.save(user);
    }

    public EmployeeResponse getEmployeeForUser(
            Long employeeId,
            String username) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (user.getRole() == Role.EMPLOYEE) {

            if (user.getEmployee() == null ||
                    !user.getEmployee().getId().equals(employeeId)) {

                throw new BusinessException(
                        "You are not authorized to access this employee"
                );
            }
        }

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        return mapToResponse(employee, isCurrentlyOnLeave(employee.getId()));
    }
}
