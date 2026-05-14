package com.rxbuddy.configuration.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ThemeRequest {

    private String logoUrl;
    private String faviconUrl;
    private String storeNameDisplay;
    private String primaryColor;
    private String secondaryColor;
    private String accentColor;
    private String receiptHeader;
    private String receiptFooter;
}
