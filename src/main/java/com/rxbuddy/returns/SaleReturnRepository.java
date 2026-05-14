package com.rxbuddy.returns;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SaleReturnRepository extends JpaRepository<SaleReturn, Long> {

    Page<SaleReturn> findByTenantIdOrderByCreatedAtDesc(Long tenantId, Pageable pageable);

    Page<SaleReturn> findByTenantIdAndStatusOrderByCreatedAtDesc(Long tenantId, String status, Pageable pageable);

    List<SaleReturn> findByTenantIdAndOriginalBillIdOrderByCreatedAtDesc(Long tenantId, Long originalBillId);

    @EntityGraph(attributePaths = {"items"})
    @Query("SELECT sr FROM SaleReturn sr WHERE sr.id = :id AND sr.tenantId = :tenantId")
    Optional<SaleReturn> findByIdAndTenantId(@Param("id") Long id, @Param("tenantId") Long tenantId);
}
