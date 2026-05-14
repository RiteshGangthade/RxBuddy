package com.rxbuddy.common.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockMovementEvent {

    private Long tenantId;
    private Long storeId;
    private Long productId;
    private Long batchId;
    private String movementType; // IN, OUT, ADJUSTMENT
    private int quantity;
    private String referenceType; // SALE, RETURN, ADJUSTMENT, IMPORT
    private Long referenceId;
    private Long performedBy;
    private String reason;
    private LocalDateTime timestamp;
}
