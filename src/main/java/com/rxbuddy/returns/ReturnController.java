package com.rxbuddy.returns;

import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.security.UserPrincipal;
import com.rxbuddy.platform.plan.FeatureCode;
import com.rxbuddy.platform.plan.RequiresFeature;
import com.rxbuddy.returns.dto.CreditDebitNoteResponse;
import com.rxbuddy.returns.dto.ReturnRequest;
import com.rxbuddy.returns.dto.ReturnResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/returns")
@RequiredArgsConstructor
@RequiresFeature(FeatureCode.RETURNS)
public class ReturnController {

    private final ReturnService returnService;

    @GetMapping
    @PreAuthorize("hasAuthority('RETURN_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<ReturnResponse>>> getReturns(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        Long tenantId = principal.getTenantId();
        PageResponse<ReturnResponse> result;

        if (status != null && !status.isBlank()) {
            result = returnService.getReturnsByStatus(tenantId, status, pageable);
        } else {
            result = returnService.getReturns(tenantId, pageable);
        }

        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('RETURN_VIEW')")
    public ResponseEntity<ApiResponse<ReturnResponse>> getReturnById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        ReturnResponse response = returnService.getReturnById(id, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('RETURN_CREATE')")
    public ResponseEntity<ApiResponse<ReturnResponse>> createReturn(
            @Valid @RequestBody ReturnRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ReturnResponse response = returnService.createReturn(
                request, principal.getTenantId(), principal.getStoreId(), principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Return created", response));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('RETURN_APPROVE')")
    public ResponseEntity<ApiResponse<ReturnResponse>> approveReturn(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        ReturnResponse response = returnService.approveReturn(
                id, principal.getTenantId(), principal.getId());
        return ResponseEntity.ok(ApiResponse.success("Return approved", response));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('RETURN_APPROVE')")
    public ResponseEntity<ApiResponse<ReturnResponse>> rejectReturn(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        ReturnResponse response = returnService.rejectReturn(
                id, principal.getTenantId(), principal.getId());
        return ResponseEntity.ok(ApiResponse.success("Return rejected", response));
    }

    @GetMapping("/credit-notes")
    @PreAuthorize("hasAuthority('RETURN_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<CreditDebitNoteResponse>>> getCreditDebitNotes(
            @AuthenticationPrincipal UserPrincipal principal,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        PageResponse<CreditDebitNoteResponse> result = returnService.getCreditDebitNotes(
                principal.getTenantId(), pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
