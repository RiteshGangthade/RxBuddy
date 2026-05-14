package com.rxbuddy.platform.tenant;

import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.encryption.EncryptionService;
import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.DuplicateResourceException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.iam.role.Role;
import com.rxbuddy.iam.role.RoleRepository;
import com.rxbuddy.iam.user.User;
import com.rxbuddy.iam.user.UserRepository;
import com.rxbuddy.iam.user.UserTenant;
import com.rxbuddy.iam.user.UserTenantRepository;
import com.rxbuddy.platform.plan.Plan;
import com.rxbuddy.platform.plan.PlanRepository;
import com.rxbuddy.platform.subscription.Subscription;
import com.rxbuddy.platform.subscription.SubscriptionRepository;
import com.rxbuddy.platform.tenant.dto.TenantRequest;
import com.rxbuddy.platform.tenant.dto.TenantResponse;
import com.rxbuddy.store.Store;
import com.rxbuddy.store.StoreRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantRepository tenantRepository;
    private final StoreRepository storeRepository;
    private final PlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final UserRepository userRepository;
    private final UserTenantRepository userTenantRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public PageResponse<TenantResponse> getAll(Pageable pageable) {
        Page<Tenant> page = tenantRepository.findAllActive(pageable);
        return PageResponse.from(page, page.getContent().stream()
                .map(this::enrichTenantResponse)
                .toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<TenantResponse> search(String query, Pageable pageable) {
        Page<Tenant> page = tenantRepository.search(query, pageable);
        return PageResponse.from(page, page.getContent().stream()
                .map(this::enrichTenantResponse)
                .toList());
    }

    @Transactional(readOnly = true)
    public TenantResponse getById(Long id) {
        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", "id", id));
        return enrichTenantResponse(tenant);
    }

    @Transactional
    public TenantResponse create(TenantRequest request) {
        if (tenantRepository.existsByPhone(request.getPhone())) {
            throw new DuplicateResourceException("phone", request.getPhone());
        }

        if (request.getEmail() != null && tenantRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("email", request.getEmail());
        }

        // Resolve plan
        String planCode = request.getPlanCode() != null ? request.getPlanCode() : "FREE";
        Plan plan = planRepository.findByCode(planCode)
                .orElseThrow(() -> new BadRequestException("Invalid plan code: " + planCode));

        // Generate encryption key
        String encryptionKey = EncryptionService.generateEncryptionKey();

        // Create tenant
        Tenant tenant = Tenant.builder()
                .name(request.getName())
                .ownerName(request.getOwnerName())
                .phone(request.getPhone())
                .email(request.getEmail())
                .gstin(request.getGstin())
                .drugLicenseNo(request.getDrugLicenseNo())
                .addressLine(request.getAddressLine())
                .city(request.getCity())
                .state(request.getState())
                .pincode(request.getPincode())
                .encryptionKey(encryptionKey)
                .isActive(true)
                .build();
        tenant = tenantRepository.save(tenant);

        // Create default store
        Store store = Store.builder()
                .name(request.getName())
                .code("MAIN")
                .isPrimary(true)
                .isActive(true)
                .build();
        store.setTenantId(tenant.getId());
        storeRepository.save(store);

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

        // Create admin user for the tenant if password is provided
        if (request.getAdminPassword() != null && !request.getAdminPassword().isBlank()) {
            User existingUser = userRepository.findByPhone(request.getPhone()).orElse(null);
            User adminUser;
            if (existingUser != null) {
                adminUser = existingUser;
            } else {
                adminUser = User.builder()
                        .name(request.getOwnerName())
                        .phone(request.getPhone())
                        .email(request.getEmail())
                        .passwordHash(passwordEncoder.encode(request.getAdminPassword()))
                        .isActive(true)
                        .build();
                adminUser = userRepository.save(adminUser);
            }

            Role adminRole = roleRepository.findByCode("ADMIN")
                    .orElseThrow(() -> new BadRequestException("Admin role not found"));

            UserTenant userTenant = UserTenant.builder()
                    .user(adminUser)
                    .tenantId(tenant.getId())
                    .storeId(store.getId())
                    .role(adminRole)
                    .isActive(true)
                    .build();
            userTenantRepository.save(userTenant);

            log.info("Created admin user for tenant: {} (userId={})", tenant.getName(), adminUser.getId());
        }

        log.info("Created tenant: {} (id={})", tenant.getName(), tenant.getId());

        return enrichTenantResponse(tenant);
    }

    @Transactional
    public TenantResponse update(Long id, TenantRequest request) {
        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", "id", id));

        // Check phone uniqueness if changed
        if (request.getPhone() != null && !request.getPhone().equals(tenant.getPhone())
                && tenantRepository.existsByPhone(request.getPhone())) {
            throw new DuplicateResourceException("phone", request.getPhone());
        }

        // Check email uniqueness if changed
        if (request.getEmail() != null && !request.getEmail().equals(tenant.getEmail())
                && tenantRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("email", request.getEmail());
        }

        if (request.getName() != null) tenant.setName(request.getName());
        if (request.getOwnerName() != null) tenant.setOwnerName(request.getOwnerName());
        if (request.getPhone() != null) tenant.setPhone(request.getPhone());
        if (request.getEmail() != null) tenant.setEmail(request.getEmail());
        if (request.getGstin() != null) tenant.setGstin(request.getGstin());
        if (request.getDrugLicenseNo() != null) tenant.setDrugLicenseNo(request.getDrugLicenseNo());
        if (request.getAddressLine() != null) tenant.setAddressLine(request.getAddressLine());
        if (request.getCity() != null) tenant.setCity(request.getCity());
        if (request.getState() != null) tenant.setState(request.getState());
        if (request.getPincode() != null) tenant.setPincode(request.getPincode());

        tenant = tenantRepository.save(tenant);
        log.info("Updated tenant: {} (id={})", tenant.getName(), tenant.getId());

        return enrichTenantResponse(tenant);
    }

    @Transactional
    public TenantResponse toggleActive(Long id) {
        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", "id", id));
        tenant.setIsActive(!tenant.getIsActive());
        tenant = tenantRepository.save(tenant);
        log.info("Toggled tenant active status: {} -> {} (id={})", tenant.getName(), tenant.getIsActive(), tenant.getId());
        return enrichTenantResponse(tenant);
    }

    @Transactional(readOnly = true)
    public long countActive() {
        return tenantRepository.countActive();
    }

    private TenantResponse enrichTenantResponse(Tenant tenant) {
        TenantResponse response = TenantResponse.fromEntity(tenant);

        // Enrich with subscription info
        subscriptionRepository.findActiveByTenantId(tenant.getId()).ifPresent(sub -> {
            response.setSubscriptionStatus(sub.getStatus());
            response.setPlanName(sub.getPlan().getName());
        });

        // Enrich with store count
        response.setStoreCount(storeRepository.countByTenantIdAndIsActiveTrue(tenant.getId()));

        return response;
    }
}
