package com.rxbuddy.iam.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserTenantRepository extends JpaRepository<UserTenant, Long> {

    List<UserTenant> findByUserIdAndIsActiveTrue(Long userId);

    Optional<UserTenant> findByUserIdAndTenantId(Long userId, Long tenantId);

    @Query("SELECT ut FROM UserTenant ut JOIN FETCH ut.role r LEFT JOIN FETCH r.permissions WHERE ut.user.id = :userId AND ut.tenantId = :tenantId AND ut.isActive = true")
    Optional<UserTenant> findByUserIdAndTenantIdWithRole(Long userId, Long tenantId);

    List<UserTenant> findByTenantIdAndIsActiveTrue(Long tenantId);

    long countByTenantIdAndIsActiveTrue(Long tenantId);
}
