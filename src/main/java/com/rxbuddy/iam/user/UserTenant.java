package com.rxbuddy.iam.user;

import com.rxbuddy.common.entity.BaseEntity;
import com.rxbuddy.iam.role.Role;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_tenants", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"user_id", "tenant_id"})
}, indexes = {
    @Index(name = "idx_user_tenants_tenant", columnList = "tenant_id"),
    @Index(name = "idx_user_tenants_user", columnList = "user_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserTenant extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "store_id")
    private Long storeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;
}
