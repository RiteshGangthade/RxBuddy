package com.rxbuddy.catalog.product;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ProductBatchRepository extends JpaRepository<ProductBatch, Long> {

    List<ProductBatch> findByProductIdAndIsActiveTrue(Long productId);

    List<ProductBatch> findByTenantIdAndExpiryDateBefore(Long tenantId, LocalDate date);

    org.springframework.data.domain.Page<ProductBatch> findByExpiryDateBeforeAndIsActiveTrue(
            LocalDate date, org.springframework.data.domain.Pageable pageable);
}
