package com.rxbuddy.configuration.dto;

import com.rxbuddy.configuration.DiscountConfiguration;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiscountConfigResponse {

    private Long id;
    private String configType;
    private Long categoryId;
    private Long productId;
    private BigDecimal discountPercentage;
    private String customerType;
    private Boolean isActive;
    private LocalDateTime createdAt;

    public static DiscountConfigResponse fromEntity(DiscountConfiguration config) {
        return DiscountConfigResponse.builder()
                .id(config.getId())
                .configType(config.getConfigType())
                .categoryId(config.getCategoryId())
                .productId(config.getProductId())
                .discountPercentage(config.getDiscountPercentage())
                .customerType(config.getCustomerType())
                .isActive(config.getIsActive())
                .createdAt(config.getCreatedAt())
                .build();
    }
}
