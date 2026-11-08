package com.force.employee_management.document.storage;

import com.force.employee_management.document.service.FileStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;

@Service
@Profile("!demo")
public class LocalFileStorageService implements FileStorageService {

    private final Path storageLocation;

    public LocalFileStorageService(
            @Value("${app.document-storage-path:uploads/documents}")
            String storagePath
    ) {
        try {
            this.storageLocation = Paths.get(storagePath)
                    .toAbsolutePath()
                    .normalize();

            Files.createDirectories(this.storageLocation);

        } catch (IOException ex) {
            throw new RuntimeException(
                    "Could not initialize document storage",
                    ex
            );
        }
    }

    @Override
    public String store(MultipartFile file) {

        String originalFileName =
                StringUtils.cleanPath(
                        file.getOriginalFilename() == null
                                ? "file"
                                : file.getOriginalFilename()
                );

        String extension = "";

        int lastDot = originalFileName.lastIndexOf('.');

        if (lastDot >= 0) {
            extension = originalFileName.substring(lastDot);
        }

        String storedFileName =
                UUID.randomUUID() + extension;

        Path targetLocation =
                storageLocation.resolve(storedFileName)
                        .normalize();

        if (!targetLocation.startsWith(storageLocation)) {
            throw new IllegalArgumentException(
                    "Invalid file path"
            );
        }

        try {
            Files.copy(
                    file.getInputStream(),
                    targetLocation,
                    StandardCopyOption.REPLACE_EXISTING
            );

            return storedFileName;

        } catch (IOException ex) {
            throw new RuntimeException(
                    "Could not store file",
                    ex
            );
        }
    }

    @Override
    public byte[] load(String storedFileName) {

        Path fileLocation =
                storageLocation.resolve(storedFileName)
                        .normalize();

        if (!fileLocation.startsWith(storageLocation)) {
            throw new IllegalArgumentException(
                    "Invalid file path"
            );
        }

        try {
            return Files.readAllBytes(fileLocation);

        } catch (NoSuchFileException ex) {
            throw new IllegalArgumentException(
                    "Document file not found"
            );

        } catch (IOException ex) {
            throw new RuntimeException(
                    "Could not read document",
                    ex
            );
        }
    }

    @Override
    public void delete(String storedFileName) {

        Path fileLocation =
                storageLocation.resolve(storedFileName)
                        .normalize();

        if (!fileLocation.startsWith(storageLocation)) {
            throw new IllegalArgumentException(
                    "Invalid file path"
            );
        }

        try {
            Files.deleteIfExists(fileLocation);

        } catch (IOException ex) {
            throw new RuntimeException(
                    "Could not delete document",
                    ex
            );
        }
    }
}
