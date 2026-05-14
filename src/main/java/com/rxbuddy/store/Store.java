package com.rxbuddy.store;

import com.rxbuddy.common.entity.TenantBaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "stores", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"tenant_id", "code"})
}, indexes = {
    @Index(name = "idx_stores_tenant", columnList = "tenant_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Store extends TenantBaseEntity {

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "code", length = 50)
    private String code;

    @Column(name = "phone", length = 15)
    private String phone;

    @Column(name = "address_line", length = 500)
    private String addressLine;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "pincode", length = 10)
    private String pincode;

    @Column(name = "drug_license_no", length = 50)
    private String drugLicenseNo;

    @Column(name = "gstin", length = 15)
    private String gstin;

    @Column(name = "is_primary")
    @Builder.Default
    private Boolean isPrimary = false;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;
}
