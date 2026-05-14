package com.rxbuddy.platform.plan;

import com.rxbuddy.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "plans")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Plan extends BaseEntity {

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "price_monthly", precision = 10, scale = 2)
    private BigDecimal priceMonthly;

    @Column(name = "price_yearly", nullable = false, precision = 10, scale = 2)
    private BigDecimal priceYearly;

    @Column(name = "max_users", nullable = false)
    @Builder.Default
    private Integer maxUsers = 5;

    @Column(name = "max_products", nullable = false)
    @Builder.Default
    private Integer maxProducts = 500;

    @Column(name = "max_customers", nullable = false)
    @Builder.Default
    private Integer maxCustomers = 1000;

    @Column(name = "max_stores", nullable = false)
    @Builder.Default
    private Integer maxStores = 1;

    @Column(name = "trial_days", nullable = false)
    @Builder.Default
    private Integer trialDays = 30;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<PlanFeature> planFeatures = new HashSet<>();
}
