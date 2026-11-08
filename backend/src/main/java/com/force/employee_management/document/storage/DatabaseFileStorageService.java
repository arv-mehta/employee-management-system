package com.force.employee_management.document.storage;

import com.force.employee_management.document.entity.DocumentFileContent;
import com.force.employee_management.document.repository.DocumentFileContentRepository;
import com.force.employee_management.document.service.FileStorageService;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@Service
@Profile("demo")
public class DatabaseFileStorageService implements FileStorageService {

    private final DocumentFileContentRepository repository;

    public DatabaseFileStorageService(DocumentFileContentRepository repository) {
        this.repository = repository;
    }

    @Override
    public String store(MultipartFile file) {
        try {
            String storedFileName = UUID.randomUUID().toString();
            DocumentFileContent content = new DocumentFileContent();
            content.setStoredFileName(storedFileName);
            content.setContent(file.getBytes());
            repository.save(content);
            return storedFileName;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read uploaded document", ex);
        }
    }

    @Override
    public byte[] load(String storedFileName) {
        return repository.findById(storedFileName)
                .map(DocumentFileContent::getContent)
                .orElseThrow(() -> new IllegalArgumentException("Document file not found"));
    }

    @Override
    public void delete(String storedFileName) {
        repository.deleteById(storedFileName);
    }
}
