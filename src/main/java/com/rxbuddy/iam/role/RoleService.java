package com.rxbuddy.iam.role;

import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.iam.role.dto.RoleRequest;
import com.rxbuddy.iam.role.dto.RoleResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    public List<RoleResponse> getAvailableRoles(Long tenantId) {
        return roleRepository.findAvailableRoles(tenantId).stream()
                .map(RoleResponse::fromEntity)
                .toList();
    }

    public List<RoleResponse> getSystemRoles() {
        return roleRepository.findByTenantIdIsNullAndIsSystemRoleTrue().stream()
                .map(RoleResponse::fromEntity)
                .toList();
    }

    public RoleResponse getRoleById(Long id) {
        Role role = roleRepository.findByIdWithPermissions(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", id));
        return RoleResponse.fromEntity(role);
    }

    @Transactional
    public RoleResponse createRole(RoleRequest request) {
        Role role = Role.builder()
                .name(request.getName())
                .code(request.getCode().toUpperCase())
                .description(request.getDescription())
                .isSystemRole(true)
                .isActive(true)
                .build();

        if (request.getPermissionIds() != null && !request.getPermissionIds().isEmpty()) {
            List<Permission> permissions = permissionRepository.findAllById(request.getPermissionIds());
            if (permissions.size() != request.getPermissionIds().size()) {
                throw new BadRequestException("Some permission IDs are invalid");
            }
            role.setPermissions(new HashSet<>(permissions));
        }

        role = roleRepository.save(role);
        return RoleResponse.fromEntity(role);
    }

    @Transactional
    public RoleResponse updateRole(Long id, RoleRequest request) {
        Role role = roleRepository.findByIdWithPermissions(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", id));

        role.setName(request.getName());
        role.setDescription(request.getDescription());

        if (request.getPermissionIds() != null) {
            List<Permission> permissions = permissionRepository.findAllById(request.getPermissionIds());
            role.setPermissions(new HashSet<>(permissions));
        }

        role = roleRepository.save(role);
        return RoleResponse.fromEntity(role);
    }

    public List<RoleResponse.PermissionResponse> getAllPermissions() {
        return permissionRepository.findAllByOrderByModuleAscActionAsc().stream()
                .map(RoleResponse.PermissionResponse::fromEntity)
                .toList();
    }
}
