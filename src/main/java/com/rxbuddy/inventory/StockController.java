package com.rxbuddy.inventory;

import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.security.StoreContext;
import com.rxbuddy.common.security.UserPrincipal;
import com.rxbuddy.inventory.dto.StockAdjustmentRequest;
import com.rxbuddy.inventory.dto.StockMovementResponse;
import com.rxbuddy.inventory.dto.StockResponse;
import com.rxbuddy.platform.plan.FeatureCode;
import com.rxbuddy.platform.plan.RequiresFeature;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/stock")
@RequiredArgsConstructor
@RequiresFeature(FeatureCode.INVENTORY)
public class StockController {

    private final StockService stockService;

    @GetMapping
    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    public ResponseEntity<ApiResponse<List<StockResponse>>> getAllStock(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long storeId) {
        // Admin can optionally filter by store; for non-admin, store filter is automatic via Hibernate
        if (storeId != null && principal.hasPermission("STOCK_VIEW_ALL_STORES")) {
            StoreContext.setStoreId(storeId);
            StoreContext.setRoleCode("PHARMACIST");
        }
        List<StockResponse> stock = stockService.getStockByTenant(principal.getTenantId());
        if (storeId != null && principal.hasPermission("STOCK_VIEW_ALL_STORES")) {
            StoreContext.setStoreId(principal.getStoreId());
            StoreContext.setRoleCode(principal.getRoleCode());
        }
        return ResponseEntity.ok(ApiResponse.success(stock));
    }

    @GetMapping("/{productId}")
    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    public ResponseEntity<ApiResponse<StockResponse>> getStockByProduct(
            @PathVariable Long productId,
            @AuthenticationPrincipal UserPrincipal principal) {
        StockResponse stock = stockService.getStockByProduct(productId, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(stock));
    }

    @GetMapping("/movements")
    @PreAuthorize("hasAuthority('STOCK_MOVEMENT_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<StockMovementResponse>>> getMovements(
            @AuthenticationPrincipal UserPrincipal principal,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        PageResponse<StockMovementResponse> movements = stockService.getMovements(principal.getTenantId(), pageable);
        return ResponseEntity.ok(ApiResponse.success(movements));
    }

    @GetMapping("/movements/{productId}")
    @PreAuthorize("hasAuthority('STOCK_MOVEMENT_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<StockMovementResponse>>> getMovementsByProduct(
            @PathVariable Long productId,
            @AuthenticationPrincipal UserPrincipal principal,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        PageResponse<StockMovementResponse> movements = stockService.getMovementsByProduct(productId, principal.getTenantId(), pageable);
        return ResponseEntity.ok(ApiResponse.success(movements));
    }

    @PostMapping("/adjust")
    @PreAuthorize("hasAuthority('STOCK_UPDATE')")
    public ResponseEntity<ApiResponse<StockResponse>> adjustStock(
            @Valid @RequestBody StockAdjustmentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        StockResponse stock = stockService.adjustStock(request, principal.getTenantId(), principal.getId());
        return ResponseEntity.ok(ApiResponse.success("Stock adjusted", stock));
    }
}
