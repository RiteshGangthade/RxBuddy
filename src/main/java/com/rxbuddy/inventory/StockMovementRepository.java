package com.rxbuddy.inventory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    Page<StockMovement> findByProductIdAndTenantIdOrderByCreatedAtDesc(Long productId, Long tenantId, Pageable pageable);

    Page<StockMovement> findByTenantIdOrderByCreatedAtDesc(Long tenantId, Pageable pageable);
}
