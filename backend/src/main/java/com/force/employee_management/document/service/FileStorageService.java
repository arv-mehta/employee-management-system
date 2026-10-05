package com.force.employee_management.document.service;

import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {

    String store(MultipartFile file);

    byte[] load(String storedFileName);

    void delete(String storedFileName);
}
