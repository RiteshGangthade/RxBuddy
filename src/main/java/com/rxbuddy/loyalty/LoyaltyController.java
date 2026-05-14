package com.rxbuddy.loyalty;

import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.security.UserPrincipal;
import com.rxbuddy.loyalty.dto.*;
import com.rxbuddy.platform.plan.FeatureCode;
import com.rxbuddy.platform.plan.RequiresFeature;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/loyalty")
@RequiredArgsConstructor
@RequiresFeature(FeatureCode.LOYALTY)
public class LoyaltyController {

    private final LoyaltyService loyaltyService;

    @GetMapping("/wallet/{customerId}")
    @PreAuthorize("hasAuthority('LOYALTY_VIEW')")
    public ResponseEntity<ApiResponse<WalletResponse>> getWallet(
            @PathVariable Long customerId,
            @AuthenticationPrincipal UserPrincipal principal) {
        WalletResponse wallet = loyaltyService.getWallet(customerId, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(wallet));
    }

    @GetMapping("/wallet/{customerId}/transactions")
    @PreAuthorize("hasAuthority('LOYALTY_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<WalletTransactionResponse>>> getTransactions(
            @PathVariable Long customerId,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal UserPrincipal principal) {
        PageResponse<WalletTransactionResponse> transactions =
                loyaltyService.getTransactions(customerId, principal.getTenantId(), pageable);
        return ResponseEntity.ok(ApiResponse.success(transactions));
    }

    @PostMapping("/wallet/{customerId}/credit")
    @PreAuthorize("hasAuthority('LOYALTY_REDEEM')")
    public ResponseEntity<ApiResponse<WalletResponse>> manualCredit(
            @PathVariable Long customerId,
            @Valid @RequestBody ManualWalletRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        WalletResponse wallet = loyaltyService.manualCredit(
                customerId, principal.getTenantId(),
                request.getAmount(), request.getDescription(), principal.getId());
        return ResponseEntity.ok(ApiResponse.success("Points credited", wallet));
    }

    @PostMapping("/wallet/{customerId}/debit")
    @PreAuthorize("hasAuthority('LOYALTY_REDEEM')")
    public ResponseEntity<ApiResponse<WalletResponse>> manualDebit(
            @PathVariable Long customerId,
            @Valid @RequestBody ManualWalletRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        WalletResponse wallet = loyaltyService.manualDebit(
                customerId, principal.getTenantId(),
                request.getAmount(), request.getDescription(), principal.getId());
        return ResponseEntity.ok(ApiResponse.success("Points debited", wallet));
    }

    @GetMapping("/config")
    @PreAuthorize("hasAuthority('LOYALTY_VIEW')")
    public ResponseEntity<ApiResponse<List<LoyaltyConfigResponse>>> getConfigs(
            @AuthenticationPrincipal UserPrincipal principal) {
        List<LoyaltyConfigResponse> configs = loyaltyService.getConfigs(principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(configs));
    }

    @PostMapping("/config")
    @PreAuthorize("hasAuthority('LOYALTY_CONFIG')")
    public ResponseEntity<ApiResponse<LoyaltyConfigResponse>> saveConfig(
            @Valid @RequestBody LoyaltyConfigRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        LoyaltyConfigResponse config = loyaltyService.saveConfig(request, principal.getTenantId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Loyalty config saved", config));
    }

    @DeleteMapping("/config/{id}")
    @PreAuthorize("hasAuthority('LOYALTY_CONFIG')")
    public ResponseEntity<ApiResponse<Void>> deleteConfig(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        loyaltyService.deleteConfig(id, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success("Loyalty config deleted"));
    }
}
