package com.rxbuddy.tax.dto;

import com.rxbuddy.tax.TaxConfiguration;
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
public class TaxConfigResponse {

    private Long id;
    private String name;
    private BigDecimal percentage;
    private String hsnCodes;
    private Boolean isDefault;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static TaxConfigResponse fromEntity(TaxConfiguration config) {
        return TaxConfigResponse.builder()
                .id(config.getId())
                .name(config.getName())
                .percentage(config.getPercentage())
                .hsnCodes(config.getHsnCodes())
                .isDefault(config.getIsDefault())
                .isActive(config.getIsActive())
                .createdAt(config.getCreatedAt())
                .updatedAt(config.getUpdatedAt())
                .build();
    }
}
