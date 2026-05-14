package com.rxbuddy.configuration;

import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.common.security.UserPrincipal;
import com.rxbuddy.configuration.dto.*;
import com.rxbuddy.platform.plan.FeatureCode;
import com.rxbuddy.platform.plan.RequiresFeature;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/config")
@RequiredArgsConstructor
public class ConfigurationController {

    private final TenantConfigService configService;
    private final TenantThemeService themeService;
    private final DiscountConfigurationService discountService;

    @GetMapping("/settings")
    @PreAuthorize("hasAuthority('SETTINGS_VIEW')")
    public ResponseEntity<ApiResponse<List<ConfigResponse>>> getConfigs(
            @AuthenticationPrincipal UserPrincipal principal) {
        List<ConfigResponse> configs = configService.getConfigs(principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(configs));
    }

    @GetMapping("/settings/{key}")
    @PreAuthorize("hasAuthority('SETTINGS_VIEW')")
    public ResponseEntity<ApiResponse<ConfigResponse>> getConfig(
            @PathVariable String key,
            @AuthenticationPrincipal UserPrincipal principal) {
        ConfigResponse config = configService.getConfig(principal.getTenantId(), key);
        return ResponseEntity.ok(ApiResponse.success(config));
    }

    @PostMapping("/settings")
    @PreAuthorize("hasAuthority('SETTINGS_UPDATE')")
    public ResponseEntity<ApiResponse<ConfigResponse>> saveConfig(
            @Valid @RequestBody ConfigRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ConfigResponse config = configService.saveConfig(request, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success("Configuration saved", config));
    }

    @PostMapping("/settings/batch")
    @PreAuthorize("hasAuthority('SETTINGS_UPDATE')")
    public ResponseEntity<ApiResponse<List<ConfigResponse>>> saveConfigs(
            @Valid @RequestBody List<ConfigRequest> requests,
            @AuthenticationPrincipal UserPrincipal principal) {
        List<ConfigResponse> configs = configService.saveConfigs(requests, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success("Configurations saved", configs));
    }

    @DeleteMapping("/settings/{key}")
    @PreAuthorize("hasAuthority('SETTINGS_UPDATE')")
    public ResponseEntity<ApiResponse<Void>> deleteConfig(
            @PathVariable String key,
            @AuthenticationPrincipal UserPrincipal principal) {
        configService.deleteConfig(principal.getTenantId(), key);
        return ResponseEntity.ok(ApiResponse.success("Configuration deleted"));
    }

    @GetMapping("/theme")
    @PreAuthorize("hasAuthority('SETTINGS_THEME')")
    @RequiresFeature(FeatureCode.WHITE_LABEL)
    public ResponseEntity<ApiResponse<ThemeResponse>> getTheme(
            @AuthenticationPrincipal UserPrincipal principal) {
        ThemeResponse theme = themeService.getTheme(principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(theme));
    }

    @PutMapping("/theme")
    @PreAuthorize("hasAuthority('SETTINGS_THEME')")
    @RequiresFeature(FeatureCode.WHITE_LABEL)
    public ResponseEntity<ApiResponse<ThemeResponse>> saveTheme(
            @Valid @RequestBody ThemeRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ThemeResponse theme = themeService.saveTheme(request, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success("Theme saved", theme));
    }

    // ── Discount Configuration ──

    @GetMapping("/discounts")
    @PreAuthorize("hasAuthority('SETTINGS_VIEW')")
    public ResponseEntity<ApiResponse<List<DiscountConfigResponse>>> getDiscounts(
            @AuthenticationPrincipal UserPrincipal principal) {
        List<DiscountConfigResponse> configs = discountService.getAll(principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(configs));
    }

    @PostMapping("/discounts")
    @PreAuthorize("hasAuthority('SETTINGS_UPDATE')")
    public ResponseEntity<ApiResponse<DiscountConfigResponse>> saveDiscount(
            @Valid @RequestBody DiscountConfigRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        DiscountConfigResponse config = discountService.save(request, principal.getTenantId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Discount configuration saved", config));
    }

    @DeleteMapping("/discounts/{id}")
    @PreAuthorize("hasAuthority('SETTINGS_UPDATE')")
    public ResponseEntity<ApiResponse<Void>> deleteDiscount(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        discountService.delete(id, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success("Discount configuration deleted"));
    }
}
