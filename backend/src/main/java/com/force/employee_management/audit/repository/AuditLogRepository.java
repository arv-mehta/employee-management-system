package com.force.employee_management.audit.repository;

import com.force.employee_management.audit.entity.AuditEntityType;
import com.force.employee_management.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    Page<AuditLog> findAllByOrderByOccurredAtDesc(Pageable pageable);

    Page<AuditLog> findByEntityTypeOrderByOccurredAtDesc(
            AuditEntityType entityType,
            Pageable pageable
    );

    Page<AuditLog> findByEntityIdOrderByOccurredAtDesc(
            Long entityId,
            Pageable pageable
    );

    Page<AuditLog> findByEntityTypeAndEntityIdOrderByOccurredAtDesc(
            AuditEntityType entityType,
            Long entityId,
            Pageable pageable
    );
}
