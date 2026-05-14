package com.rxbuddy.customer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Page<Customer> findByTenantIdAndDeletedAtIsNull(Long tenantId, Pageable pageable);

    Page<Customer> findByTenantIdAndIsActiveTrueAndDeletedAtIsNull(Long tenantId, Pageable pageable);

    Optional<Customer> findByIdAndTenantIdAndDeletedAtIsNull(Long id, Long tenantId);

    Optional<Customer> findByTenantIdAndPhoneHash(Long tenantId, String phoneHash);

    @Query("SELECT c FROM Customer c WHERE c.tenantId = :tenantId AND c.deletedAt IS NULL " +
           "AND (LOWER(c.name) LIKE LOWER(CONCAT('%', :query, '%')) OR c.phoneHash = :phoneHash)")
    Page<Customer> searchByNameOrPhone(@Param("tenantId") Long tenantId,
                                      @Param("query") String query,
                                      @Param("phoneHash") String phoneHash,
                                      Pageable pageable);

    long countByTenantIdAndDeletedAtIsNull(Long tenantId);
}
