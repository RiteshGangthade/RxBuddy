package com.rxbuddy.loyalty.dto;

import com.rxbuddy.loyalty.WalletTransaction;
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
public class WalletTransactionResponse {

    private Long id;
    private Long walletId;
    private String transactionType;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private String referenceType;
    private Long referenceId;
    private String description;
    private Long performedBy;
    private LocalDateTime createdAt;

    public static WalletTransactionResponse fromEntity(WalletTransaction txn) {
        return WalletTransactionResponse.builder()
                .id(txn.getId())
                .walletId(txn.getWalletId())
                .transactionType(txn.getTransactionType())
                .amount(txn.getAmount())
                .balanceAfter(txn.getBalanceAfter())
                .referenceType(txn.getReferenceType())
                .referenceId(txn.getReferenceId())
                .description(txn.getDescription())
                .performedBy(txn.getPerformedBy())
                .createdAt(txn.getCreatedAt())
                .build();
    }
}
