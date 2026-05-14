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
public class AuditEvent {

    private Long tenantId;
    private Long userId;
    private String action; // CREATE, UPDATE, DELETE, CANCEL
    private String entityType; // BILL, PRODUCT, STOCK, CUSTOMER, etc.
    private Long entityId;
    private String description;
    private String ipAddress;
    private LocalDateTime timestamp;
}
