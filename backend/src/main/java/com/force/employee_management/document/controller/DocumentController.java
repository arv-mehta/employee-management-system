package com.force.employee_management.document.controller;

import com.force.employee_management.document.dto.DocumentResponse;
import com.force.employee_management.document.entity.EmployeeDocument;
import com.force.employee_management.document.service.DocumentService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<List<DocumentResponse>> getEmployeeDocuments(
            @PathVariable Long employeeId
    ) {
        return ResponseEntity.ok(
                documentService.getEmployeeDocuments(employeeId)
        );
    }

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

    @DeleteMapping("/{documentId}")
    public ResponseEntity<Void> deleteDocument(
            @PathVariable Long documentId
    ) {

        documentService.deleteDocument(documentId);

        return ResponseEntity.noContent().build();
    }
}
