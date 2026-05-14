package com.rxbuddy.loyalty.dto;

import com.rxbuddy.loyalty.LoyaltyPointConfig;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoyaltyConfigResponse {

    private Long id;
    private Long categoryId;
    private String categoryName;
    private Long productId;
    private String productName;
    private BigDecimal pointsPercentage;
    private Boolean isActive;
    private String configType; // DEFAULT, CATEGORY, PRODUCT

    public static LoyaltyConfigResponse fromEntity(LoyaltyPointConfig config) {
        String type = "DEFAULT";
        if (config.getProductId() != null) type = "PRODUCT";
        else if (config.getCategoryId() != null) type = "CATEGORY";

        return LoyaltyConfigResponse.builder()
                .id(config.getId())
                .categoryId(config.getCategoryId())
                .productId(config.getProductId())
                .pointsPercentage(config.getPointsPercentage())
                .isActive(config.getIsActive())
                .configType(type)
                .build();
    }
}
