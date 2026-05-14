package com.rxbuddy.common.storage;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

public interface StorageService {

    String store(MultipartFile file, String directory);

    InputStream retrieve(String filePath);

    void delete(String filePath);

    String getUrl(String filePath);
}
