package com.rxbuddy.configuration;

import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.configuration.dto.ConfigRequest;
import com.rxbuddy.configuration.dto.ConfigResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TenantConfigService {

    private final TenantConfigurationRepository configurationRepository;

    @Cacheable(value = "tenantConfig", key = "#tenantId")
    public List<ConfigResponse> getConfigs(Long tenantId) {
        return configurationRepository.findByTenantIdOrderByConfigKeyAsc(tenantId).stream()
                .map(ConfigResponse::fromEntity)
                .toList();
    }

    public ConfigResponse getConfig(Long tenantId, String key) {
        TenantConfiguration config = configurationRepository.findByTenantIdAndConfigKey(tenantId, key)
                .orElseThrow(() -> new ResourceNotFoundException("Configuration", "key", key));
        return ConfigResponse.fromEntity(config);
    }

    @CacheEvict(value = "tenantConfig", key = "#tenantId")
    @Transactional
    public ConfigResponse saveConfig(ConfigRequest request, Long tenantId) {
        TenantConfiguration config = configurationRepository
                .findByTenantIdAndConfigKey(tenantId, request.getConfigKey())
                .orElse(TenantConfiguration.builder()
                        .tenantId(tenantId)
                        .configKey(request.getConfigKey())
                        .build());

        config.setConfigValue(request.getConfigValue());
        config.setConfigType(request.getConfigType() != null ? request.getConfigType() : "STRING");
        config.setDescription(request.getDescription());

        config = configurationRepository.save(config);
        return ConfigResponse.fromEntity(config);
    }

    @Transactional
    public List<ConfigResponse> saveConfigs(List<ConfigRequest> requests, Long tenantId) {
        List<ConfigResponse> responses = new ArrayList<>();
        for (ConfigRequest request : requests) {
            responses.add(saveConfig(request, tenantId));
        }
        return responses;
    }

    @CacheEvict(value = "tenantConfig", key = "#tenantId")
    @Transactional
    public void deleteConfig(Long tenantId, String key) {
        TenantConfiguration config = configurationRepository.findByTenantIdAndConfigKey(tenantId, key)
                .orElseThrow(() -> new ResourceNotFoundException("Configuration", "key", key));
        configurationRepository.delete(config);
    }
}
