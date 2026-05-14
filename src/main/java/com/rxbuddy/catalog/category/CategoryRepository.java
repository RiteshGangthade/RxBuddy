package com.rxbuddy.catalog.category;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByTenantIdAndDeletedAtIsNullOrderByNameAsc(Long tenantId);

    List<Category> findByTenantIdAndIsActiveTrueAndDeletedAtIsNullOrderByNameAsc(Long tenantId);

    List<Category> findByTenantIdAndParentIsNullAndDeletedAtIsNullOrderByNameAsc(Long tenantId);

    Optional<Category> findByIdAndTenantIdAndDeletedAtIsNull(Long id, Long tenantId);

    boolean existsByTenantIdAndNameAndParentAndDeletedAtIsNull(Long tenantId, String name, Category parent);

    Optional<Category> findByNameAndTenantId(String name, Long tenantId);
}
