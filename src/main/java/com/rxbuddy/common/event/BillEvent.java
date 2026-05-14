package com.rxbuddy.common.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillEvent {

    private String eventType; // CREATED, CANCELLED
    private Long billId;
    private String billNumber;
    private Long tenantId;
    private Long storeId;
    private Long customerId;
    private Long doctorId;
    private Long userId;
    private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private String status;
    private LocalDate billDate;
    private LocalDateTime timestamp;
    private int itemCount;
}
