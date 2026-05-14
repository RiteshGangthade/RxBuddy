package com.rxbuddy.doctor.dto;

import com.rxbuddy.doctor.DoctorCommission;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommissionResponse {

    private Long id;
    private Long doctorId;
    private String doctorName;
    private Long billId;
    private String billNumber;
    private BigDecimal billAmount;
    private String commissionType;
    private BigDecimal commissionValue;
    private BigDecimal commissionAmount;
    private String status;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;

    public static CommissionResponse fromEntity(DoctorCommission commission) {
        return CommissionResponse.builder()
                .id(commission.getId())
                .doctorId(commission.getDoctorId())
                .billId(commission.getBillId())
                .billAmount(commission.getBillAmount())
                .commissionType(commission.getCommissionType())
                .commissionValue(commission.getCommissionValue())
                .commissionAmount(commission.getCommissionAmount())
                .status(commission.getStatus())
                .paidAt(commission.getPaidAt())
                .createdAt(commission.getCreatedAt())
                .build();
    }
}
