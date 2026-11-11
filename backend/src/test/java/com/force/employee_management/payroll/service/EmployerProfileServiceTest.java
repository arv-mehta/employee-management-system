package com.force.employee_management.payroll.service;

import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.service.AuditLogService;
import com.force.employee_management.payroll.dto.EmployerProfileRequest;
import com.force.employee_management.payroll.dto.EmployerProfileResponse;
import com.force.employee_management.payroll.entity.EmployerProfile;
import com.force.employee_management.payroll.repository.EmployerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployerProfileServiceTest {

    @Mock
    private EmployerProfileRepository repository;
    @Mock
    private AuditLogService auditLogService;

    private EmployerProfileService service;

    @BeforeEach
    void setUp() {
        service = new EmployerProfileService(repository, auditLogService);
    }

    @Test
    void savesEmployerProfileAndAuditsFieldNamesOnly() {
        EmployerProfileRequest request = request();
        when(repository.findById(EmployerProfile.SINGLETON_ID)).thenReturn(Optional.empty());
        when(repository.existsById(EmployerProfile.SINGLETON_ID)).thenReturn(false);
        when(repository.save(any(EmployerProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EmployerProfileResponse response = service.saveProfile(request, "admin");

        assertEquals("DEMO1234F", response.pan());
        assertEquals("ABCD12345E", response.tan());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> details =
                ArgumentCaptor.forClass(Map.class);
        verify(auditLogService).record(
                eq("admin"),
                eq(AuditEntityType.EMPLOYER_PROFILE),
                eq(EmployerProfile.SINGLETON_ID),
                eq("EMPLOYER_PROFILE_CREATED"),
                details.capture()
        );
        assertTrue(details.getValue().toString().contains("pan"));
        assertFalse(details.getValue().toString().contains("DEMO1234F"));
    }

    @Test
    void masksIdentifiersOnNormalReadAndReturnsFullValuesOnlyForEdit() {
        EmployerProfile profile = new EmployerProfile();
        profile.setCompanyName("Demo Works");
        profile.setPan("DEMO1234F");
        profile.setTan("ABCD12345E");
        when(repository.findById(EmployerProfile.SINGLETON_ID)).thenReturn(Optional.of(profile));

        EmployerProfileResponse masked = service.getMaskedProfile();
        EmployerProfileResponse editable = service.getProfileForEdit();

        assertEquals("******234F", masked.pan());
        assertEquals("******345E", masked.tan());
        assertEquals("DEMO1234F", editable.pan());
        assertEquals("ABCD12345E", editable.tan());
    }

    private EmployerProfileRequest request() {
        EmployerProfileRequest request = new EmployerProfileRequest();
        request.setCompanyName("Demo Works");
        request.setRegisteredAddress("1 Sample Road");
        request.setCity("Pune");
        request.setState("Maharashtra");
        request.setPinCode("411001");
        request.setPan("demo1234f");
        request.setTan("abcd12345e");
        return request;
    }
}
