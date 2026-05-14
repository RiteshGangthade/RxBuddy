package com.rxbuddy.auth;

import com.rxbuddy.auth.dto.LoginRequest;
import com.rxbuddy.auth.dto.LoginResponse;
import com.rxbuddy.auth.dto.RefreshTokenRequest;
import com.rxbuddy.auth.dto.SignupRequest;
import com.rxbuddy.common.config.AppProperties;
import com.rxbuddy.common.encryption.EncryptionService;
import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.DuplicateResourceException;
import com.rxbuddy.common.security.JwtUtil;
import com.rxbuddy.common.security.UserPrincipal;
import com.rxbuddy.iam.role.Role;
import com.rxbuddy.iam.role.RoleRepository;
import com.rxbuddy.iam.user.*;
import com.rxbuddy.platform.plan.Plan;
import com.rxbuddy.platform.plan.PlanRepository;
import com.rxbuddy.platform.subscription.Subscription;
import com.rxbuddy.platform.subscription.SubscriptionRepository;
import com.rxbuddy.platform.tenant.Tenant;
import com.rxbuddy.platform.tenant.TenantRepository;
import com.rxbuddy.store.Store;
import com.rxbuddy.store.StoreRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final UserTenantRepository userTenantRepository;
    private final UserLoginHistoryRepository loginHistoryRepository;
    private final LoginAttemptService loginAttemptService;
    private final TenantRepository tenantRepository;
    private final StoreRepository storeRepository;
    private final PlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AppProperties appProperties;
    private final CustomUserDetailsService userDetailsService;

    @Transactional
    public LoginResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        // Rate limiting: check failed login attempts
        if (loginAttemptService.isAccountLocked(request.getPhone())) {
            throw new BadRequestException("Account temporarily locked due to too many failed login attempts. Try again after 30 minutes.");
        }

        User user = userRepository.findByPhoneAndIsActiveTrue(request.getPhone())
                .orElseThrow(() -> {
                    loginAttemptService.recordFailedAttempt(request.getPhone(), httpRequest.getRemoteAddr());
                    recordLoginAttempt(null, request.getTenantId(), httpRequest, "FAILED", "User not found");
                    return new BadCredentialsException("Invalid phone or password");
                });

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            loginAttemptService.recordFailedAttempt(request.getPhone(), httpRequest.getRemoteAddr());
            recordLoginAttempt(user.getId(), request.getTenantId(), httpRequest, "FAILED", "Invalid password");
            throw new BadCredentialsException("Invalid phone or password");
        }

        List<UserTenant> activeTenants = userTenantRepository.findByUserIdAndIsActiveTrue(user.getId());

        // Check if super admin (no tenant needed)
        boolean isSuperAdmin = activeTenants.stream()
                .anyMatch(ut -> "SUPER_ADMIN".equals(ut.getRole().getCode()));

        if (isSuperAdmin && request.getTenantId() == null) {
            UserPrincipal principal = userDetailsService.loadUserForTenant(user, null);
            recordLoginAttempt(user.getId(), null, httpRequest, "SUCCESS", null);
            user.setLastLoginAt(LocalDateTime.now());
            return buildLoginResponse(principal, user);
        }

        // Multi-tenant user: needs tenant selection
        if (request.getTenantId() == null && activeTenants.size() > 1) {
            List<LoginResponse.TenantInfo> tenantInfos = activeTenants.stream()
                    .map(ut -> {
                        Tenant tenant = tenantRepository.findById(ut.getTenantId()).orElse(null);
                        return LoginResponse.TenantInfo.builder()
                                .tenantId(ut.getTenantId())
                                .tenantName(tenant != null ? tenant.getName() : "Unknown")
                                .role(ut.getRole().getCode())
                                .storeId(ut.getStoreId())
                                .build();
                    })
                    .toList();

            return LoginResponse.builder()
                    .requiresTenantSelection(true)
                    .tenants(tenantInfos)
                    .build();
        }

        // Single tenant or tenant specified
        Long tenantId = request.getTenantId();
        if (tenantId == null && activeTenants.size() == 1) {
            tenantId = activeTenants.get(0).getTenantId();
        }

        if (tenantId == null) {
            throw new BadRequestException("Tenant selection is required");
        }

        // Check if tenant is active
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new BadRequestException("Tenant not found"));
        if (!tenant.getIsActive()) {
            throw new BadRequestException("Your pharmacy account has been deactivated. Please contact support.");
        }

        UserPrincipal principal = userDetailsService.loadUserForTenant(user, tenantId);
        recordLoginAttempt(user.getId(), tenantId, httpRequest, "SUCCESS", null);
        user.setLastLoginAt(LocalDateTime.now());
        return buildLoginResponse(principal, user);
    }

    @Transactional
    public LoginResponse refreshToken(RefreshTokenRequest request) {
        String token = request.getRefreshToken();

        if (!jwtUtil.validateToken(token) || !jwtUtil.isRefreshToken(token)) {
            throw new BadCredentialsException("Invalid refresh token");
        }

        String phone = jwtUtil.getPhoneFromToken(token);
        Long tenantId = jwtUtil.getTenantIdFromToken(token);

        User user = userRepository.findByPhoneAndIsActiveTrue(phone)
                .orElseThrow(() -> new BadCredentialsException("User not found"));

        UserPrincipal principal = userDetailsService.loadUserForTenant(user, tenantId);
        return buildLoginResponse(principal, user);
    }

    @Transactional
    public LoginResponse signup(SignupRequest request) {
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new DuplicateResourceException("phone", request.getPhone());
        }

        if (request.getEmail() != null && userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("email", request.getEmail());
        }

        // Get plan (default to FREE)
        String planCode = request.getPlanCode() != null ? request.getPlanCode() : "FREE";
        Plan plan = planRepository.findByCode(planCode)
                .orElseThrow(() -> new BadRequestException("Invalid plan code: " + planCode));

        // Create tenant
        String encryptionKey = EncryptionService.generateEncryptionKey();
        Tenant tenant = Tenant.builder()
                .name(request.getStoreName())
                .ownerName(request.getName())
                .phone(request.getPhone())
                .email(request.getEmail())
                .encryptionKey(encryptionKey)
                .isActive(true)
                .build();
        tenant = tenantRepository.save(tenant);

        // Create default store
        Store store = Store.builder()
                .name(request.getStoreName())
                .code("MAIN")
                .isPrimary(true)
                .isActive(true)
                .build();
        store.setTenantId(tenant.getId());
        store = storeRepository.save(store);

        // Create trial subscription
        Subscription subscription = Subscription.builder()
                .tenantId(tenant.getId())
                .plan(plan)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(plan.getTrialDays()))
                .status("TRIAL")
                .gracePeriodDays(7)
                .build();
        subscriptionRepository.save(subscription);

        // Create user
        User user = User.builder()
                .name(request.getName())
                .phone(request.getPhone())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .isActive(true)
                .build();
        user = userRepository.save(user);

        // Assign ADMIN role to user for this tenant
        Role adminRole = roleRepository.findByCode("ADMIN")
                .orElseThrow(() -> new BadRequestException("ADMIN role not found"));

        UserTenant userTenant = UserTenant.builder()
                .user(user)
                .tenantId(tenant.getId())
                .storeId(store.getId())
                .role(adminRole)
                .isActive(true)
                .build();
        userTenantRepository.save(userTenant);

        // Auto-login after signup
        UserPrincipal principal = userDetailsService.loadUserForTenant(user, tenant.getId());
        return buildLoginResponse(principal, user);
    }

    private LoginResponse buildLoginResponse(UserPrincipal principal, User user) {
        String accessToken = jwtUtil.generateAccessToken(principal);
        String refreshToken = jwtUtil.generateRefreshToken(principal);

        String tenantName = null;
        if (principal.getTenantId() != null) {
            tenantName = tenantRepository.findById(principal.getTenantId())
                    .map(Tenant::getName)
                    .orElse(null);
        }

        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(appProperties.getJwt().getExpiration())
                .requiresTenantSelection(false)
                .user(LoginResponse.UserInfo.builder()
                        .id(principal.getId())
                        .name(principal.getName())
                        .phone(principal.getPhone())
                        .email(principal.getEmail())
                        .role(principal.getRoleCode())
                        .tenantId(principal.getTenantId())
                        .storeId(principal.getStoreId())
                        .tenantName(tenantName)
                        .build())
                .build();
    }

    private void recordLoginAttempt(Long userId, Long tenantId, HttpServletRequest request,
                                    String status, String failureReason) {
        try {
            UserLoginHistory history = UserLoginHistory.builder()
                    .userId(userId != null ? userId : 0L)
                    .tenantId(tenantId)
                    .ipAddress(request.getRemoteAddr())
                    .userAgent(request.getHeader("User-Agent"))
                    .loginStatus(status)
                    .failureReason(failureReason)
                    .build();
            loginHistoryRepository.save(history);
        } catch (Exception e) {
            log.warn("Failed to record login attempt", e);
        }
    }
}
