package com.rxbuddy.configuration;

import com.rxbuddy.configuration.dto.ThemeRequest;
import com.rxbuddy.configuration.dto.ThemeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TenantThemeService {

    private final TenantThemeRepository themeRepository;

    public ThemeResponse getTheme(Long tenantId) {
        return themeRepository.findByTenantId(tenantId)
                .map(ThemeResponse::fromEntity)
                .orElse(getDefaultTheme());
    }

    @Transactional
    public ThemeResponse saveTheme(ThemeRequest request, Long tenantId) {
        TenantTheme theme = themeRepository.findByTenantId(tenantId)
                .orElse(TenantTheme.builder()
                        .tenantId(tenantId)
                        .build());

        theme.setLogoUrl(request.getLogoUrl());
        theme.setFaviconUrl(request.getFaviconUrl());
        theme.setStoreNameDisplay(request.getStoreNameDisplay());
        theme.setPrimaryColor(request.getPrimaryColor());
        theme.setSecondaryColor(request.getSecondaryColor());
        theme.setAccentColor(request.getAccentColor());
        theme.setReceiptHeader(request.getReceiptHeader());
        theme.setReceiptFooter(request.getReceiptFooter());

        theme = themeRepository.save(theme);
        return ThemeResponse.fromEntity(theme);
    }

    private ThemeResponse getDefaultTheme() {
        return ThemeResponse.builder()
                .primaryColor("#1976d2")
                .secondaryColor("#424242")
                .accentColor("#82b1ff")
                .build();
    }
}
