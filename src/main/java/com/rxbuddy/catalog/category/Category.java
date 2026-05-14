package com.rxbuddy.catalog.category;

import com.rxbuddy.common.entity.TenantSoftDeleteEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "categories", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"tenant_id", "name", "parent_id"})
}, indexes = {
    @Index(name = "idx_categories_tenant", columnList = "tenant_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Category extends TenantSoftDeleteEntity {

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Category parent;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;
}
