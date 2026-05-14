package com.rxbuddy.returns;

import com.rxbuddy.common.entity.TenantBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "credit_debit_notes", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"tenant_id", "note_number"})
}, indexes = {
    @Index(name = "idx_cdn_tenant", columnList = "tenant_id"),
    @Index(name = "idx_cdn_customer", columnList = "customer_id"),
    @Index(name = "idx_cdn_return", columnList = "return_id"),
    @Index(name = "idx_cdn_type", columnList = "note_type")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreditDebitNote extends TenantBaseEntity {

    @Column(name = "note_number", nullable = false, length = 50)
    private String noteNumber;

    @Column(name = "note_type", nullable = false, length = 10)
    private String noteType; // CREDIT or DEBIT

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "original_bill_id")
    private Long originalBillId;

    @Column(name = "return_id")
    private Long returnId;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Column(name = "status", length = 20, nullable = false)
    @Builder.Default
    private String status = "ISSUED";
}
