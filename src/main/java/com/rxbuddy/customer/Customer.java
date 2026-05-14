package com.rxbuddy.customer;

import com.rxbuddy.common.entity.TenantSoftDeleteEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "customers", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"tenant_id", "phone_hash"})
}, indexes = {
    @Index(name = "idx_customers_tenant", columnList = "tenant_id"),
    @Index(name = "idx_customers_phone_hash", columnList = "tenant_id, phone_hash")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Customer extends TenantSoftDeleteEntity {

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "phone", nullable = false, length = 500)
    private String phone; // encrypted

    @Column(name = "phone_hash", nullable = false, length = 64)
    private String phoneHash; // SHA-256 for lookups

    @Column(name = "email", length = 500)
    private String email; // encrypted

    @Column(name = "address_line", length = 1000)
    private String addressLine; // encrypted

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "pincode", length = 10)
    private String pincode;

    @Column(name = "dob")
    private LocalDate dob;

    @Column(name = "gender", length = 10)
    private String gender; // MALE, FEMALE, OTHER

    @Column(name = "customer_type", length = 20)
    @Builder.Default
    private String customerType = "REGULAR"; // REGULAR, WHOLESALE, VIP

    @Column(name = "allergies", columnDefinition = "TEXT")
    private String allergies;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;
}
