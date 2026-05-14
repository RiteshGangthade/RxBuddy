package com.rxbuddy.iam.user.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.rxbuddy.iam.user.User;
import com.rxbuddy.iam.user.UserTenant;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserResponse {

    private Long id;
    private String name;
    private String phone;
    private String email;
    private String profilePhotoPath;
    private Boolean isActive;
    private LocalDateTime lastLoginAt;
    private Long roleId;
    private String roleName;
    private String roleCode;
    private Long storeId;
    private LocalDateTime createdAt;

    public static UserResponse fromEntity(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .phone(user.getPhone())
                .email(user.getEmail())
                .profilePhotoPath(user.getProfilePhotoPath())
                .isActive(user.getIsActive())
                .lastLoginAt(user.getLastLoginAt())
                .createdAt(user.getCreatedAt())
                .build();
    }

    public static UserResponse fromEntityWithTenant(User user, UserTenant userTenant) {
        UserResponseBuilder builder = UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .phone(user.getPhone())
                .email(user.getEmail())
                .profilePhotoPath(user.getProfilePhotoPath())
                .isActive(user.getIsActive())
                .lastLoginAt(user.getLastLoginAt())
                .createdAt(user.getCreatedAt())
                .storeId(userTenant.getStoreId());

        if (userTenant.getRole() != null) {
            builder.roleId(userTenant.getRole().getId())
                    .roleName(userTenant.getRole().getName())
                    .roleCode(userTenant.getRole().getCode());
        }

        return builder.build();
    }
}
