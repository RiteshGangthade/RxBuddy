package com.rxbuddy.configuration;

import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.configuration.dto.DiscountConfigRequest;
import com.rxbuddy.configuration.dto.DiscountConfigResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DiscountConfigurationService {

    private final DiscountConfigurationRepository repository;

    @Transactional(readOnly = true)
    public List<DiscountConfigResponse> getAll(Long tenantId) {
        return repository.findByTenantIdAndIsActiveTrueOrderByConfigTypeAsc(tenantId).stream()
                .map(DiscountConfigResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public DiscountConfigResponse save(DiscountConfigRequest request, Long tenantId) {
        BigDecimal pct = request.getDiscountPercentage().setScale(2, RoundingMode.HALF_UP);
        if (pct.compareTo(BigDecimal.ZERO) < 0 || pct.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("Discount must be between 0 and 100");
        }

        String configType;
        if (request.getProductId() != null) configType = "PRODUCT_WISE";
        else if (request.getCategoryId() != null) configType = "CATEGORY_WISE";
        else configType = "FLAT";

        DiscountConfiguration config = DiscountConfiguration.builder()
                .tenantId(tenantId)
                .configType(configType)
                .categoryId(request.getCategoryId())
                .productId(request.getProductId())
                .discountPercentage(pct)
                .customerType(request.getCustomerType())
                .isActive(true)
                .build();
        repository.save(config);

        log.info("Discount config saved: type={} pct={}% tenant={}", configType, pct, tenantId);
        return DiscountConfigResponse.fromEntity(config);
    }

    @Transactional
    public void delete(Long id, Long tenantId) {
        DiscountConfiguration config = repository.findById(id)
                .filter(c -> c.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResourceNotFoundException("DiscountConfig", "id", id));
        repository.delete(config);
    }

    /**
     * Get applicable discount for a product/category/customer type.
     * Priority: Product > Category > Default
     */
    /**
     * Get applicable discount. Priority: Product > Category > Default.
     * Within each level, customer-type-specific match beats the generic (null) one.
     */
    @Transactional(readOnly = true)
    public BigDecimal getApplicableDiscount(Long tenantId, Long productId, Long categoryId, String customerType) {
        // 1. Product-specific
        if (productId != null) {
            var configs = repository.findByProductId(tenantId, productId, customerType);
            if (!configs.isEmpty()) return configs.get(0).getDiscountPercentage();
        }

        // 2. Category-specific
        if (categoryId != null) {
            var configs = repository.findByCategoryId(tenantId, categoryId, customerType);
            if (!configs.isEmpty()) return configs.get(0).getDiscountPercentage();
        }

        // 3. Default (FLAT)
        var configs = repository.findDefault(tenantId, customerType);
        return configs.isEmpty() ? BigDecimal.ZERO : configs.get(0).getDiscountPercentage();
    }
}
