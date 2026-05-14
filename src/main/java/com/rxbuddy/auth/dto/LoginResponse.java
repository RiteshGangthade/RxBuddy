package com.rxbuddy.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LoginResponse {

    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private long expiresIn;
    private UserInfo user;
    private List<TenantInfo> tenants;
    private boolean requiresTenantSelection;

    @Data
    @Builder
    public static class UserInfo {
        private Long id;
        private String name;
        private String phone;
        private String email;
        private String role;
        private Long tenantId;
        private Long storeId;
        private String tenantName;
    }

    @Data
    @Builder
    public static class TenantInfo {
        private Long tenantId;
        private String tenantName;
        private String role;
        private Long storeId;
    }
}
