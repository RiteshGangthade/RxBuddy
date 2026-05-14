package com.rxbuddy.common.storage;

import com.rxbuddy.common.config.AppProperties;
import io.minio.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.UUID;

@Slf4j
@Service
@Primary
@RequiredArgsConstructor
public class MinioStorageService implements StorageService {

    private final MinioClient minioClient;
    private final AppProperties appProperties;

    @Override
    public String store(MultipartFile file, String directory) {
        try {
            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null && originalFilename.contains(".")
                    ? originalFilename.substring(originalFilename.lastIndexOf("."))
                    : "";
            String objectName = directory + "/" + UUID.randomUUID() + extension;

            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(getBucket())
                    .object(objectName)
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());

            log.debug("Stored file in MinIO: {}/{}", getBucket(), objectName);
            return objectName;
        } catch (Exception e) {
            log.error("Failed to store file in MinIO", e);
            throw new RuntimeException("Failed to store file in MinIO", e);
        }
    }

    @Override
    public InputStream retrieve(String filePath) {
        try {
            return minioClient.getObject(GetObjectArgs.builder()
                    .bucket(getBucket())
                    .object(filePath)
                    .build());
        } catch (Exception e) {
            log.error("Failed to retrieve file from MinIO: {}", filePath, e);
            throw new RuntimeException("Failed to retrieve file: " + filePath, e);
        }
    }

    @Override
    public void delete(String filePath) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(getBucket())
                    .object(filePath)
                    .build());
            log.debug("Deleted file from MinIO: {}", filePath);
        } catch (Exception e) {
            log.error("Failed to delete file from MinIO: {}", filePath, e);
        }
    }

    @Override
    public String getUrl(String filePath) {
        return appProperties.getMinio().getEndpoint() + "/" + getBucket() + "/" + filePath;
    }

    private String getBucket() {
        return appProperties.getMinio().getBucket();
    }
}
