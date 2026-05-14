package com.rxbuddy.platform.subscription;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

    @Query("SELECT s FROM Subscription s JOIN FETCH s.plan ORDER BY s.createdAt DESC")
    Page<Subscription> findAllWithPlan(Pageable pageable);

    @Query("SELECT s FROM Subscription s JOIN FETCH s.plan WHERE s.tenantId = :tenantId AND s.status IN ('TRIAL', 'ACTIVE', 'GRACE') ORDER BY s.endDate DESC LIMIT 1")
    Optional<Subscription> findActiveByTenantId(Long tenantId);

    @Query("SELECT s FROM Subscription s JOIN FETCH s.plan WHERE s.tenantId = :tenantId ORDER BY s.createdAt DESC LIMIT 1")
    Optional<Subscription> findLatestByTenantId(Long tenantId);

    @Query("SELECT COUNT(s) FROM Subscription s WHERE s.status IN ('TRIAL', 'ACTIVE', 'GRACE') AND s.endDate >= CURRENT_DATE")
    long countActiveSubscriptions();
}
