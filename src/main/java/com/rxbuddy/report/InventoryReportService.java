package com.rxbuddy.report;

import com.rxbuddy.report.dto.InventoryReportResponse;
import com.rxbuddy.report.dto.InventoryReportResponse.ExpiryItem;
import com.rxbuddy.report.dto.InventoryReportResponse.StockItem;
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
public class InventoryReportService {

    @PersistenceContext
    private EntityManager entityManager;

    public InventoryReportResponse getInventoryReport(Long tenantId) {
        // Total products count
        Query totalProductsQuery = entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM products WHERE tenant_id = :tenantId AND deleted_at IS NULL"
        );
        totalProductsQuery.setParameter("tenantId", tenantId);
        long totalProducts = ((Number) totalProductsQuery.getSingleResult()).longValue();

        // Total stock value (purchase price * quantity)
        Query stockValueQuery = entityManager.createNativeQuery(
                "SELECT COALESCE(SUM(pp.price * s.quantity), 0) " +
                "FROM stock s " +
                "JOIN product_prices pp ON pp.product_id = s.product_id AND pp.price_type = 'PURCHASE' AND pp.is_active = true " +
                "WHERE s.tenant_id = :tenantId"
        );
        stockValueQuery.setParameter("tenantId", tenantId);
        BigDecimal totalStockValue = toBigDecimal(stockValueQuery.getSingleResult());

        // Low stock count (quantity > 0 but <= reorder_level)
        Query lowStockCountQuery = entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM stock s " +
                "JOIN products p ON p.id = s.product_id AND p.tenant_id = s.tenant_id " +
                "WHERE s.tenant_id = :tenantId " +
                "AND p.deleted_at IS NULL " +
                "AND s.quantity > 0 " +
                "AND s.quantity <= p.reorder_level " +
                "AND p.reorder_level > 0"
        );
        lowStockCountQuery.setParameter("tenantId", tenantId);
        long lowStockCount = ((Number) lowStockCountQuery.getSingleResult()).longValue();

        // Out of stock count
        Query outOfStockQuery = entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM stock s " +
                "JOIN products p ON p.id = s.product_id AND p.tenant_id = s.tenant_id " +
                "WHERE s.tenant_id = :tenantId " +
                "AND p.deleted_at IS NULL " +
                "AND s.quantity = 0"
        );
        outOfStockQuery.setParameter("tenantId", tenantId);
        long outOfStockCount = ((Number) outOfStockQuery.getSingleResult()).longValue();

        // Expiring batches within 30 days
        LocalDate now = LocalDate.now();
        LocalDate thirtyDays = now.plusDays(30);
        LocalDate ninetyDays = now.plusDays(90);

        Query expiring30Query = entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM product_batches pb " +
                "JOIN products p ON p.id = pb.product_id " +
                "WHERE pb.tenant_id = :tenantId " +
                "AND p.deleted_at IS NULL " +
                "AND pb.is_active = true " +
                "AND pb.quantity > 0 " +
                "AND pb.expiry_date BETWEEN :now AND :thirtyDays"
        );
        expiring30Query.setParameter("tenantId", tenantId);
        expiring30Query.setParameter("now", now);
        expiring30Query.setParameter("thirtyDays", thirtyDays);
        long expiringWithin30Days = ((Number) expiring30Query.getSingleResult()).longValue();

        Query expiring90Query = entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM product_batches pb " +
                "JOIN products p ON p.id = pb.product_id " +
                "WHERE pb.tenant_id = :tenantId " +
                "AND p.deleted_at IS NULL " +
                "AND pb.is_active = true " +
                "AND pb.quantity > 0 " +
                "AND pb.expiry_date BETWEEN :now AND :ninetyDays"
        );
        expiring90Query.setParameter("tenantId", tenantId);
        expiring90Query.setParameter("now", now);
        expiring90Query.setParameter("ninetyDays", ninetyDays);
        long expiringWithin90Days = ((Number) expiring90Query.getSingleResult()).longValue();

        // Low stock items detail
        Query lowStockItemsQuery = entityManager.createNativeQuery(
                "SELECT p.id, p.name, p.barcode, s.quantity, p.reorder_level " +
                "FROM stock s " +
                "JOIN products p ON p.id = s.product_id AND p.tenant_id = s.tenant_id " +
                "WHERE s.tenant_id = :tenantId " +
                "AND p.deleted_at IS NULL " +
                "AND s.quantity <= p.reorder_level " +
                "AND p.reorder_level > 0 " +
                "ORDER BY s.quantity ASC " +
                "LIMIT 50"
        );
        lowStockItemsQuery.setParameter("tenantId", tenantId);

        @SuppressWarnings("unchecked")
        List<Object[]> lowStockRows = lowStockItemsQuery.getResultList();
        List<StockItem> lowStockItems = new ArrayList<>();
        for (Object[] row : lowStockRows) {
            lowStockItems.add(StockItem.builder()
                    .productId(((Number) row[0]).longValue())
                    .productName((String) row[1])
                    .barcode((String) row[2])
                    .currentStock(((Number) row[3]).intValue())
                    .reorderLevel(((Number) row[4]).intValue())
                    .build());
        }

        // Expiring items detail (within 90 days)
        Query expiringItemsQuery = entityManager.createNativeQuery(
                "SELECT p.id, p.name, pb.batch_number, pb.expiry_date, pb.quantity " +
                "FROM product_batches pb " +
                "JOIN products p ON p.id = pb.product_id " +
                "WHERE pb.tenant_id = :tenantId " +
                "AND p.deleted_at IS NULL " +
                "AND pb.is_active = true " +
                "AND pb.quantity > 0 " +
                "AND pb.expiry_date BETWEEN :now AND :ninetyDays " +
                "ORDER BY pb.expiry_date ASC " +
                "LIMIT 50"
        );
        expiringItemsQuery.setParameter("tenantId", tenantId);
        expiringItemsQuery.setParameter("now", now);
        expiringItemsQuery.setParameter("ninetyDays", ninetyDays);

        @SuppressWarnings("unchecked")
        List<Object[]> expiryRows = expiringItemsQuery.getResultList();
        List<ExpiryItem> expiringItems = new ArrayList<>();
        for (Object[] row : expiryRows) {
            LocalDate expiryDate;
            if (row[3] instanceof Date) {
                expiryDate = ((Date) row[3]).toLocalDate();
            } else {
                expiryDate = (LocalDate) row[3];
            }

            expiringItems.add(ExpiryItem.builder()
                    .productId(((Number) row[0]).longValue())
                    .productName((String) row[1])
                    .batchNumber((String) row[2])
                    .expiryDate(expiryDate)
                    .quantity(((Number) row[4]).intValue())
                    .build());
        }

        return InventoryReportResponse.builder()
                .totalProducts(totalProducts)
                .totalStockValue(totalStockValue)
                .lowStockCount(lowStockCount)
                .outOfStockCount(outOfStockCount)
                .expiringWithin30Days(expiringWithin30Days)
                .expiringWithin90Days(expiringWithin90Days)
                .lowStockItems(lowStockItems)
                .expiringItems(expiringItems)
                .build();
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal) return ((BigDecimal) value).setScale(2, RoundingMode.HALF_UP);
        return new BigDecimal(value.toString()).setScale(2, RoundingMode.HALF_UP);
    }
}
