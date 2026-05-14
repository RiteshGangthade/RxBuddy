package com.rxbuddy.ai;

import com.fasterxml.jackson.annotation.JsonInclude;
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
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DashboardInsightsResponse {

    private String insights;
    private boolean aiPowered;
    private String message;
    private LocalDateTime generatedAt;
    private DataSummary dataSummary;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DataSummary {
        private long todayBills;
        private BigDecimal todaySales;
        private long weekBills;
        private BigDecimal weekSales;
        private long monthBills;
        private BigDecimal monthSales;
        private long lowStockCount;
        private long outOfStockCount;
        private long expiringIn30Days;
        private long totalProducts;
    }
}
