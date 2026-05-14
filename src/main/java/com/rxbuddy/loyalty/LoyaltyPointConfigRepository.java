package com.rxbuddy.loyalty;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LoyaltyPointConfigRepository extends JpaRepository<LoyaltyPointConfig, Long> {

    List<LoyaltyPointConfig> findByTenantIdAndIsActiveTrueOrderByCategoryIdAsc(Long tenantId);

    // Default config (no category, no product)
    Optional<LoyaltyPointConfig> findByTenantIdAndCategoryIdIsNullAndProductIdIsNullAndIsActiveTrue(Long tenantId);

    // Category-specific config
    Optional<LoyaltyPointConfig> findByTenantIdAndCategoryIdAndProductIdIsNullAndIsActiveTrue(Long tenantId, Long categoryId);

    // Product-specific config (highest priority)
    Optional<LoyaltyPointConfig> findByTenantIdAndProductIdAndIsActiveTrue(Long tenantId, Long productId);

    Optional<LoyaltyPointConfig> findByTenantIdAndCategoryId(Long tenantId, Long categoryId);

    Optional<LoyaltyPointConfig> findByTenantIdAndProductId(Long tenantId, Long productId);
}
