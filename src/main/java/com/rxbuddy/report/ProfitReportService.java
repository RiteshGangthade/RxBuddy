package com.rxbuddy.report;

import com.rxbuddy.report.dto.ProfitReportResponse;
import com.rxbuddy.report.dto.ProfitReportResponse.ProductProfit;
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
public class ProfitReportService {

    @PersistenceContext
    private EntityManager entityManager;

    public ProfitReportResponse getProfitReport(Long tenantId, LocalDate startDate, LocalDate endDate) {
        // Total revenue from bill items (sum of totalAmount on sold items)
        Query revenueQuery = entityManager.createNativeQuery(
                "SELECT COALESCE(SUM(bi.total_amount), 0) " +
                "FROM bill_items bi " +
                "JOIN bills b ON b.id = bi.bill_id " +
                "WHERE b.tenant_id = :tenantId " +
                "AND b.bill_date BETWEEN :startDate AND :endDate " +
                "AND b.is_draft = false " +
                "AND b.status != 'CANCELLED'"
        );
        revenueQuery.setParameter("tenantId", tenantId);
        revenueQuery.setParameter("startDate", startDate);
        revenueQuery.setParameter("endDate", endDate);
        BigDecimal totalRevenue = toBigDecimal(revenueQuery.getSingleResult());

        // Total cost: purchase price * quantity sold for each item
        Query costQuery = entityManager.createNativeQuery(
                "SELECT COALESCE(SUM(pp.price * bi.quantity), 0) " +
                "FROM bill_items bi " +
                "JOIN bills b ON b.id = bi.bill_id " +
                "LEFT JOIN product_prices pp ON pp.product_id = bi.product_id " +
                "    AND pp.price_type = 'PURCHASE' AND pp.is_active = true " +
                "WHERE b.tenant_id = :tenantId " +
                "AND b.bill_date BETWEEN :startDate AND :endDate " +
                "AND b.is_draft = false " +
                "AND b.status != 'CANCELLED'"
        );
        costQuery.setParameter("tenantId", tenantId);
        costQuery.setParameter("startDate", startDate);
        costQuery.setParameter("endDate", endDate);
        BigDecimal totalCost = toBigDecimal(costQuery.getSingleResult());

        BigDecimal grossProfit = totalRevenue.subtract(totalCost);
        BigDecimal profitMargin = totalRevenue.compareTo(BigDecimal.ZERO) > 0
                ? grossProfit.multiply(BigDecimal.valueOf(100)).divide(totalRevenue, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // Top products by profit
        Query topProductsQuery = entityManager.createNativeQuery(
                "SELECT bi.product_id, " +
                "bi.product_name, " +
                "SUM(bi.total_amount) AS revenue, " +
                "COALESCE(SUM(pp.price * bi.quantity), 0) AS cost, " +
                "SUM(bi.total_amount) - COALESCE(SUM(pp.price * bi.quantity), 0) AS profit, " +
                "SUM(bi.quantity) AS quantity_sold " +
                "FROM bill_items bi " +
                "JOIN bills b ON b.id = bi.bill_id " +
                "LEFT JOIN product_prices pp ON pp.product_id = bi.product_id " +
                "    AND pp.price_type = 'PURCHASE' AND pp.is_active = true " +
                "WHERE b.tenant_id = :tenantId " +
                "AND b.bill_date BETWEEN :startDate AND :endDate " +
                "AND b.is_draft = false " +
                "AND b.status != 'CANCELLED' " +
                "GROUP BY bi.product_id, bi.product_name " +
                "ORDER BY profit DESC " +
                "LIMIT 20"
        );
        topProductsQuery.setParameter("tenantId", tenantId);
        topProductsQuery.setParameter("startDate", startDate);
        topProductsQuery.setParameter("endDate", endDate);

        @SuppressWarnings("unchecked")
        List<Object[]> productRows = topProductsQuery.getResultList();
        List<ProductProfit> topProducts = new ArrayList<>();

        for (Object[] row : productRows) {
            BigDecimal revenue = toBigDecimal(row[2]);
            BigDecimal cost = toBigDecimal(row[3]);
            BigDecimal profit = toBigDecimal(row[4]);
            BigDecimal margin = revenue.compareTo(BigDecimal.ZERO) > 0
                    ? profit.multiply(BigDecimal.valueOf(100)).divide(revenue, 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            topProducts.add(ProductProfit.builder()
                    .productId(((Number) row[0]).longValue())
                    .productName((String) row[1])
                    .revenue(revenue)
                    .cost(cost)
                    .profit(profit)
                    .marginPercent(margin)
                    .quantitySold(((Number) row[5]).longValue())
                    .build());
        }

        return ProfitReportResponse.builder()
                .periodStart(startDate)
                .periodEnd(endDate)
                .totalRevenue(totalRevenue)
                .totalCost(totalCost)
                .grossProfit(grossProfit)
                .profitMargin(profitMargin)
                .topProducts(topProducts)
                .build();
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal) return ((BigDecimal) value).setScale(2, RoundingMode.HALF_UP);
        return new BigDecimal(value.toString()).setScale(2, RoundingMode.HALF_UP);
    }
}
