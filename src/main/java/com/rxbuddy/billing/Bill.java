package com.rxbuddy.billing;

import com.rxbuddy.common.entity.TenantBaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Filter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Filter(name = "storeFilter", condition = "store_id = :storeId")
@Table(name = "bills", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"tenant_id", "bill_number"})
}, indexes = {
    @Index(name = "idx_bills_tenant", columnList = "tenant_id"),
    @Index(name = "idx_bills_customer", columnList = "customer_id"),
    @Index(name = "idx_bills_doctor", columnList = "doctor_id"),
    @Index(name = "idx_bills_date", columnList = "bill_date"),
    @Index(name = "idx_bills_status", columnList = "status"),
    @Index(name = "idx_bills_store", columnList = "store_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Bill extends TenantBaseEntity {

    @Column(name = "store_id")
    private Long storeId;

    @Column(name = "bill_number", nullable = false, length = 50)
    private String billNumber;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "doctor_id")
    private Long doctorId;

    @Column(name = "bill_date", nullable = false)
    private LocalDate billDate;

    @Column(name = "subtotal", nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "tax_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "cgst_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal cgstAmount = BigDecimal.ZERO;

    @Column(name = "sgst_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal sgstAmount = BigDecimal.ZERO;

    @Column(name = "discount_percentage", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal discountPercentage = BigDecimal.ZERO;

    @Column(name = "discount_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "paid_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "wallet_amount_used", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal walletAmountUsed = BigDecimal.ZERO;

    @Column(name = "balance_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal balanceAmount = BigDecimal.ZERO;

    @Column(name = "round_off", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal roundOff = BigDecimal.ZERO;

    @Column(name = "status", length = 20)
    @Builder.Default
    private String status = "UNPAID";

    @Column(name = "is_draft")
    @Builder.Default
    private Boolean isDraft = false;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @OneToMany(mappedBy = "bill", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<BillItem> items = new HashSet<>();

    @OneToMany(mappedBy = "bill", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<BillPayment> payments = new HashSet<>();

    public void addItem(BillItem item) {
        items.add(item);
        item.setBill(this);
    }

    public void addPayment(BillPayment payment) {
        payments.add(payment);
        payment.setBill(this);
    }
}
