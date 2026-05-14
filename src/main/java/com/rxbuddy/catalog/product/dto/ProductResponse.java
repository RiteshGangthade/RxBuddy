package com.rxbuddy.catalog.product.dto;

import com.rxbuddy.catalog.product.Product;
import com.rxbuddy.catalog.product.ProductBatch;
import com.rxbuddy.catalog.product.ProductPrice;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {

    private Long id;
    private Long storeId;
    private Long categoryId;
    private String categoryName;
    private String name;
    private String genericName;
    private String manufacturer;
    private String sku;
    private String barcode;
    private String hsnCode;
    private String drugSchedule;
    private String description;
    private String unit;
    private Integer reorderLevel;
    private String storageCondition;
    private Boolean isActive;
    private Integer currentStock;
    private List<PriceResponse> prices;
    private List<BatchResponse> batches;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PriceResponse {
        private Long id;
        private String priceType;
        private BigDecimal price;
        private Boolean isActive;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BatchResponse {
        private Long id;
        private String batchNumber;
        private LocalDate manufacturingDate;
        private LocalDate expiryDate;
        private Integer quantity;
        private BigDecimal purchasePrice;
        private Boolean isActive;
    }

    public static ProductResponse fromEntity(Product product, Integer currentStock) {
        List<PriceResponse> priceResponses = product.getPrices() != null
                ? product.getPrices().stream()
                    .map(ProductResponse::toPriceResponse)
                    .toList()
                : List.of();

        List<BatchResponse> batchResponses = product.getBatches() != null
                ? product.getBatches().stream()
                    .map(ProductResponse::toBatchResponse)
                    .toList()
                : List.of();

        return ProductResponse.builder()
                .id(product.getId())
                .storeId(product.getStoreId())
                .categoryId(product.getCategory() != null ? product.getCategory().getId() : null)
                .categoryName(product.getCategory() != null ? product.getCategory().getName() : null)
                .name(product.getName())
                .genericName(product.getGenericName())
                .manufacturer(product.getManufacturer())
                .sku(product.getSku())
                .barcode(product.getBarcode())
                .hsnCode(product.getHsnCode())
                .drugSchedule(product.getDrugSchedule())
                .description(product.getDescription())
                .unit(product.getUnit())
                .reorderLevel(product.getReorderLevel())
                .storageCondition(product.getStorageCondition())
                .isActive(product.getIsActive())
                .currentStock(currentStock)
                .prices(priceResponses)
                .batches(batchResponses)
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }

    private static PriceResponse toPriceResponse(ProductPrice price) {
        return PriceResponse.builder()
                .id(price.getId())
                .priceType(price.getPriceType())
                .price(price.getPrice())
                .isActive(price.getIsActive())
                .build();
    }

    private static BatchResponse toBatchResponse(ProductBatch batch) {
        return BatchResponse.builder()
                .id(batch.getId())
                .batchNumber(batch.getBatchNumber())
                .manufacturingDate(batch.getManufacturingDate())
                .expiryDate(batch.getExpiryDate())
                .quantity(batch.getQuantity())
                .purchasePrice(batch.getPurchasePrice())
                .isActive(batch.getIsActive())
                .build();
    }
}
