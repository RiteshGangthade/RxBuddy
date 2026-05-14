package com.rxbuddy.inventory;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Filter;

import java.time.LocalDateTime;

@Entity
@Filter(name = "storeFilter", condition = "store_id = :storeId")
@Table(name = "stock_movements", indexes = {
    @Index(name = "idx_movements_product", columnList = "product_id"),
    @Index(name = "idx_movements_tenant", columnList = "tenant_id"),
    @Index(name = "idx_movements_created", columnList = "created_at"),
    @Index(name = "idx_movements_reference", columnList = "reference_type, reference_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "store_id")
    private Long storeId;

    @Column(name = "batch_id")
    private Long batchId;

    @Column(name = "movement_type", nullable = false, length = 15)
    private String movementType; // IN, OUT, ADJUSTMENT

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "reason")
    private String reason;

    @Column(name = "reference_type", length = 50)
    private String referenceType; // SALE, PURCHASE, RETURN, DAMAGED, EXPIRED, MANUAL, TRANSFER

    @Column(name = "reference_id")
    private Long referenceId;

    @Column(name = "performed_by", nullable = false)
    private Long performedBy;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
