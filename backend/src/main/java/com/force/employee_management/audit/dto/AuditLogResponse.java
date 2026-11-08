package com.force.employee_management.audit.dto;

import com.force.employee_management.audit.entity.AuditEntityType;

import java.time.LocalDateTime;
import java.util.Map;

public record AuditLogResponse(
        Long id,
        String actorUsername,
        AuditEntityType entityType,
        Long entityId,
        String action,
        Map<String, Object> details,
        LocalDateTime occurredAt
) {
}
