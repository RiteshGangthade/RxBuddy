package com.rxbuddy.loyalty.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoyaltyConfigRequest {

    private Long categoryId; // nullable - null means default config

    private Long productId; // nullable - if set, product-specific (highest priority)

    @NotNull(message = "Points percentage is required")
    private BigDecimal pointsPercentage;
}
