package com.rxbuddy.report;

import com.rxbuddy.report.dto.SalesReportResponse;
import com.rxbuddy.report.dto.SalesReportResponse.DailySales;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SalesReportService {

    @PersistenceContext
    private EntityManager entityManager;

    public SalesReportResponse getSalesReport(Long tenantId, LocalDate startDate, LocalDate endDate) {
        // Aggregate totals
        Query summaryQuery = entityManager.createNativeQuery(
                "SELECT COUNT(*) AS total_bills, " +
                "COALESCE(SUM(total_amount), 0) AS total_sales, " +
                "COALESCE(SUM(tax_amount), 0) AS total_tax, " +
                "COALESCE(SUM(discount_amount), 0) AS total_discount, " +
                "COALESCE(SUM(paid_amount), 0) AS total_collected, " +
                "COALESCE(SUM(balance_amount), 0) AS total_outstanding " +
                "FROM bills " +
                "WHERE tenant_id = :tenantId " +
                "AND bill_date BETWEEN :startDate AND :endDate " +
                "AND is_draft = false " +
                "AND status != 'CANCELLED'"
        );
        summaryQuery.setParameter("tenantId", tenantId);
        summaryQuery.setParameter("startDate", startDate);
        summaryQuery.setParameter("endDate", endDate);

        Object[] summary = (Object[]) summaryQuery.getSingleResult();

        long totalBills = ((Number) summary[0]).longValue();
        BigDecimal totalSales = toBigDecimal(summary[1]);
        BigDecimal totalTax = toBigDecimal(summary[2]);
        BigDecimal totalDiscount = toBigDecimal(summary[3]);
        BigDecimal totalCollected = toBigDecimal(summary[4]);
        BigDecimal totalOutstanding = toBigDecimal(summary[5]);

        BigDecimal averageBillValue = totalBills > 0
                ? totalSales.divide(BigDecimal.valueOf(totalBills), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // Daily breakdown
        Query dailyQuery = entityManager.createNativeQuery(
                "SELECT bill_date, " +
                "COUNT(*) AS bill_count, " +
                "COALESCE(SUM(total_amount), 0) AS sales_amount, " +
                "COALESCE(SUM(tax_amount), 0) AS tax_amount, " +
                "COALESCE(SUM(paid_amount), 0) AS collected_amount " +
                "FROM bills " +
                "WHERE tenant_id = :tenantId " +
                "AND bill_date BETWEEN :startDate AND :endDate " +
                "AND is_draft = false " +
                "AND status != 'CANCELLED' " +
                "GROUP BY bill_date " +
                "ORDER BY bill_date"
        );
        dailyQuery.setParameter("tenantId", tenantId);
        dailyQuery.setParameter("startDate", startDate);
        dailyQuery.setParameter("endDate", endDate);

        @SuppressWarnings("unchecked")
        List<Object[]> dailyRows = dailyQuery.getResultList();
        List<DailySales> dailyBreakdown = new ArrayList<>();

        for (Object[] row : dailyRows) {
            LocalDate date;
            if (row[0] instanceof Date) {
                date = ((Date) row[0]).toLocalDate();
            } else {
                date = (LocalDate) row[0];
            }

            dailyBreakdown.add(DailySales.builder()
                    .date(date)
                    .billCount(((Number) row[1]).longValue())
                    .salesAmount(toBigDecimal(row[2]))
                    .taxAmount(toBigDecimal(row[3]))
                    .collectedAmount(toBigDecimal(row[4]))
                    .build());
        }

        return SalesReportResponse.builder()
                .periodStart(startDate)
                .periodEnd(endDate)
                .totalBills(totalBills)
                .totalSales(totalSales)
                .totalTax(totalTax)
                .totalDiscount(totalDiscount)
                .totalCollected(totalCollected)
                .totalOutstanding(totalOutstanding)
                .averageBillValue(averageBillValue)
                .dailyBreakdown(dailyBreakdown)
                .build();
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal) return ((BigDecimal) value).setScale(2, RoundingMode.HALF_UP);
        return new BigDecimal(value.toString()).setScale(2, RoundingMode.HALF_UP);
    }
}
