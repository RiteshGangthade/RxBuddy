package com.rxbuddy.platform.subscription;

import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.platform.plan.Plan;
import com.rxbuddy.platform.plan.PlanRepository;
import com.rxbuddy.platform.subscription.dto.SubscriptionResponse;
import com.rxbuddy.platform.tenant.Tenant;
import com.rxbuddy.platform.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final TenantRepository tenantRepository;
    private final PlanRepository planRepository;

    @Transactional(readOnly = true)
    public Page<SubscriptionResponse> getAll(Pageable pageable) {
        return subscriptionRepository.findAllWithPlan(pageable)
                .map(SubscriptionResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public SubscriptionResponse getByTenantId(Long tenantId) {
        tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", "id", tenantId));

        Subscription subscription = subscriptionRepository.findLatestByTenantId(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription", "tenantId", tenantId));

        return SubscriptionResponse.fromEntity(subscription);
    }

    @Transactional
    public SubscriptionResponse renewSubscription(Long tenantId, Long planId, int months) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", "id", tenantId));

        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan", "id", planId));

        if (!plan.getIsActive()) {
            throw new BadRequestException("Cannot subscribe to inactive plan: " + plan.getName());
        }

        if (months <= 0) {
            throw new BadRequestException("Subscription duration must be at least 1 month");
        }

        // Determine start date: if active subscription exists and is still valid, start from its end date
        LocalDate startDate = LocalDate.now();
        subscriptionRepository.findActiveByTenantId(tenantId).ifPresent(activeSub -> {
            // Expire the current subscription
            activeSub.setStatus("EXPIRED");
            subscriptionRepository.save(activeSub);
        });

        // Create new subscription
        Subscription subscription = Subscription.builder()
                .tenantId(tenantId)
                .plan(plan)
                .startDate(startDate)
                .endDate(startDate.plusMonths(months))
                .status("ACTIVE")
                .gracePeriodDays(7)
                .build();
        subscription = subscriptionRepository.save(subscription);

        // Ensure tenant is active
        if (!tenant.getIsActive()) {
            tenant.setIsActive(true);
            tenantRepository.save(tenant);
        }

        log.info("Renewed subscription for tenant {} (id={}) with plan {} for {} months",
                tenant.getName(), tenantId, plan.getName(), months);

        return SubscriptionResponse.fromEntity(subscription);
    }
}
