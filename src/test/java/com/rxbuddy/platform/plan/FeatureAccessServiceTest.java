package com.rxbuddy.platform.plan;

import com.rxbuddy.platform.subscription.Subscription;
import com.rxbuddy.platform.subscription.SubscriptionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Feature Access Service Tests")
class FeatureAccessServiceTest {

    @Mock private SubscriptionRepository subscriptionRepository;
    @Mock private PlanFeatureRepository planFeatureRepository;

    @InjectMocks
    private FeatureAccessService featureAccessService;

    @Test
    @DisplayName("Super admin (null tenantId) should have access to all features")
    void superAdminShouldHaveAllFeatures() {
        assertTrue(featureAccessService.hasFeature(null, "BILLING"));
        assertTrue(featureAccessService.hasFeature(null, "LOYALTY"));
        assertTrue(featureAccessService.hasFeature(null, "ANY_FEATURE"));
    }

    @Test
    @DisplayName("Should return true when tenant has the required feature")
    void shouldReturnTrueWhenTenantHasFeature() {
        Long tenantId = 1L;
        Plan plan = Plan.builder().build();
        plan.setId(10L);

        Subscription subscription = Subscription.builder().plan(plan).build();

        when(subscriptionRepository.findActiveByTenantId(tenantId)).thenReturn(Optional.of(subscription));
        when(planFeatureRepository.findFeatureCodesByPlanId(10L))
                .thenReturn(Set.of("BILLING", "INVENTORY", "LOYALTY"));

        assertTrue(featureAccessService.hasFeature(tenantId, "BILLING"));
        assertTrue(featureAccessService.hasFeature(tenantId, "LOYALTY"));
    }

    @Test
    @DisplayName("Should return false when tenant does not have the required feature")
    void shouldReturnFalseWhenTenantLacksFeature() {
        Long tenantId = 1L;
        Plan plan = Plan.builder().build();
        plan.setId(10L);

        Subscription subscription = Subscription.builder().plan(plan).build();

        when(subscriptionRepository.findActiveByTenantId(tenantId)).thenReturn(Optional.of(subscription));
        when(planFeatureRepository.findFeatureCodesByPlanId(10L))
                .thenReturn(Set.of("BILLING", "INVENTORY"));

        assertFalse(featureAccessService.hasFeature(tenantId, "LOYALTY"));
    }

    @Test
    @DisplayName("Should return false when tenant has no active subscription")
    void shouldReturnFalseWhenNoSubscription() {
        Long tenantId = 1L;

        when(subscriptionRepository.findActiveByTenantId(tenantId)).thenReturn(Optional.empty());

        assertFalse(featureAccessService.hasFeature(tenantId, "BILLING"));
    }

    @Test
    @DisplayName("Should return empty set for null tenantId in getEnabledFeatures")
    void shouldReturnEmptySetForNullTenant() {
        Set<String> features = featureAccessService.getEnabledFeatures(null);

        assertTrue(features.isEmpty());
    }
}
