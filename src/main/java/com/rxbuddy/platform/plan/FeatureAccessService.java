package com.rxbuddy.platform.plan;

import com.rxbuddy.platform.subscription.Subscription;
import com.rxbuddy.platform.subscription.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeatureAccessService {

    private final SubscriptionRepository subscriptionRepository;
    private final PlanFeatureRepository planFeatureRepository;

    public boolean hasFeature(Long tenantId, String featureCode) {
        if (tenantId == null) return true; // Super admin has all features
        return getEnabledFeatures(tenantId).contains(featureCode);
    }

    @Cacheable(value = "planFeatures", key = "#tenantId")
    public Set<String> getEnabledFeatures(Long tenantId) {
        if (tenantId == null) return Collections.emptySet();

        return subscriptionRepository.findActiveByTenantId(tenantId)
                .map(Subscription::getPlan)
                .map(plan -> planFeatureRepository.findFeatureCodesByPlanId(plan.getId()))
                .orElse(Collections.emptySet());
    }

    @CacheEvict(value = "planFeatures", key = "#tenantId")
    public void evictFeaturesCache(Long tenantId) {
        log.debug("Evicted planFeatures cache for tenant {}", tenantId);
    }
}
