package com.rxbuddy.platform.tenant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TenantRepository extends JpaRepository<Tenant, Long> {

    @Query("SELECT t FROM Tenant t WHERE t.deletedAt IS NULL")
    Page<Tenant> findAllActive(Pageable pageable);

    @Query("SELECT t FROM Tenant t WHERE t.deletedAt IS NULL AND (LOWER(t.name) LIKE LOWER(CONCAT('%', :query, '%')) OR t.phone LIKE CONCAT('%', :query, '%'))")
    Page<Tenant> search(String query, Pageable pageable);

    Optional<Tenant> findByPhone(String phone);

    boolean existsByPhone(String phone);

    boolean existsByEmail(String email);

    @Query("SELECT COUNT(t) FROM Tenant t WHERE t.isActive = true AND t.deletedAt IS NULL")
    long countActive();
}
