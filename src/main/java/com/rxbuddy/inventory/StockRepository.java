package com.rxbuddy.inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StockRepository extends JpaRepository<Stock, Long> {

    Optional<Stock> findByProductIdAndTenantId(Long productId, Long tenantId);

    Optional<Stock> findByProductIdAndStoreId(Long productId, Long storeId);

    List<Stock> findByTenantId(Long tenantId);
}
