package com.rxbuddy.platform.subscription;

import com.rxbuddy.common.entity.BaseEntity;
import com.rxbuddy.platform.plan.Plan;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "subscriptions", indexes = {
    @Index(name = "idx_subscriptions_tenant", columnList = "tenant_id"),
    @Index(name = "idx_subscriptions_status", columnList = "status"),
    @Index(name = "idx_subscriptions_end_date", columnList = "end_date")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Subscription extends BaseEntity {

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private Plan plan;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private String status = "TRIAL";

    @Column(name = "grace_period_days")
    @Builder.Default
    private Integer gracePeriodDays = 7;

    public boolean isValid() {
        if ("CANCELLED".equals(status) || "EXPIRED".equals(status)) return false;
        LocalDate effectiveEnd = endDate.plusDays(gracePeriodDays != null ? gracePeriodDays : 0);
        return !LocalDate.now().isAfter(effectiveEnd);
    }
}
