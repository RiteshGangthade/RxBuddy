package com.rxbuddy.iam.role.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.rxbuddy.iam.role.Permission;
import com.rxbuddy.iam.role.Role;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RoleResponse {

    private Long id;
    private String name;
    private String code;
    private String description;
    private Boolean isSystemRole;
    private Boolean isActive;
    private List<PermissionResponse> permissions;

    public static RoleResponse fromEntity(Role role) {
        return RoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .code(role.getCode())
                .description(role.getDescription())
                .isSystemRole(role.getIsSystemRole())
                .isActive(role.getIsActive())
                .permissions(role.getPermissions() != null
                        ? role.getPermissions().stream()
                            .map(PermissionResponse::fromEntity)
                            .toList()
                        : null)
                .build();
    }

    @Data
    @Builder
    public static class PermissionResponse {
        private Long id;
        private String module;
        private String action;
        private String code;
        private String description;

        public static PermissionResponse fromEntity(Permission permission) {
            return PermissionResponse.builder()
                    .id(permission.getId())
                    .module(permission.getModule())
                    .action(permission.getAction())
                    .code(permission.getCode())
                    .description(permission.getDescription())
                    .build();
        }
    }
}
