package com.rxbuddy.inventory.dto;

import com.rxbuddy.inventory.Stock;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockResponse {

    private Long productId;
    private String productName;
    private String barcode;
    private Integer quantity;
    private Integer reorderLevel;
    private Boolean isLowStock;
    private LocalDateTime updatedAt;

    public static StockResponse fromStock(Stock stock, String productName, String barcode, Integer reorderLevel) {
        return StockResponse.builder()
                .productId(stock.getProductId())
                .productName(productName)
                .barcode(barcode)
                .quantity(stock.getQuantity())
                .reorderLevel(reorderLevel)
                .isLowStock(reorderLevel != null && stock.getQuantity() <= reorderLevel)
                .updatedAt(stock.getUpdatedAt())
                .build();
    }
}
