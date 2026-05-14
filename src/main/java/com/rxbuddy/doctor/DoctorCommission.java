package com.rxbuddy.doctor;

import com.rxbuddy.common.entity.TenantBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "doctor_commissions", indexes = {
    @Index(name = "idx_doctor_commissions_doctor", columnList = "doctor_id"),
    @Index(name = "idx_doctor_commissions_tenant", columnList = "tenant_id"),
    @Index(name = "idx_doctor_commissions_status", columnList = "status")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoctorCommission extends TenantBaseEntity {

    @Column(name = "doctor_id", nullable = false)
    private Long doctorId;

    @Column(name = "bill_id", nullable = false)
    private Long billId;

    @Column(name = "bill_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal billAmount;

    @Column(name = "commission_type", nullable = false, length = 15)
    private String commissionType; // FLAT, PERCENTAGE

    @Column(name = "commission_value", nullable = false, precision = 10, scale = 2)
    private BigDecimal commissionValue;

    @Column(name = "commission_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal commissionAmount;

    @Column(name = "status", length = 10)
    @Builder.Default
    private String status = "PENDING"; // PENDING, PAID

    @Column(name = "paid_at")
    private LocalDateTime paidAt;
}
