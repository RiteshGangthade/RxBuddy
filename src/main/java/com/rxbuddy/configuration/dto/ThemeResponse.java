package com.rxbuddy.configuration.dto;

import com.rxbuddy.configuration.TenantTheme;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ThemeResponse {

    private Long id;
    private String logoUrl;
    private String faviconUrl;
    private String storeNameDisplay;
    private String primaryColor;
    private String secondaryColor;
    private String accentColor;
    private String receiptHeader;
    private String receiptFooter;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ThemeResponse fromEntity(TenantTheme theme) {
        return ThemeResponse.builder()
                .id(theme.getId())
                .logoUrl(theme.getLogoUrl())
                .faviconUrl(theme.getFaviconUrl())
                .storeNameDisplay(theme.getStoreNameDisplay())
                .primaryColor(theme.getPrimaryColor())
                .secondaryColor(theme.getSecondaryColor())
                .accentColor(theme.getAccentColor())
                .receiptHeader(theme.getReceiptHeader())
                .receiptFooter(theme.getReceiptFooter())
                .createdAt(theme.getCreatedAt())
                .updatedAt(theme.getUpdatedAt())
                .build();
    }
}
