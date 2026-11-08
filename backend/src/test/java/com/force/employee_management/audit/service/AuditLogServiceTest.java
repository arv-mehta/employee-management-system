package com.force.employee_management.audit.service;

import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.entity.AuditLog;
import com.force.employee_management.audit.repository.AuditLogRepository;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.assertj.core.api.Assertions.assertThat;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository repository;

    @Test
    void recordsActorAndStructuredChangeDetails() throws Exception {
        AuditLogService service = new AuditLogService(
                repository,
                JsonMapper.builder().build()
        );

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
                JsonMapper.builder().build().readValue(saved.getDetails(), Map.class)
        );
    }

    @Test
    void auditServiceUsesSpringBootJacksonAutoConfiguredMapper() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class))
                .withBean(AuditLogRepository.class, () -> repository)
                .withUserConfiguration(AuditLogService.class)
                .run(context -> {
                    assertThat(context).hasSingleBean(JsonMapper.class);
                    assertThat(context).hasSingleBean(AuditLogService.class);
                });
    }
}
