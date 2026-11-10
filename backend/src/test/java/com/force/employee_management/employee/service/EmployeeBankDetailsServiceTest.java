package com.force.employee_management.employee.service;

import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.auth.entity.Role;
import com.force.employee_management.auth.entity.User;
import com.force.employee_management.auth.repository.UserRepository;
import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.employee.dto.EmployeeBankDetailsRequest;
import com.force.employee_management.employee.dto.EmployeeBankDetailsResponse;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.entity.EmployeeBankDetails;
import com.force.employee_management.employee.repository.EmployeeBankDetailsRepository;
import com.force.employee_management.employee.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeBankDetailsServiceTest {

    @Mock
    private EmployeeBankDetailsRepository bankDetailsRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditLogService auditLogService;

    private EmployeeBankDetailsService service;
    private Employee employee;

    @BeforeEach
    void setUp() {
        service = new EmployeeBankDetailsService(
                bankDetailsRepository,
                employeeRepository,
                userRepository,
                new SensitiveFieldEncryptionService("test-only-bank-encryption-key"),
                auditLogService
        );
        employee = new Employee();
        employee.setId(42L);
    }

    @Test
    void employeeUpdateUsesLinkedEmployeeAndReturnsMaskedValues() {
        User user = User.builder()
                .username("employee-42")
                .role(Role.EMPLOYEE)
                .employee(employee)
                .build();
        when(userRepository.findByUsername("employee-42")).thenReturn(Optional.of(user));
        when(bankDetailsRepository.findByEmployeeId(42L)).thenReturn(Optional.empty());
        when(bankDetailsRepository.save(any(EmployeeBankDetails.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EmployeeBankDetailsResponse response = service.updateMyBankDetails(
                validRequest(),
                "employee-42"
        );

        ArgumentCaptor<EmployeeBankDetails> detailsCaptor =
                ArgumentCaptor.forClass(EmployeeBankDetails.class);
        verify(bankDetailsRepository).save(detailsCaptor.capture());
        EmployeeBankDetails saved = detailsCaptor.getValue();

        assertEquals(42L, response.getEmployeeId());
        assertEquals("********9012", response.getAccountNumber());
        assertEquals("******234F", response.getPanNumber());
        assertNotEquals("123456789012", saved.getAccountNumberEncrypted());
        assertFalse(saved.getAccountNumberEncrypted().contains("123456789012"));
        assertEquals("123456789012", decrypt(saved.getAccountNumberEncrypted()));
        assertTrue(response.isPayrollReady());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> auditDetailsCaptor =
                ArgumentCaptor.forClass(Map.class);
        verify(auditLogService).record(
                org.mockito.ArgumentMatchers.eq("employee-42"),
                org.mockito.ArgumentMatchers.eq(AuditEntityType.EMPLOYEE),
                org.mockito.ArgumentMatchers.eq(42L),
                org.mockito.ArgumentMatchers.eq("BANK_DETAILS_CREATED"),
                auditDetailsCaptor.capture()
        );
        String auditPayload = auditDetailsCaptor.getValue().toString();
        assertTrue(auditPayload.contains("accountNumber"));
        assertFalse(auditPayload.contains("123456789012"));
        assertFalse(auditPayload.contains("ABCDE1234F"));
    }

    @Test
    void refusesSelfServiceForNonEmployeeUser() {
        User user = User.builder()
                .username("admin")
                .role(Role.ADMIN)
                .employee(employee)
                .build();
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));

        assertThrows(BusinessException.class, () -> service.getMyBankDetails("admin"));
        verify(bankDetailsRepository, never()).findByEmployeeId(any());
    }

    @Test
    void masksSensitiveValuesOutsideExplicitEditView() {
        User user = User.builder()
                .username("employee-42")
                .role(Role.EMPLOYEE)
                .employee(employee)
                .build();
        SensitiveFieldEncryptionService encryption =
                new SensitiveFieldEncryptionService("test-only-bank-encryption-key");
        EmployeeBankDetails details = new EmployeeBankDetails();
        details.setEmployee(employee);
        details.setAccountHolderNameEncrypted(encryption.encrypt("Asha Kumar"));
        details.setAccountNumberEncrypted(encryption.encrypt("123456789012"));
        details.setIfscCodeEncrypted(encryption.encrypt("SBIN0001234"));
        details.setPanNumberEncrypted(encryption.encrypt("ABCDE1234F"));
        details.setPfUanEncrypted(encryption.encrypt("123456789012"));
        details.setEsicNumberEncrypted(encryption.encrypt("12345678901234567"));

        when(userRepository.findByUsername("employee-42")).thenReturn(Optional.of(user));
        when(bankDetailsRepository.findByEmployeeId(42L)).thenReturn(Optional.of(details));

        EmployeeBankDetailsResponse masked = service.getMyBankDetails("employee-42");
        EmployeeBankDetailsResponse editable = service.getMyBankDetailsForEdit("employee-42");

        assertEquals("********9012", masked.getAccountNumber());
        assertEquals("******234F", masked.getPanNumber());
        assertEquals("********9012", masked.getPfUan());
        assertEquals("*************4567", masked.getEsicNumber());
        assertEquals("123456789012", editable.getAccountNumber());
        assertEquals("ABCDE1234F", editable.getPanNumber());
        assertEquals("12345678901234567", editable.getEsicNumber());
    }

    @Test
    void returnsIncompleteEmptyProfileForEmployeeWithoutBankDetails() {
        User user = User.builder()
                .username("employee-42")
                .role(Role.EMPLOYEE)
                .employee(employee)
                .build();
        when(userRepository.findByUsername("employee-42")).thenReturn(Optional.of(user));
        when(bankDetailsRepository.findByEmployeeId(42L)).thenReturn(Optional.empty());

        EmployeeBankDetailsResponse response = service.getMyBankDetails("employee-42");

        assertEquals(42L, response.getEmployeeId());
        assertFalse(response.isPayrollReady());
        assertNull(response.getAccountNumber());
    }

    private EmployeeBankDetailsRequest validRequest() {
        EmployeeBankDetailsRequest request = new EmployeeBankDetailsRequest();
        request.setAccountHolderName("Asha Kumar");
        request.setAccountNumber("123456789012");
        request.setIfscCode("sbin0001234");
        request.setPanNumber("abcde1234f");
        request.setPfUan("MH/ABC/12345");
        request.setEsicNumber("12345678901234567");
        return request;
    }

    private String decrypt(String encrypted) {
        return new SensitiveFieldEncryptionService("test-only-bank-encryption-key").decrypt(encrypted);
    }
}
