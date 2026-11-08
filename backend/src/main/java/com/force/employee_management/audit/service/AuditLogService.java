package com.force.employee_management.audit.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.force.employee_management.audit.dto.AuditLogResponse;
import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.entity.AuditLog;
import com.force.employee_management.audit.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class AuditLogService {

    private static final TypeReference<Map<String, Object>> DETAILS_TYPE =
            new TypeReference<>() {
            };

    private final AuditLogRepository repository;
    private final ObjectMapper objectMapper;

    public AuditLogService(
            AuditLogRepository repository,
            ObjectMapper objectMapper
    ) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void record(
            String actorUsername,
            AuditEntityType entityType,
            Long entityId,
            String action,
            Map<String, Object> details
    ) {
        AuditLog log = new AuditLog();
        log.setActorUsername(actorUsername);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setAction(action);
        log.setDetails(writeDetails(details));
        repository.save(log);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getLogs(
            AuditEntityType entityType,
            Long entityId,
            int page,
            int size
    ) {
        if (page < 0) {
            throw new IllegalArgumentException("Page must be zero or greater");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("Page size must be between 1 and 100");
        }

        PageRequest pageable = PageRequest.of(page, size);
        Page<AuditLog> logs;

        if (entityType != null && entityId != null) {
            logs = repository.findByEntityTypeAndEntityIdOrderByOccurredAtDesc(
                    entityType,
                    entityId,
                    pageable
            );
        } else if (entityType != null) {
            logs = repository.findByEntityTypeOrderByOccurredAtDesc(entityType, pageable);
        } else if (entityId != null) {
            logs = repository.findByEntityIdOrderByOccurredAtDesc(entityId, pageable);
        } else {
            logs = repository.findAllByOrderByOccurredAtDesc(pageable);
        }

        return logs.map(this::mapToResponse);
    }

    private String writeDetails(Map<String, Object> details) {
        try {
            return objectMapper.writeValueAsString(details);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize audit details", ex);
        }
    }

    private AuditLogResponse mapToResponse(AuditLog log) {
        try {
            Map<String, Object> details =
                    objectMapper.readValue(log.getDetails(), DETAILS_TYPE);
            return new AuditLogResponse(
                    log.getId(),
                    log.getActorUsername(),
                    log.getEntityType(),
                    log.getEntityId(),
                    log.getAction(),
                    details,
                    log.getOccurredAt()
            );
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Could not read audit details for log " + log.getId(),
                    ex
            );
        }
    }
}
