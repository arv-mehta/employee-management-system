package com.force.employee_management.document.repository;

import com.force.employee_management.document.entity.DocumentFileContent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentFileContentRepository
        extends JpaRepository<DocumentFileContent, String> {
}
