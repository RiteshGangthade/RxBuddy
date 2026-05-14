package com.rxbuddy.configuration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TenantConfigurationRepository extends JpaRepository<TenantConfiguration, Long> {

    List<TenantConfiguration> findByTenantIdOrderByConfigKeyAsc(Long tenantId);

    Optional<TenantConfiguration> findByTenantIdAndConfigKey(Long tenantId, String configKey);
}
