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
public class NotificationEvent {

    private Long tenantId;
    private Long userId;
    private String title;
    private String message;
    private String notificationType; // LOW_STOCK, EXPIRY_ALERT, BILL_CREATED, etc.
    private String referenceType;
    private Long referenceId;
    private LocalDateTime timestamp;
}
