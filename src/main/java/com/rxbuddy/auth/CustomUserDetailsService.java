package com.rxbuddy.auth;

import com.rxbuddy.common.security.UserPrincipal;
import com.rxbuddy.iam.role.Permission;
import com.rxbuddy.iam.role.PermissionRepository;
import com.rxbuddy.iam.role.Role;
import com.rxbuddy.iam.user.User;
import com.rxbuddy.iam.user.UserRepository;
import com.rxbuddy.iam.user.UserTenant;
import com.rxbuddy.iam.user.UserTenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final UserTenantRepository userTenantRepository;
    private final PermissionRepository permissionRepository;

    /**
     * Username format: "phone:tenantId" (e.g., "9999999999:1" or "9999999999:null")
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String[] parts = username.split(":");
        String phone = parts[0];
        Long tenantId = parts.length > 1 && !"null".equals(parts[1]) ? Long.parseLong(parts[1]) : null;

        User user = userRepository.findByPhoneAndIsActiveTrue(phone)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + phone));

        if (tenantId == null) {
            return buildSuperAdminPrincipal(user);
        }

        return buildTenantUserPrincipal(user, tenantId);
    }

    public UserPrincipal loadUserForTenant(User user, Long tenantId) {
        if (tenantId == null) {
            return buildSuperAdminPrincipal(user);
        }
        return buildTenantUserPrincipal(user, tenantId);
    }

    private UserPrincipal buildSuperAdminPrincipal(User user) {
        Set<String> permissions = permissionRepository.findAll().stream()
                .map(Permission::getCode)
                .collect(Collectors.toSet());

        return new UserPrincipal(
                user.getId(), user.getPhone(), user.getEmail(), user.getPasswordHash(),
                user.getName(), null, null, "SUPER_ADMIN", user.getIsActive(), permissions
        );
    }

    private UserPrincipal buildTenantUserPrincipal(User user, Long tenantId) {
        UserTenant userTenant = userTenantRepository.findByUserIdAndTenantIdWithRole(user.getId(), tenantId)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "User " + user.getPhone() + " not associated with tenant " + tenantId));

        Role role = userTenant.getRole();
        Set<String> permissions = role.getPermissions().stream()
                .map(Permission::getCode)
                .collect(Collectors.toSet());

        return new UserPrincipal(
                user.getId(), user.getPhone(), user.getEmail(), user.getPasswordHash(),
                user.getName(), tenantId, userTenant.getStoreId(), role.getCode(),
                user.getIsActive(), permissions
        );
    }
}
