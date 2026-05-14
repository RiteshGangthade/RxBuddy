package com.rxbuddy.billing;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class GstCalculationService {

    private static final BigDecimal TWO = new BigDecimal("2");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    /**
     * Calculates GST breakdown for intra-state supply (India default).
     * GST is split equally into CGST and SGST.
     * E.g., 12% GST on Rs 1000 = 6% CGST (Rs 60) + 6% SGST (Rs 60) = Rs 120 total tax.
     */
    public GstBreakdown calculateGst(BigDecimal taxableAmount, BigDecimal gstPercentage) {
        if (gstPercentage == null || gstPercentage.compareTo(BigDecimal.ZERO) == 0) {
            return GstBreakdown.builder()
                    .cgstPercentage(BigDecimal.ZERO)
                    .sgstPercentage(BigDecimal.ZERO)
                    .cgstAmount(BigDecimal.ZERO)
                    .sgstAmount(BigDecimal.ZERO)
                    .totalTax(BigDecimal.ZERO)
                    .build();
        }

        BigDecimal halfRate = gstPercentage.divide(TWO, 2, RoundingMode.HALF_UP);
        BigDecimal totalTax = taxableAmount.multiply(gstPercentage)
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal cgstAmount = taxableAmount.multiply(halfRate)
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal sgstAmount = totalTax.subtract(cgstAmount);

        return GstBreakdown.builder()
                .cgstPercentage(halfRate)
                .sgstPercentage(halfRate)
                .cgstAmount(cgstAmount)
                .sgstAmount(sgstAmount)
                .totalTax(totalTax)
                .build();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GstBreakdown {
        private BigDecimal cgstPercentage;
        private BigDecimal sgstPercentage;
        private BigDecimal cgstAmount;
        private BigDecimal sgstAmount;
        private BigDecimal totalTax;
    }
}
