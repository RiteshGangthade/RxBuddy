package com.rxbuddy.catalog.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByTenantIdAndDeletedAtIsNull(Long tenantId, Pageable pageable);

    Page<Product> findByTenantIdAndIsActiveTrueAndDeletedAtIsNull(Long tenantId, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.tenantId = :tenantId AND p.deletedAt IS NULL " +
            "AND (LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR LOWER(p.genericName) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR LOWER(p.manufacturer) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR p.barcode LIKE CONCAT('%', :query, '%'))")
    Page<Product> search(@Param("tenantId") Long tenantId, @Param("query") String query, Pageable pageable);

    Optional<Product> findByTenantIdAndBarcode(Long tenantId, String barcode);

    Optional<Product> findByIdAndTenantIdAndDeletedAtIsNull(Long id, Long tenantId);

    Page<Product> findByTenantIdAndDrugScheduleAndDeletedAtIsNull(Long tenantId, String drugSchedule, Pageable pageable);

    @Query("SELECT p FROM Product p JOIN Stock s ON s.productId = p.id AND s.tenantId = p.tenantId " +
            "WHERE p.tenantId = :tenantId AND p.deletedAt IS NULL " +
            "AND s.quantity <= p.reorderLevel")
    List<Product> findLowStock(@Param("tenantId") Long tenantId);
}
