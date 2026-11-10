package com.force.employee_management.employee.service;

import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.auth.entity.Role;
import com.force.employee_management.auth.entity.User;
import com.force.employee_management.auth.repository.UserRepository;
import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.common.exception.ResourceNotFoundException;
import com.force.employee_management.employee.dto.EmployeeBankDetailsRequest;
import com.force.employee_management.employee.dto.EmployeeBankDetailsResponse;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.entity.EmployeeBankDetails;
import com.force.employee_management.employee.repository.EmployeeBankDetailsRepository;
import com.force.employee_management.employee.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class EmployeeBankDetailsService {

    private final EmployeeBankDetailsRepository bankDetailsRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final SensitiveFieldEncryptionService encryptionService;
    private final AuditLogService auditLogService;

    public EmployeeBankDetailsService(
            EmployeeBankDetailsRepository bankDetailsRepository,
            EmployeeRepository employeeRepository,
            UserRepository userRepository,
            SensitiveFieldEncryptionService encryptionService,
            AuditLogService auditLogService
    ) {
        this.bankDetailsRepository = bankDetailsRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.encryptionService = encryptionService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public EmployeeBankDetailsResponse getMyBankDetails(String username) {
        Employee employee = getEmployeeForUser(username);
        return getDetails(employee, false);
    }

    @Transactional(readOnly = true)
    public EmployeeBankDetailsResponse getMyBankDetailsForEdit(String username) {
        Employee employee = getEmployeeForUser(username);
        return getDetails(employee, true);
    }

    @Transactional
    public EmployeeBankDetailsResponse updateMyBankDetails(
            EmployeeBankDetailsRequest request,
            String username
    ) {
        Employee employee = getEmployeeForUser(username);
        return saveDetails(employee, request, username);
    }

    @Transactional(readOnly = true)
    public EmployeeBankDetailsResponse getEmployeeBankDetails(Long employeeId) {
        Employee employee = getEmployee(employeeId);
        return getDetails(employee, false);
    }

    @Transactional(readOnly = true)
    public EmployeeBankDetailsResponse getEmployeeBankDetailsForEdit(Long employeeId) {
        Employee employee = getEmployee(employeeId);
        return getDetails(employee, true);
    }

    @Transactional
    public EmployeeBankDetailsResponse updateEmployeeBankDetails(
            Long employeeId,
            EmployeeBankDetailsRequest request,
            String actorUsername
    ) {
        Employee employee = getEmployee(employeeId);
        return saveDetails(employee, request, actorUsername);
    }

    private EmployeeBankDetailsResponse saveDetails(
            Employee employee,
            EmployeeBankDetailsRequest request,
            String actorUsername
    ) {
        EmployeeBankDetails details = bankDetailsRepository
                .findByEmployeeId(employee.getId())
                .orElseGet(EmployeeBankDetails::new);
        boolean isNew = details.getId() == null;
        if (isNew) {
            details.setEmployee(employee);
        }

        List<String> changedFields = changedFields(details, request);
        details.setAccountHolderNameEncrypted(encryptNormalized(request.getAccountHolderName()));
        details.setAccountNumberEncrypted(encryptNormalized(request.getAccountNumber()));
        details.setIfscCodeEncrypted(encryptUppercase(request.getIfscCode()));
        details.setBankNameEncrypted(encryptOptional(request.getBankName()));
        details.setBranchNameEncrypted(encryptOptional(request.getBranchName()));
        details.setPanNumberEncrypted(encryptUppercaseOptional(request.getPanNumber()));
        details.setPfUanEncrypted(encryptUppercaseOptional(request.getPfUan()));
        details.setEsicNumberEncrypted(encryptOptional(request.getEsicNumber()));

        EmployeeBankDetails saved = bankDetailsRepository.save(details);
        if (isNew || !changedFields.isEmpty()) {
            auditLogService.record(
                    actorUsername,
                    AuditEntityType.EMPLOYEE,
                    employee.getId(),
                    isNew ? "BANK_DETAILS_CREATED" : "BANK_DETAILS_UPDATED",
                    Map.of("changedFields", isNew ? List.of(
                            "accountHolderName",
                            "accountNumber",
                            "ifscCode",
                            "bankName",
                            "branchName",
                            "panNumber",
                            "pfUan",
                            "esicNumber"
                    ) : changedFields)
            );
        }
        return mapResponse(saved, false);
    }

    private List<String> changedFields(
            EmployeeBankDetails existing,
            EmployeeBankDetailsRequest request
    ) {
        List<String> changed = new ArrayList<>();
        addChanged(changed, "accountHolderName", decrypt(existing.getAccountHolderNameEncrypted()),
                normalize(request.getAccountHolderName()));
        addChanged(changed, "accountNumber", decrypt(existing.getAccountNumberEncrypted()),
                normalize(request.getAccountNumber()));
        addChanged(changed, "ifscCode", decrypt(existing.getIfscCodeEncrypted()),
                uppercase(request.getIfscCode()));
        addChanged(changed, "bankName", decrypt(existing.getBankNameEncrypted()),
                normalizeOptional(request.getBankName()));
        addChanged(changed, "branchName", decrypt(existing.getBranchNameEncrypted()),
                normalizeOptional(request.getBranchName()));
        addChanged(changed, "panNumber", decrypt(existing.getPanNumberEncrypted()),
                uppercaseOptional(request.getPanNumber()));
        addChanged(changed, "pfUan", decrypt(existing.getPfUanEncrypted()),
                uppercaseOptional(request.getPfUan()));
        addChanged(changed, "esicNumber", decrypt(existing.getEsicNumberEncrypted()),
                normalizeOptional(request.getEsicNumber()));
        return changed;
    }

    private void addChanged(List<String> changed, String field, String before, String after) {
        if (!Objects.equals(before, after)) {
            changed.add(field);
        }
    }

    private EmployeeBankDetailsResponse getDetails(Employee employee, boolean includeSensitiveValues) {
        return bankDetailsRepository.findByEmployeeId(employee.getId())
                .map(details -> mapResponse(details, includeSensitiveValues))
                .orElseGet(() -> {
                    EmployeeBankDetailsResponse response = new EmployeeBankDetailsResponse();
                    response.setEmployeeId(employee.getId());
                    response.setPayrollReady(false);
                    return response;
                });
    }

    private EmployeeBankDetailsResponse mapResponse(
            EmployeeBankDetails details,
            boolean includeSensitiveValues
    ) {
        EmployeeBankDetailsResponse response = new EmployeeBankDetailsResponse();
        response.setEmployeeId(details.getEmployee().getId());
        response.setAccountHolderName(decrypt(details.getAccountHolderNameEncrypted()));
        response.setAccountNumber(maskIfNeeded(
                decrypt(details.getAccountNumberEncrypted()),
                includeSensitiveValues
        ));
        response.setIfscCode(decrypt(details.getIfscCodeEncrypted()));
        response.setBankName(decrypt(details.getBankNameEncrypted()));
        response.setBranchName(decrypt(details.getBranchNameEncrypted()));
        response.setPanNumber(maskIfNeeded(
                decrypt(details.getPanNumberEncrypted()),
                includeSensitiveValues
        ));
        response.setPfUan(maskIfNeeded(
                decrypt(details.getPfUanEncrypted()),
                includeSensitiveValues
        ));
        response.setEsicNumber(maskIfNeeded(
                decrypt(details.getEsicNumberEncrypted()),
                includeSensitiveValues
        ));
        response.setPayrollReady(
                hasText(response.getAccountHolderName())
                        && hasText(decrypt(details.getAccountNumberEncrypted()))
                        && hasText(response.getIfscCode())
        );
        return response;
    }

    private Employee getEmployeeForUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() != Role.EMPLOYEE) {
            throw new BusinessException("Employee self-service is only available to employees");
        }
        if (user.getEmployee() == null) {
            throw new BusinessException("Employee account is not linked to an employee record");
        }
        return user.getEmployee();
    }

    private Employee getEmployee(Long employeeId) {
        return employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));
    }

    private String maskIfNeeded(String value, boolean includeSensitiveValues) {
        if (value == null || includeSensitiveValues) {
            return value;
        }
        int visibleCharacters = Math.min(4, value.length());
        return "*".repeat(value.length() - visibleCharacters)
                + value.substring(value.length() - visibleCharacters);
    }

    private String encryptNormalized(String value) {
        return encryptionService.encrypt(normalize(value));
    }

    private String encryptUppercase(String value) {
        return encryptionService.encrypt(uppercase(value));
    }

    private String encryptOptional(String value) {
        return encryptionService.encrypt(normalizeOptional(value));
    }

    private String encryptUppercaseOptional(String value) {
        return encryptionService.encrypt(uppercaseOptional(value));
    }

    private String decrypt(String value) {
        return encryptionService.decrypt(value);
    }

    private String normalize(String value) {
        return value.trim();
    }

    private String normalizeOptional(String value) {
        String normalized = value == null ? null : value.trim();
        return normalized == null || normalized.isEmpty() ? null : normalized;
    }

    private String uppercase(String value) {
        return normalize(value).toUpperCase(java.util.Locale.ROOT);
    }

    private String uppercaseOptional(String value) {
        String normalized = normalizeOptional(value);
        return normalized == null ? null : normalized.toUpperCase(java.util.Locale.ROOT);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
