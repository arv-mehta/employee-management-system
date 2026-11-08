package com.force.employee_management.audit.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.entity.AuditLog;
import com.force.employee_management.audit.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository repository;

    @Test
    void recordsActorAndStructuredChangeDetails() throws Exception {
        AuditLogService service = new AuditLogService(repository, new ObjectMapper());

        service.record(
                "manager1",
                AuditEntityType.EMPLOYEE,
                42L,
                "EMPLOYEE_STATUS_CHANGED",
                Map.of("employmentStatus", Map.of("before", "ACTIVE", "after", "INACTIVE"))
        );

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(repository).save(logCaptor.capture());
        AuditLog saved = logCaptor.getValue();

        assertEquals("manager1", saved.getActorUsername());
        assertEquals(AuditEntityType.EMPLOYEE, saved.getEntityType());
        assertEquals(42L, saved.getEntityId());
        assertEquals(
                Map.of("employmentStatus", Map.of("before", "ACTIVE", "after", "INACTIVE")),
                new ObjectMapper().readValue(saved.getDetails(), Map.class)
        );
    }
}
