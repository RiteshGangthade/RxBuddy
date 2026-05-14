package com.rxbuddy.tax.dto;

import jakarta.validation.constraints.NotBlank;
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
public class TaxConfigRequest {

    @NotBlank(message = "Tax name is required")
    private String name;

    @NotNull(message = "Tax percentage is required")
    private BigDecimal percentage;

    private String hsnCodes;

    private Boolean isDefault;
}
