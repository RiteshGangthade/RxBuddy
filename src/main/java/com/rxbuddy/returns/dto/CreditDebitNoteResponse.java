package com.rxbuddy.returns.dto;

import com.rxbuddy.returns.CreditDebitNote;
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
public class CreditDebitNoteResponse {

    private Long id;
    private Long tenantId;
    private String noteNumber;
    private String noteType;
    private Long customerId;
    private String customerName;
    private Long originalBillId;
    private Long returnId;
    private BigDecimal amount;
    private String reason;
    private String status;
    private Long createdBy;
    private LocalDateTime createdAt;

    public static CreditDebitNoteResponse fromEntity(CreditDebitNote entity) {
        return fromEntity(entity, null);
    }

    public static CreditDebitNoteResponse fromEntity(CreditDebitNote entity, String customerName) {
        return CreditDebitNoteResponse.builder()
                .id(entity.getId())
                .tenantId(entity.getTenantId())
                .noteNumber(entity.getNoteNumber())
                .noteType(entity.getNoteType())
                .customerId(entity.getCustomerId())
                .customerName(customerName)
                .originalBillId(entity.getOriginalBillId())
                .returnId(entity.getReturnId())
                .amount(entity.getAmount())
                .reason(entity.getReason())
                .status(entity.getStatus())
                .createdBy(entity.getCreatedBy())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
