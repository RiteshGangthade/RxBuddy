package com.rxbuddy.platform.plan.dto;

import com.rxbuddy.platform.plan.Feature;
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
public class FeatureResponse {

    private Long id;
    private String code;
    private String name;
    private String module;
    private String description;
    private Boolean isAddon;
    private BigDecimal addonPriceMonthly;
    private BigDecimal addonPriceYearly;
    private LocalDateTime createdAt;

    public static FeatureResponse fromEntity(Feature feature) {
        return FeatureResponse.builder()
                .id(feature.getId())
                .code(feature.getCode())
                .name(feature.getName())
                .module(feature.getModule())
                .description(feature.getDescription())
                .isAddon(feature.getIsAddon())
                .addonPriceMonthly(feature.getAddonPriceMonthly())
                .addonPriceYearly(feature.getAddonPriceYearly())
                .createdAt(feature.getCreatedAt())
                .build();
    }
}
