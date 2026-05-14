package com.rxbuddy.returns.dto;

import com.rxbuddy.returns.SaleReturn;
import com.rxbuddy.returns.SaleReturnItem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReturnResponse {

    private Long id;
    private Long tenantId;
    private Long storeId;
    private String returnNumber;
    private Long originalBillId;
    private String billNumber;
    private Long customerId;
    private LocalDate returnDate;
    private BigDecimal totalAmount;
    private BigDecimal refundAmount;
    private String reason;
    private String status;
    private Long processedBy;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ItemResponse> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemResponse {
        private Long id;
        private Long productId;
        private Long batchId;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal totalAmount;
        private String reason;
        private Boolean restock;
    }

    public static ReturnResponse fromEntity(SaleReturn entity) {
        return fromEntity(entity, null);
    }

    public static ReturnResponse fromEntity(SaleReturn entity, String billNumber) {
        List<ItemResponse> itemResponses = null;
        if (entity.getItems() != null && !entity.getItems().isEmpty()) {
            itemResponses = entity.getItems().stream()
                    .map(ReturnResponse::mapItem)
                    .collect(Collectors.toList());
        }

        return ReturnResponse.builder()
                .id(entity.getId())
                .tenantId(entity.getTenantId())
                .storeId(entity.getStoreId())
                .returnNumber(entity.getReturnNumber())
                .originalBillId(entity.getOriginalBillId())
                .billNumber(billNumber)
                .customerId(entity.getCustomerId())
                .returnDate(entity.getReturnDate())
                .totalAmount(entity.getTotalAmount())
                .refundAmount(entity.getRefundAmount())
                .reason(entity.getReason())
                .status(entity.getStatus())
                .processedBy(entity.getProcessedBy())
                .createdBy(entity.getCreatedBy())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .items(itemResponses)
                .build();
    }

    private static ItemResponse mapItem(SaleReturnItem item) {
        return ItemResponse.builder()
                .id(item.getId())
                .productId(item.getProductId())
                .batchId(item.getBatchId())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .totalAmount(item.getTotalAmount())
                .reason(item.getReason())
                .restock(item.getRestock())
                .build();
    }
}
