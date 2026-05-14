package com.rxbuddy.returns;

import com.rxbuddy.common.entity.TenantBaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Filter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Filter(name = "storeFilter", condition = "store_id = :storeId")
@Table(name = "sale_returns", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"tenant_id", "return_number"})
}, indexes = {
    @Index(name = "idx_sale_returns_tenant", columnList = "tenant_id"),
    @Index(name = "idx_sale_returns_bill", columnList = "original_bill_id"),
    @Index(name = "idx_sale_returns_customer", columnList = "customer_id"),
    @Index(name = "idx_sale_returns_status", columnList = "status")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaleReturn extends TenantBaseEntity {

    @Column(name = "store_id")
    private Long storeId;

    @Column(name = "return_number", nullable = false, length = 50)
    private String returnNumber;

    @Column(name = "original_bill_id", nullable = false)
    private Long originalBillId;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "return_date", nullable = false)
    private LocalDate returnDate;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "refund_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal refundAmount = BigDecimal.ZERO;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Column(name = "status", length = 20, nullable = false)
    @Builder.Default
    private String status = "PENDING";

    @Column(name = "processed_by")
    private Long processedBy;

    @OneToMany(mappedBy = "saleReturn", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<SaleReturnItem> items = new HashSet<>();

    public void addItem(SaleReturnItem item) {
        items.add(item);
        item.setSaleReturn(this);
    }
}
