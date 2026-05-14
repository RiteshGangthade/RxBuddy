package com.rxbuddy.platform.plan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlanRequest {

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Code is required")
    private String code;

    private BigDecimal priceMonthly;

    @NotNull(message = "Yearly price is required")
    private BigDecimal priceYearly;

    private Integer maxUsers;

    private Integer maxProducts;

    private Integer maxCustomers;

    private Integer maxStores;

    private Integer trialDays;

    private String description;

    private List<Long> featureIds;
}
