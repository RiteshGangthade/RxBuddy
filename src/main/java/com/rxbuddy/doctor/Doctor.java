package com.rxbuddy.doctor;

import com.rxbuddy.common.entity.TenantSoftDeleteEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "doctors", indexes = {
    @Index(name = "idx_doctors_tenant", columnList = "tenant_id"),
    @Index(name = "idx_doctors_phone_hash", columnList = "tenant_id, phone_hash")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Doctor extends TenantSoftDeleteEntity {

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "phone", nullable = false, length = 500)
    private String phone; // encrypted

    @Column(name = "phone_hash", nullable = false, length = 64)
    private String phoneHash; // SHA-256

    @Column(name = "email", length = 500)
    private String email; // encrypted

    @Column(name = "specialization")
    private String specialization;

    @Column(name = "clinic_name")
    private String clinicName;

    @Column(name = "registration_number", length = 100)
    private String registrationNumber;

    @Column(name = "address_line", length = 1000)
    private String addressLine; // encrypted

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "pincode", length = 10)
    private String pincode;

    @Column(name = "commission_type", length = 15)
    @Builder.Default
    private String commissionType = "PERCENTAGE"; // FLAT, PERCENTAGE

    @Column(name = "commission_value", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal commissionValue = BigDecimal.ZERO;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;
}
