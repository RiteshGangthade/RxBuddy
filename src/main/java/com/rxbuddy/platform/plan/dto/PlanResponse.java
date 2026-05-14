package com.rxbuddy.platform.plan.dto;

import com.rxbuddy.platform.plan.Plan;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlanResponse {

    private Long id;
    private String name;
    private String code;
    private BigDecimal priceMonthly;
    private BigDecimal priceYearly;
    private Integer maxUsers;
    private Integer maxProducts;
    private Integer maxCustomers;
    private Integer maxStores;
    private Integer trialDays;
    private String description;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private List<FeatureResponse> features;

    public static PlanResponse fromEntity(Plan plan) {
        PlanResponse response = PlanResponse.builder()
                .id(plan.getId())
                .name(plan.getName())
                .code(plan.getCode())
                .priceMonthly(plan.getPriceMonthly())
                .priceYearly(plan.getPriceYearly())
                .maxUsers(plan.getMaxUsers())
                .maxProducts(plan.getMaxProducts())
                .maxCustomers(plan.getMaxCustomers())
                .maxStores(plan.getMaxStores())
                .trialDays(plan.getTrialDays())
                .description(plan.getDescription())
                .isActive(plan.getIsActive())
                .createdAt(plan.getCreatedAt())
                .updatedAt(plan.getUpdatedAt())
                .build();

        if (plan.getPlanFeatures() != null && !plan.getPlanFeatures().isEmpty()) {
            response.setFeatures(plan.getPlanFeatures().stream()
                    .map(pf -> FeatureResponse.fromEntity(pf.getFeature()))
                    .toList());
        }

        return response;
    }
}
