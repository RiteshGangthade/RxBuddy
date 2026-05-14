package com.rxbuddy.inventory.dto;

import com.rxbuddy.inventory.StockMovement;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockMovementResponse {

    private Long id;
    private Long productId;
    private String productName;
    private Long storeId;
    private Long batchId;
    private String movementType;
    private Integer quantity;
    private String reason;
    private String referenceType;
    private Long referenceId;
    private Long performedBy;
    private String notes;
    private LocalDateTime createdAt;

    public static StockMovementResponse fromEntity(StockMovement movement, String productName) {
        return StockMovementResponse.builder()
                .id(movement.getId())
                .productId(movement.getProductId())
                .productName(productName)
                .storeId(movement.getStoreId())
                .batchId(movement.getBatchId())
                .movementType(movement.getMovementType())
                .quantity(movement.getQuantity())
                .reason(movement.getReason())
                .referenceType(movement.getReferenceType())
                .referenceId(movement.getReferenceId())
                .performedBy(movement.getPerformedBy())
                .notes(movement.getNotes())
                .createdAt(movement.getCreatedAt())
                .build();
    }
}
