package com.rxbuddy.tax;

import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.tax.dto.TaxConfigRequest;
import com.rxbuddy.tax.dto.TaxConfigResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TaxService {

    private final TaxConfigurationRepository taxConfigurationRepository;

    @Cacheable(value = "taxConfig", key = "#tenantId")
    public List<TaxConfigResponse> getAll(Long tenantId) {
        return taxConfigurationRepository.findByTenantIdAndIsActiveTrueOrderByPercentageAsc(tenantId).stream()
                .map(TaxConfigResponse::fromEntity)
                .toList();
    }

    @CacheEvict(value = "taxConfig", key = "#tenantId")
    @Transactional
    public TaxConfigResponse create(TaxConfigRequest request, Long tenantId) {
        // If this is set as default, unset any existing default
        if (Boolean.TRUE.equals(request.getIsDefault())) {
            taxConfigurationRepository.findByTenantIdAndIsDefaultTrue(tenantId)
                    .ifPresent(existing -> {
                        existing.setIsDefault(false);
                        taxConfigurationRepository.save(existing);
                    });
        }

        TaxConfiguration config = TaxConfiguration.builder()
                .name(request.getName())
                .percentage(request.getPercentage())
                .hsnCodes(request.getHsnCodes())
                .isDefault(Boolean.TRUE.equals(request.getIsDefault()))
                .isActive(true)
                .build();
        config.setTenantId(tenantId);

        config = taxConfigurationRepository.save(config);
        return TaxConfigResponse.fromEntity(config);
    }

    @CacheEvict(value = "taxConfig", key = "#tenantId")
    @Transactional
    public TaxConfigResponse update(Long id, TaxConfigRequest request, Long tenantId) {
        TaxConfiguration config = taxConfigurationRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("TaxConfiguration", "id", id));

        // If setting as default, unset any existing default
        if (Boolean.TRUE.equals(request.getIsDefault())) {
            taxConfigurationRepository.findByTenantIdAndIsDefaultTrue(tenantId)
                    .ifPresent(existing -> {
                        if (!existing.getId().equals(id)) {
                            existing.setIsDefault(false);
                            taxConfigurationRepository.save(existing);
                        }
                    });
        }

        config.setName(request.getName());
        config.setPercentage(request.getPercentage());
        config.setHsnCodes(request.getHsnCodes());
        config.setIsDefault(Boolean.TRUE.equals(request.getIsDefault()));

        config = taxConfigurationRepository.save(config);
        return TaxConfigResponse.fromEntity(config);
    }

    @CacheEvict(value = "taxConfig", key = "#tenantId")
    @Transactional
    public void delete(Long id, Long tenantId) {
        TaxConfiguration config = taxConfigurationRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("TaxConfiguration", "id", id));
        config.setIsActive(false);
        taxConfigurationRepository.save(config);
    }
}
