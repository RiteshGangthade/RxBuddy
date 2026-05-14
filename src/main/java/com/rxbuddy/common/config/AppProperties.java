package com.rxbuddy.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Encryption encryption = new Encryption();
    private Cors cors = new Cors();
    private FileStorage file = new FileStorage();
    private Minio minio = new Minio();
    private Ai ai = new Ai();

    @Data
    public static class Jwt {
        private String secret;
        private long expiration = 900000; // 15 minutes
        private long refreshExpiration = 604800000; // 7 days
        private String issuer = "rxbuddy";
    }

    @Data
    public static class Encryption {
        private String masterKey;
        private String algorithm = "AES/GCM/NoPadding";
    }

    @Data
    public static class Cors {
        private String allowedOrigins;
        private String allowedMethods;
        private String allowedHeaders = "*";
        private long maxAge = 3600;
    }

    @Data
    public static class FileStorage {
        private String uploadPath = "./uploads";
        private String allowedExtensions = "jpg,jpeg,png,gif,pdf";
    }

    @Data
    public static class Minio {
        private String endpoint = "http://localhost:9000";
        private String accessKey = "rxbuddyminio";
        private String secretKey = "rxbuddyminio123";
        private String bucket = "rxbuddy";
    }

    @Data
    public static class Ai {
        private boolean enabled = false;
        private String geminiApiKey;
        private String geminiModel = "gemini-2.0-flash";
    }
}
