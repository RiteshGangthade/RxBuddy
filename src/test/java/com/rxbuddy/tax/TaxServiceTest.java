package com.rxbuddy.tax;

import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.tax.dto.TaxConfigRequest;
import com.rxbuddy.tax.dto.TaxConfigResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tax Service Tests")
class TaxServiceTest {

    @Mock private TaxConfigurationRepository taxConfigurationRepository;

    @InjectMocks
    private TaxService taxService;

    private static final Long TENANT_ID = 1L;

    @Test
    @DisplayName("Should return all active tax configs for tenant")
    void shouldReturnAllActiveTaxConfigs() {
        TaxConfiguration config1 = TaxConfiguration.builder()
                .name("GST 5%").percentage(new BigDecimal("5")).isActive(true).build();
        config1.setId(1L);
        config1.setTenantId(TENANT_ID);

        TaxConfiguration config2 = TaxConfiguration.builder()
                .name("GST 18%").percentage(new BigDecimal("18")).isActive(true).build();
        config2.setId(2L);
        config2.setTenantId(TENANT_ID);

        when(taxConfigurationRepository.findByTenantIdAndIsActiveTrueOrderByPercentageAsc(TENANT_ID))
                .thenReturn(List.of(config1, config2));

        List<TaxConfigResponse> result = taxService.getAll(TENANT_ID);

        assertEquals(2, result.size());
        assertEquals("GST 5%", result.get(0).getName());
    }

    @Test
    @DisplayName("Should create tax config and unset previous default")
    void shouldCreateTaxConfigAndUnsetDefault() {
        TaxConfiguration existingDefault = TaxConfiguration.builder()
                .name("Old Default").isDefault(true).build();
        existingDefault.setId(1L);

        when(taxConfigurationRepository.findByTenantIdAndIsDefaultTrue(TENANT_ID))
                .thenReturn(Optional.of(existingDefault));
        when(taxConfigurationRepository.save(any(TaxConfiguration.class)))
                .thenAnswer(inv -> {
                    TaxConfiguration config = inv.getArgument(0);
                    if (config.getId() == null) config.setId(2L);
                    return config;
                });

        TaxConfigRequest request = new TaxConfigRequest();
        request.setName("GST 12%");
        request.setPercentage(new BigDecimal("12"));
        request.setIsDefault(true);

        TaxConfigResponse result = taxService.create(request, TENANT_ID);

        assertNotNull(result);
        verify(taxConfigurationRepository, times(2)).save(any()); // once for old default, once for new
    }

    @Test
    @DisplayName("Should soft-delete tax config")
    void shouldSoftDeleteTaxConfig() {
        TaxConfiguration config = TaxConfiguration.builder()
                .name("GST 28%").isActive(true).build();
        config.setId(1L);
        config.setTenantId(TENANT_ID);

        when(taxConfigurationRepository.findByIdAndTenantId(1L, TENANT_ID))
                .thenReturn(Optional.of(config));
        when(taxConfigurationRepository.save(any())).thenReturn(config);

        taxService.delete(1L, TENANT_ID);

        assertFalse(config.getIsActive());
        verify(taxConfigurationRepository).save(config);
    }

    @Test
    @DisplayName("Should throw when deleting non-existent tax config")
    void shouldThrowWhenDeletingNonExistent() {
        when(taxConfigurationRepository.findByIdAndTenantId(999L, TENANT_ID))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                taxService.delete(999L, TENANT_ID));
    }
}
