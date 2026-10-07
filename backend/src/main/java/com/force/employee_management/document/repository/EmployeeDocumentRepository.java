package com.force.employee_management.document.repository;

import com.force.employee_management.document.entity.EmployeeDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmployeeDocumentRepository
        extends JpaRepository<EmployeeDocument, Long> {

    List<EmployeeDocument> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);

    boolean existsByEmployeeIdAndDocumentType(
            Long employeeId,
            String documentType
    );

    long countByEmployeeId(Long employeeId);
}