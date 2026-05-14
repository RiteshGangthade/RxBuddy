package com.rxbuddy.iam.user;

import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.DuplicateResourceException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.iam.role.Role;
import com.rxbuddy.iam.role.RoleRepository;
import com.rxbuddy.iam.user.dto.UserRequest;
import com.rxbuddy.iam.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserTenantRepository userTenantRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public List<UserResponse> getUsersByTenant(Long tenantId) {
        List<UserTenant> userTenants = userTenantRepository.findByTenantIdAndIsActiveTrue(tenantId);
        return userTenants.stream()
                .map(ut -> UserResponse.fromEntityWithTenant(ut.getUser(), ut))
                .toList();
    }

    public UserResponse getUserById(Long userId, Long tenantId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        UserTenant userTenant = userTenantRepository.findByUserIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("UserTenant", "userId", userId));
        return UserResponse.fromEntityWithTenant(user, userTenant);
    }

    @Transactional
    public UserResponse createUser(UserRequest request, Long tenantId) {
        if (userRepository.existsByPhone(request.getPhone())) {
            // User exists — check if already in this tenant
            User existingUser = userRepository.findByPhone(request.getPhone())
                    .orElseThrow(() -> new BadRequestException("User lookup failed"));
            if (userTenantRepository.findByUserIdAndTenantId(existingUser.getId(), tenantId).isPresent()) {
                throw new DuplicateResourceException("phone", request.getPhone());
            }
            // Add existing user to this tenant
            return addUserToTenant(existingUser, request, tenantId);
        }

        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new BadRequestException("Password is required for new users");
        }

        User user = User.builder()
                .name(request.getName())
                .phone(request.getPhone())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .isActive(true)
                .build();
        user = userRepository.save(user);

        return addUserToTenant(user, request, tenantId);
    }

    @Transactional
    public UserResponse updateUser(Long userId, UserRequest request, Long tenantId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        UserTenant userTenant = userTenantRepository.findByUserIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("UserTenant", "userId", userId));

        user.setName(request.getName());
        user.setEmail(request.getEmail());

        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }

        Role role = roleRepository.findById(request.getRoleId())
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", request.getRoleId()));
        userTenant.setRole(role);
        userTenant.setStoreId(request.getStoreId());

        userRepository.save(user);
        userTenantRepository.save(userTenant);

        return UserResponse.fromEntityWithTenant(user, userTenant);
    }

    @Transactional
    public void deactivateUser(Long userId, Long tenantId) {
        UserTenant userTenant = userTenantRepository.findByUserIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("UserTenant", "userId", userId));
        userTenant.setIsActive(false);
        userTenantRepository.save(userTenant);
    }

    private UserResponse addUserToTenant(User user, UserRequest request, Long tenantId) {
        Role role = roleRepository.findById(request.getRoleId())
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", request.getRoleId()));

        UserTenant userTenant = UserTenant.builder()
                .user(user)
                .tenantId(tenantId)
                .storeId(request.getStoreId())
                .role(role)
                .isActive(true)
                .build();
        userTenantRepository.save(userTenant);

        return UserResponse.fromEntityWithTenant(user, userTenant);
    }
}
