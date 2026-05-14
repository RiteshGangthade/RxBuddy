package com.rxbuddy.billing;

import com.rxbuddy.billing.dto.BillRequest;
import com.rxbuddy.billing.dto.BillResponse;
import com.rxbuddy.billing.dto.TodaySummaryResponse;
import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.security.StoreContext;
import com.rxbuddy.common.security.UserPrincipal;
import com.rxbuddy.platform.plan.FeatureCode;
import com.rxbuddy.platform.plan.RequiresFeature;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/v1/bills")
@RequiredArgsConstructor
@RequiresFeature(FeatureCode.BILLING)
public class BillController {

    private final BillService billService;
    private final BillPdfService billPdfService;

    @GetMapping
    @PreAuthorize("hasAuthority('BILL_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<BillResponse>>> getBills(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Long storeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        Long tenantId = principal.getTenantId();

        // Admin can optionally filter by store; for non-admin, store filter is automatic via Hibernate
        if (storeId != null && principal.hasPermission("BILL_VIEW_ALL_STORES")) {
            StoreContext.setStoreId(storeId);
            StoreContext.setRoleCode("PHARMACIST"); // Temporarily enable store filter
        }

        PageResponse<BillResponse> result;

        if (status != null && !status.isBlank()) {
            result = billService.getBillsByStatus(tenantId, status, pageable);
        } else if (customerId != null) {
            result = billService.getBillsByCustomer(tenantId, customerId, pageable);
        } else if (startDate != null && endDate != null) {
            result = billService.getBillsByDateRange(tenantId, startDate, endDate, pageable);
        } else {
            result = billService.getAllBills(tenantId, pageable);
        }

        // Reset store context if we temporarily set it for Admin filtering
        if (storeId != null && principal.hasPermission("BILL_VIEW_ALL_STORES")) {
            StoreContext.setStoreId(principal.getStoreId());
            StoreContext.setRoleCode(principal.getRoleCode());
        }

        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/customer/{customerId}/recent")
    @PreAuthorize("hasAuthority('BILL_VIEW')")
    public ResponseEntity<ApiResponse<List<BillResponse>>> getRecentBillsByCustomer(
            @PathVariable Long customerId,
            @AuthenticationPrincipal UserPrincipal principal) {
        List<BillResponse> bills = billService.getRecentBillsByCustomer(
                principal.getTenantId(), customerId);
        return ResponseEntity.ok(ApiResponse.success(bills));
    }

    @GetMapping("/drafts")
    @PreAuthorize("hasAuthority('BILL_VIEW')")
    public ResponseEntity<ApiResponse<List<BillResponse>>> getDraftBills(
            @AuthenticationPrincipal UserPrincipal principal) {
        List<BillResponse> drafts = billService.getDraftBills(principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(drafts));
    }

    @GetMapping("/today-summary")
    @PreAuthorize("hasAuthority('BILL_VIEW')")
    public ResponseEntity<ApiResponse<TodaySummaryResponse>> getTodaySummary(
            @AuthenticationPrincipal UserPrincipal principal) {
        TodaySummaryResponse summary = billService.getTodaySummary(principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(summary));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('BILL_VIEW')")
    public ResponseEntity<ApiResponse<BillResponse>> getBillById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        BillResponse bill = billService.getBillById(id, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(bill));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('BILL_CREATE')")
    public ResponseEntity<ApiResponse<BillResponse>> createBill(
            @Valid @RequestBody BillRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        BillResponse bill = billService.createBill(request, principal.getTenantId(),
                principal.getStoreId(), principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Bill created", bill));
    }

    @PostMapping("/{id}/payments")
    @PreAuthorize("hasAuthority('BILL_PAYMENT')")
    public ResponseEntity<ApiResponse<BillResponse>> addPayment(
            @PathVariable Long id,
            @Valid @RequestBody BillRequest.PaymentRequest paymentRequest,
            @AuthenticationPrincipal UserPrincipal principal) {
        BillResponse bill = billService.addPayment(id, paymentRequest,
                principal.getTenantId(), principal.getId());
        return ResponseEntity.ok(ApiResponse.success("Payment added", bill));
    }

    @GetMapping("/{id}/receipt")
    @PreAuthorize("hasAuthority('BILL_VIEW')")
    public ResponseEntity<byte[]> getReceipt(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        byte[] receipt = billPdfService.generateReceipt(id, principal.getTenantId());
        return ResponseEntity.ok()
                .header("Content-Type", "text/plain; charset=UTF-8")
                .header("Content-Disposition", "inline; filename=receipt-" + id + ".txt")
                .body(receipt);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('BILL_CANCEL')")
    public ResponseEntity<ApiResponse<BillResponse>> cancelBill(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        BillResponse bill = billService.cancelBill(id, principal.getTenantId(),
                principal.getStoreId(), principal.getId());
        return ResponseEntity.ok(ApiResponse.success("Bill cancelled", bill));
    }
}
