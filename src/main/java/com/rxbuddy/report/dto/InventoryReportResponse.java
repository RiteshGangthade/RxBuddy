package com.rxbuddy.report.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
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
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InventoryReportResponse {

    private long totalProducts;
    private BigDecimal totalStockValue;
    private long lowStockCount;
    private long outOfStockCount;
    private long expiringWithin30Days;
    private long expiringWithin90Days;
    private List<StockItem> lowStockItems;
    private List<ExpiryItem> expiringItems;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StockItem {
        private Long productId;
        private String productName;
        private String barcode;
        private int currentStock;
        private int reorderLevel;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExpiryItem {
        private Long productId;
        private String productName;
        private String batchNumber;
        private LocalDate expiryDate;
        private int quantity;
    }
}
