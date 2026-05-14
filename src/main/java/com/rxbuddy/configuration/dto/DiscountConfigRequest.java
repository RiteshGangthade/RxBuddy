package com.rxbuddy.configuration.dto;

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
public class DiscountConfigRequest {

    private Long categoryId;
    private Long productId;

    @NotNull(message = "Discount percentage is required")
    private BigDecimal discountPercentage;

    private String customerType; // REGULAR, WHOLESALE, VIP — null means all
}
