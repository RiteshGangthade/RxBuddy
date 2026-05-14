package com.rxbuddy.catalog.product;

import com.rxbuddy.catalog.category.Category;
import com.rxbuddy.common.entity.TenantSoftDeleteEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"tenant_id", "barcode"})
}, indexes = {
    @Index(name = "idx_products_tenant", columnList = "tenant_id"),
    @Index(name = "idx_products_name", columnList = "tenant_id, name"),
    @Index(name = "idx_products_barcode", columnList = "tenant_id, barcode"),
    @Index(name = "idx_products_drug_schedule", columnList = "tenant_id, drug_schedule")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product extends TenantSoftDeleteEntity {

    @Column(name = "store_id")
    private Long storeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "generic_name")
    private String genericName;

    @Column(name = "manufacturer")
    private String manufacturer;

    @Column(name = "sku", length = 100)
    private String sku;

    @Column(name = "barcode", length = 100)
    private String barcode;

    @Column(name = "hsn_code", length = 20)
    private String hsnCode;

    @Column(name = "drug_schedule", length = 10)
    @Builder.Default
    private String drugSchedule = "OTC";

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "unit", length = 50)
    @Builder.Default
    private String unit = "PCS";

    @Column(name = "reorder_level")
    @Builder.Default
    private Integer reorderLevel = 0;

    @Column(name = "storage_condition", length = 100)
    private String storageCondition;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<ProductPrice> prices = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<ProductBatch> batches = new ArrayList<>();
}
