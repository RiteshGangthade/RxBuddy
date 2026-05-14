package com.rxbuddy.tax;

import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.common.security.UserPrincipal;
import com.rxbuddy.tax.dto.TaxConfigRequest;
import com.rxbuddy.tax.dto.TaxConfigResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/tax-config")
@RequiredArgsConstructor
public class TaxController {

    private final TaxService taxService;

    @GetMapping
    @PreAuthorize("hasAuthority('SETTINGS_TAX')")
    public ResponseEntity<ApiResponse<List<TaxConfigResponse>>> getAll(
            @AuthenticationPrincipal UserPrincipal principal) {
        List<TaxConfigResponse> configs = taxService.getAll(principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(configs));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SETTINGS_TAX')")
    public ResponseEntity<ApiResponse<TaxConfigResponse>> create(
            @Valid @RequestBody TaxConfigRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        TaxConfigResponse config = taxService.create(request, principal.getTenantId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tax configuration created", config));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SETTINGS_TAX')")
    public ResponseEntity<ApiResponse<TaxConfigResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody TaxConfigRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        TaxConfigResponse config = taxService.update(id, request, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success("Tax configuration updated", config));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('SETTINGS_TAX')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        taxService.delete(id, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success("Tax configuration deleted"));
    }
}
