package com.force.employee_management.document.controller;

import com.force.employee_management.document.dto.DocumentResponse;
import com.force.employee_management.document.entity.EmployeeDocument;
import com.force.employee_management.document.service.DocumentService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    // =========================
    // ADMIN APIs
    // =========================

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<List<DocumentResponse>> getEmployeeDocuments(
            @PathVariable Long employeeId
    ) {

        return ResponseEntity.ok(
                documentService.getEmployeeDocuments(employeeId)
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PostMapping(
            value = "/employee/{employeeId}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<DocumentResponse> uploadDocument(
            @PathVariable Long employeeId,
            @RequestParam String documentType,
            @RequestParam MultipartFile file
    ) {

        return ResponseEntity.ok(
                documentService.uploadDocument(
                        employeeId,
                        documentType,
                        file
                )
        );
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @GetMapping("/{documentId}/download")
    public ResponseEntity<byte[]> downloadDocument(
            @PathVariable Long documentId
    ) {

        EmployeeDocument document =
                documentService.getDocument(documentId);

        byte[] file =
                documentService.downloadDocument(documentId);

        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType(
                                document.getContentType()
                        )
                )
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition
                                .attachment()
                                .filename(document.getFileName())
                                .build()
                                .toString()
                )
                .body(file);
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @DeleteMapping("/{documentId}")
    public ResponseEntity<Void> deleteDocument(
            @PathVariable Long documentId
    ) {

        documentService.deleteDocument(documentId);

        return ResponseEntity.noContent().build();
    }

    // =========================
    // EMPLOYEE SELF-SERVICE APIs
    // =========================

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/me")
    public ResponseEntity<List<DocumentResponse>> getMyDocuments(
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                documentService.getDocumentsForUser(
                        authentication.getName()
                )
        );
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @PostMapping(
            value = "/me",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<DocumentResponse> uploadMyDocument(
            @RequestParam String documentType,
            @RequestParam MultipartFile file,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                documentService.uploadDocumentForUser(
                        authentication.getName(),
                        documentType,
                        file
                )
        );
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/me/{documentId}/download")
    public ResponseEntity<byte[]> downloadMyDocument(
            @PathVariable Long documentId,
            Authentication authentication
    ) {

        EmployeeDocument document =
                documentService.getDocumentForUser(
                        documentId,
                        authentication.getName()
                );

        byte[] file =
                documentService.downloadDocument(documentId);

        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType(
                                document.getContentType()
                        )
                )
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition
                                .attachment()
                                .filename(document.getFileName())
                                .build()
                                .toString()
                )
                .body(file);
    }

    @PreAuthorize("hasRole('EMPLOYEE')")
    @DeleteMapping("/me/{documentId}")
    public ResponseEntity<Void> deleteMyDocument(
            @PathVariable Long documentId,
            Authentication authentication
    ) {

        documentService.deleteDocumentForUser(
                documentId,
                authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }
}