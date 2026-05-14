package com.rxbuddy.billing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TodaySummaryResponse {

    private long totalBills;
    private BigDecimal totalAmount;
    private BigDecimal totalPaid;
    private BigDecimal totalUnpaid;
}
