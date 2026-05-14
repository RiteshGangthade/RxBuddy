package com.rxbuddy.catalog.product.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductRequest {

    @NotBlank(message = "Product name is required")
    private String name;

    private String genericName;
    private String manufacturer;
    private String sku;
    private String barcode;
    private String hsnCode;

    @Builder.Default
    private String drugSchedule = "OTC";

    private Long categoryId;
    private String description;

    @Builder.Default
    private String unit = "PCS";

    private Integer reorderLevel;
    private String storageCondition;
    private Long storeId;

    private List<@Valid PriceEntry> prices;
    private List<@Valid BatchEntry> batches;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PriceEntry {
        @NotBlank(message = "Price type is required")
        private String priceType;

        @NotNull(message = "Price is required")
        private BigDecimal price;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BatchEntry {
        private String batchNumber;
        private LocalDate manufacturingDate;
        private LocalDate expiryDate;
        private Integer quantity;
        private BigDecimal purchasePrice;
    }
}
