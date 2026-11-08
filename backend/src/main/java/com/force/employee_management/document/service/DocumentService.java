package com.force.employee_management.document.service;

import com.force.employee_management.common.exception.BusinessException;
import com.force.employee_management.common.exception.ResourceNotFoundException;
import com.force.employee_management.document.dto.DocumentResponse;
import com.force.employee_management.document.entity.EmployeeDocument;
import com.force.employee_management.document.repository.EmployeeDocumentRepository;
import com.force.employee_management.employee.entity.Employee;
import com.force.employee_management.employee.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.force.employee_management.auth.entity.User;
import com.force.employee_management.auth.repository.UserRepository;

import java.util.List;

@Service
public class DocumentService {

    private static final List<String> ALLOWED_TYPES = List.of(
            "AADHAAR",
            "PAN",
            "OTHER"
    );

    private static final List<String> ALLOWED_CONTENT_TYPES = List.of(
            "application/pdf",
            "image/jpeg",
            "image/png"
    );

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private final EmployeeDocumentRepository documentRepository;
    private final EmployeeRepository employeeRepository;
    private final FileStorageService fileStorageService;
    private final UserRepository userRepository;

    public DocumentService(
            EmployeeDocumentRepository documentRepository,
            EmployeeRepository employeeRepository,
            FileStorageService fileStorageService, UserRepository userRepository
    ) {
        this.documentRepository = documentRepository;
        this.employeeRepository = employeeRepository;
        this.fileStorageService = fileStorageService;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> getEmployeeDocuments(Long employeeId) {

        if (!employeeRepository.existsById(employeeId)) {
            throw new ResourceNotFoundException(
                    "Employee not found"
            );
        }

        return documentRepository
                .findByEmployeeIdOrderByCreatedAtDesc(employeeId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public DocumentResponse uploadDocument(
            Long employeeId,
            String documentType,
            MultipartFile file
    ) {

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Employee not found"
                        )
                );

        validateDocument(documentType, file);

        if (!"OTHER".equals(documentType)
                && documentRepository.existsByEmployeeIdAndDocumentType(
                employeeId,
                documentType
        )) {
            throw new BusinessException(
                    employee.getFullName()
                            + " already has a "
                            + documentType
                            + " document"
            );
        }

        String storedFileName = fileStorageService.store(file);

        try {

            EmployeeDocument document = new EmployeeDocument();

            document.setEmployee(employee);
            document.setDocumentType(documentType);
            document.setFileName(file.getOriginalFilename());
            document.setStoredFileName(storedFileName);
            document.setContentType(file.getContentType());
            document.setFileSize(file.getSize());

            return mapToResponse(
                    documentRepository.save(document)
            );

        } catch (RuntimeException ex) {

            fileStorageService.delete(storedFileName);

            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public byte[] downloadDocument(Long documentId) {

        EmployeeDocument document = getDocument(documentId);

        return fileStorageService.load(
                document.getStoredFileName()
        );
    }

    @Transactional(readOnly = true)
    public EmployeeDocument getDocument(Long documentId) {

        return documentRepository.findById(documentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Document not found"
                        )
                );
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> getDocumentsForUser(
            String username
    ) {

        Employee employee = getEmployeeForUser(username);

        return documentRepository
                .findByEmployeeIdOrderByCreatedAtDesc(employee.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public DocumentResponse uploadDocumentForUser(
            String username,
            String documentType,
            MultipartFile file
    ) {

        Employee employee = getEmployeeForUser(username);

        validateDocument(documentType, file);

        if (!"OTHER".equals(documentType)
                && documentRepository.existsByEmployeeIdAndDocumentType(
                employee.getId(),
                documentType
        )) {

            throw new BusinessException(
                    "You already have a "
                            + documentType
                            + " document"
            );
        }

        String storedFileName =
                fileStorageService.store(file);

        try {

            EmployeeDocument document =
                    new EmployeeDocument();

            document.setEmployee(employee);
            document.setDocumentType(documentType);
            document.setFileName(file.getOriginalFilename());
            document.setStoredFileName(storedFileName);
            document.setContentType(file.getContentType());
            document.setFileSize(file.getSize());

            return mapToResponse(
                    documentRepository.save(document)
            );

        } catch (RuntimeException ex) {

            fileStorageService.delete(storedFileName);

            throw ex;
        }
    }

    @Transactional
    public void deleteDocument(Long documentId) {

        EmployeeDocument document = getDocument(documentId);

        fileStorageService.delete(
                document.getStoredFileName()
        );

        documentRepository.delete(document);
    }

    private void validateDocument(
            String documentType,
            MultipartFile file
    ) {

        if (documentType == null
                || !ALLOWED_TYPES.contains(documentType)) {

            throw new BusinessException(
                    "Invalid document type"
            );
        }

        if (file == null || file.isEmpty()) {
            throw new BusinessException(
                    "Document file is required"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(
                    "File size cannot exceed 10 MB"
            );
        }

        if (file.getContentType() == null
                || !ALLOWED_CONTENT_TYPES.contains(
                file.getContentType()
        )) {

            throw new BusinessException(
                    "Only PDF, JPG and PNG files are allowed"
            );
        }
    }

    private DocumentResponse mapToResponse(
            EmployeeDocument document
    ) {

        DocumentResponse response =
                new DocumentResponse();

        response.setId(document.getId());

        response.setEmployeeId(
                document.getEmployee().getId()
        );

        response.setEmployeeCode(
                document.getEmployee().getEmployeeCode()
        );

        response.setEmployeeName(
                document.getEmployee().getFullName()
        );

        response.setDocumentType(
                document.getDocumentType()
        );

        response.setFileName(
                document.getFileName()
        );

        response.setContentType(
                document.getContentType()
        );

        response.setFileSize(
                document.getFileSize()
        );

        response.setCreatedAt(
                document.getCreatedAt()
        );

        return response;
    }

    @Transactional(readOnly = true)
    public EmployeeDocument getDocumentForUser(
            Long documentId,
            String username
    ) {

        Employee employee = getEmployeeForUser(username);

        EmployeeDocument document =
                documentRepository.findById(documentId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Document not found"
                                )
                        );

        if (!document.getEmployee().getId()
                .equals(employee.getId())) {

            throw new BusinessException(
                    "You are not authorized to access this document"
            );
        }

        return document;
    }

    @Transactional
    public void deleteDocumentForUser(
            Long documentId,
            String username
    ) {

        EmployeeDocument document =
                getDocumentForUser(
                        documentId,
                        username
                );

        fileStorageService.delete(
                document.getStoredFileName()
        );

        documentRepository.delete(document);
    }

    private Employee getEmployeeForUser(String username) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"
                        )
                );

        if (user.getEmployee() == null) {
            throw new ResourceNotFoundException(
                    "Employee profile not linked to user"
            );
        }

        return user.getEmployee();
    }
}
