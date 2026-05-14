package com.rxbuddy.tax;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaxConfigurationRepository extends JpaRepository<TaxConfiguration, Long> {

    List<TaxConfiguration> findByTenantIdAndIsActiveTrueOrderByPercentageAsc(Long tenantId);

    Optional<TaxConfiguration> findByTenantIdAndIsDefaultTrue(Long tenantId);

    Optional<TaxConfiguration> findByIdAndTenantId(Long id, Long tenantId);
}
