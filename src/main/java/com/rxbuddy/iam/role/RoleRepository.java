package com.rxbuddy.iam.role;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByCode(String code);

    @Query("SELECT r FROM Role r WHERE (r.tenantId IS NULL OR r.tenantId = :tenantId) AND r.isActive = true")
    List<Role> findAvailableRoles(Long tenantId);

    List<Role> findByTenantIdIsNullAndIsSystemRoleTrue();

    @Query("SELECT r FROM Role r LEFT JOIN FETCH r.permissions WHERE r.id = :id")
    Optional<Role> findByIdWithPermissions(Long id);
}
