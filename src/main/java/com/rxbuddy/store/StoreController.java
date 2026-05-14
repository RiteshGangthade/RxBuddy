package com.rxbuddy.store;

import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.common.security.UserPrincipal;
import com.rxbuddy.platform.plan.FeatureCode;
import com.rxbuddy.platform.plan.RequiresFeature;
import com.rxbuddy.store.dto.StoreRequest;
import com.rxbuddy.store.dto.StoreResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/stores")
@RequiredArgsConstructor
public class StoreController {

    private final StoreService storeService;

    @GetMapping
    @PreAuthorize("hasAuthority('STORE_VIEW')")
    public ResponseEntity<ApiResponse<List<StoreResponse>>> getStores(
            @AuthenticationPrincipal UserPrincipal principal) {
        List<StoreResponse> stores = storeService.getStores(principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(stores));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('STORE_VIEW')")
    public ResponseEntity<ApiResponse<StoreResponse>> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        StoreResponse store = storeService.getById(id, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(store));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('STORE_CREATE')")
    @RequiresFeature(FeatureCode.MULTI_STORE)
    public ResponseEntity<ApiResponse<StoreResponse>> create(
            @Valid @RequestBody StoreRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        StoreResponse store = storeService.create(request, principal.getTenantId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Store created", store));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('STORE_UPDATE')")
    public ResponseEntity<ApiResponse<StoreResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody StoreRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        StoreResponse store = storeService.update(id, request, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success("Store updated", store));
    }

    @PatchMapping("/{id}/toggle-active")
    @PreAuthorize("hasAuthority('STORE_UPDATE')")
    public ResponseEntity<ApiResponse<StoreResponse>> toggleActive(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        StoreResponse store = storeService.toggleActive(id, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success("Store status updated", store));
    }
}
