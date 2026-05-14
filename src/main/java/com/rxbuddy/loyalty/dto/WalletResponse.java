package com.rxbuddy.loyalty.dto;

import com.rxbuddy.loyalty.CustomerWallet;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WalletResponse {

    private Long customerId;
    private String customerName;
    private BigDecimal balance;
    private BigDecimal totalEarned;
    private BigDecimal totalRedeemed;

    public static WalletResponse fromEntity(CustomerWallet wallet, String customerName) {
        return WalletResponse.builder()
                .customerId(wallet.getCustomerId())
                .customerName(customerName)
                .balance(wallet.getBalance())
                .totalEarned(wallet.getTotalEarned())
                .totalRedeemed(wallet.getTotalRedeemed())
                .build();
    }
}
