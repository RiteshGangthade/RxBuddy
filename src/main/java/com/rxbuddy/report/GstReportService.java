package com.rxbuddy.report;

import com.rxbuddy.report.dto.GstReportResponse;
import com.rxbuddy.report.dto.GstReportResponse.HsnEntry;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GstReportService {

    @PersistenceContext
    private EntityManager entityManager;

    public GstReportResponse getGstReport(Long tenantId, LocalDate startDate, LocalDate endDate) {
        // Aggregate totals
        Query totalsQuery = entityManager.createNativeQuery(
                "SELECT COALESCE(SUM(bi.unit_price * bi.quantity - bi.discount_amount), 0) AS taxable_amount, " +
                "COALESCE(SUM(bi.unit_price * bi.quantity * bi.cgst_percentage / 100), 0) AS total_cgst, " +
                "COALESCE(SUM(bi.unit_price * bi.quantity * bi.sgst_percentage / 100), 0) AS total_sgst, " +
                "COALESCE(SUM(bi.tax_amount), 0) AS total_tax " +
                "FROM bill_items bi " +
                "JOIN bills b ON b.id = bi.bill_id " +
                "WHERE b.tenant_id = :tenantId " +
                "AND b.bill_date BETWEEN :startDate AND :endDate " +
                "AND b.is_draft = false " +
                "AND b.status != 'CANCELLED'"
        );
        totalsQuery.setParameter("tenantId", tenantId);
        totalsQuery.setParameter("startDate", startDate);
        totalsQuery.setParameter("endDate", endDate);

        Object[] totals = (Object[]) totalsQuery.getSingleResult();
        BigDecimal totalTaxableAmount = toBigDecimal(totals[0]);
        BigDecimal totalCgst = toBigDecimal(totals[1]);
        BigDecimal totalSgst = toBigDecimal(totals[2]);
        BigDecimal totalTax = toBigDecimal(totals[3]);

        // HSN breakdown
        Query hsnQuery = entityManager.createNativeQuery(
                "SELECT COALESCE(bi.hsn_code, 'UNSPECIFIED') AS hsn_code, " +
                "COALESCE(SUM(bi.unit_price * bi.quantity - bi.discount_amount), 0) AS taxable_amount, " +
                "COALESCE(SUM(bi.unit_price * bi.quantity * bi.cgst_percentage / 100), 0) AS cgst_amount, " +
                "COALESCE(SUM(bi.unit_price * bi.quantity * bi.sgst_percentage / 100), 0) AS sgst_amount, " +
                "COALESCE(SUM(bi.tax_amount), 0) AS total_tax, " +
                "COUNT(*) AS item_count " +
                "FROM bill_items bi " +
                "JOIN bills b ON b.id = bi.bill_id " +
                "WHERE b.tenant_id = :tenantId " +
                "AND b.bill_date BETWEEN :startDate AND :endDate " +
                "AND b.is_draft = false " +
                "AND b.status != 'CANCELLED' " +
                "GROUP BY COALESCE(bi.hsn_code, 'UNSPECIFIED') " +
                "ORDER BY total_tax DESC"
        );
        hsnQuery.setParameter("tenantId", tenantId);
        hsnQuery.setParameter("startDate", startDate);
        hsnQuery.setParameter("endDate", endDate);

        @SuppressWarnings("unchecked")
        List<Object[]> hsnRows = hsnQuery.getResultList();
        List<HsnEntry> hsnBreakdown = new ArrayList<>();

        for (Object[] row : hsnRows) {
            hsnBreakdown.add(HsnEntry.builder()
                    .hsnCode((String) row[0])
                    .taxableAmount(toBigDecimal(row[1]))
                    .cgstAmount(toBigDecimal(row[2]))
                    .sgstAmount(toBigDecimal(row[3]))
                    .totalTax(toBigDecimal(row[4]))
                    .itemCount(((Number) row[5]).longValue())
                    .build());
        }

        return GstReportResponse.builder()
                .periodStart(startDate)
                .periodEnd(endDate)
                .totalTaxableAmount(totalTaxableAmount)
                .totalCgst(totalCgst)
                .totalSgst(totalSgst)
                .totalTax(totalTax)
                .hsnBreakdown(hsnBreakdown)
                .build();
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal) return ((BigDecimal) value).setScale(2, RoundingMode.HALF_UP);
        return new BigDecimal(value.toString()).setScale(2, RoundingMode.HALF_UP);
    }
}
