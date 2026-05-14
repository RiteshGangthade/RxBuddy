package com.rxbuddy.common.storage;

import com.rxbuddy.common.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LocalStorageService implements StorageService {

    private final AppProperties appProperties;

    @Override
    public String store(MultipartFile file, String directory) {
        try {
            Path uploadDir = Paths.get(appProperties.getFile().getUploadPath(), directory);
            Files.createDirectories(uploadDir);

            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null && originalFilename.contains(".")
                    ? originalFilename.substring(originalFilename.lastIndexOf("."))
                    : "";
            String filename = UUID.randomUUID() + extension;

            Path filePath = uploadDir.resolve(filename);
            file.transferTo(filePath.toFile());

            return directory + "/" + filename;
        } catch (IOException e) {
            log.error("Failed to store file", e);
            throw new RuntimeException("Failed to store file", e);
        }
    }

    @Override
    public InputStream retrieve(String filePath) {
        try {
            Path path = Paths.get(appProperties.getFile().getUploadPath(), filePath);
            return new FileInputStream(path.toFile());
        } catch (IOException e) {
            throw new RuntimeException("Failed to retrieve file: " + filePath, e);
        }
    }

    @Override
    public void delete(String filePath) {
        try {
            Path path = Paths.get(appProperties.getFile().getUploadPath(), filePath);
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.error("Failed to delete file: {}", filePath, e);
        }
    }

    @Override
    public String getUrl(String filePath) {
        return "/uploads/" + filePath;
    }
}
