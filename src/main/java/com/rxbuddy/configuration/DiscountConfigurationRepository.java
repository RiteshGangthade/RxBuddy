package com.rxbuddy.configuration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DiscountConfigurationRepository extends JpaRepository<DiscountConfiguration, Long> {

    List<DiscountConfiguration> findByTenantIdAndIsActiveTrueOrderByConfigTypeAsc(Long tenantId);

    // Product-specific: match product + optional customerType
    @Query("SELECT d FROM DiscountConfiguration d WHERE d.tenantId = :tenantId AND d.productId = :productId AND d.isActive = true AND (d.customerType = :customerType OR d.customerType IS NULL) ORDER BY d.customerType DESC NULLS LAST")
    List<DiscountConfiguration> findByProductId(Long tenantId, Long productId, String customerType);

    // Category-specific: match category + optional customerType
    @Query("SELECT d FROM DiscountConfiguration d WHERE d.tenantId = :tenantId AND d.categoryId = :categoryId AND d.productId IS NULL AND d.isActive = true AND (d.customerType = :customerType OR d.customerType IS NULL) ORDER BY d.customerType DESC NULLS LAST")
    List<DiscountConfiguration> findByCategoryId(Long tenantId, Long categoryId, String customerType);

    // Default (FLAT): no product, no category, optional customerType
    @Query("SELECT d FROM DiscountConfiguration d WHERE d.tenantId = :tenantId AND d.productId IS NULL AND d.categoryId IS NULL AND d.isActive = true AND (d.customerType = :customerType OR d.customerType IS NULL) ORDER BY d.customerType DESC NULLS LAST")
    List<DiscountConfiguration> findDefault(Long tenantId, String customerType);
}
