package com.rxbuddy.platform.subscription.dto;

import com.rxbuddy.platform.subscription.Subscription;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionResponse {

    private Long id;
    private Long tenantId;
    private Long planId;
    private String planName;
    private String planCode;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
    private Integer gracePeriodDays;
    private Long daysRemaining;
    private Boolean isValid;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static SubscriptionResponse fromEntity(Subscription subscription) {
        long daysRemaining = ChronoUnit.DAYS.between(LocalDate.now(), subscription.getEndDate());

        return SubscriptionResponse.builder()
                .id(subscription.getId())
                .tenantId(subscription.getTenantId())
                .planId(subscription.getPlan().getId())
                .planName(subscription.getPlan().getName())
                .planCode(subscription.getPlan().getCode())
                .startDate(subscription.getStartDate())
                .endDate(subscription.getEndDate())
                .status(subscription.getStatus())
                .gracePeriodDays(subscription.getGracePeriodDays())
                .daysRemaining(Math.max(daysRemaining, 0))
                .isValid(subscription.isValid())
                .createdAt(subscription.getCreatedAt())
                .updatedAt(subscription.getUpdatedAt())
                .build();
    }
}
