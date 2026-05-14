package com.rxbuddy.report.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SalesReportResponse {

    private LocalDate periodStart;
    private LocalDate periodEnd;
    private long totalBills;
    private BigDecimal totalSales;
    private BigDecimal totalTax;
    private BigDecimal totalDiscount;
    private BigDecimal totalCollected;
    private BigDecimal totalOutstanding;
    private BigDecimal averageBillValue;
    private List<DailySales> dailyBreakdown;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DailySales {
        private LocalDate date;
        private long billCount;
        private BigDecimal salesAmount;
        private BigDecimal taxAmount;
        private BigDecimal collectedAmount;
    }
}
