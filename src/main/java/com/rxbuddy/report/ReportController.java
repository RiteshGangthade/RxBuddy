package com.rxbuddy.report;

import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.security.UserPrincipal;
import com.rxbuddy.platform.plan.FeatureCode;
import com.rxbuddy.platform.plan.RequiresFeature;
import com.rxbuddy.report.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final SalesReportService salesReportService;
    private final InventoryReportService inventoryReportService;
    private final GstReportService gstReportService;
    private final ProfitReportService profitReportService;
    private final AuditReportService auditReportService;

    @GetMapping("/sales")
    @RequiresFeature(FeatureCode.REPORTS_BASIC)
    @PreAuthorize("hasAuthority('REPORT_SALES')")
    public ResponseEntity<ApiResponse<SalesReportResponse>> getSalesReport(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        LocalDate[] range = resolveDefaultDateRange(startDate, endDate);
        SalesReportResponse report = salesReportService.getSalesReport(
                principal.getTenantId(), range[0], range[1]);
        return ResponseEntity.ok(ApiResponse.success(report));
    }

    @GetMapping("/inventory")
    @RequiresFeature(FeatureCode.REPORTS_BASIC)
    @PreAuthorize("hasAuthority('REPORT_INVENTORY')")
    public ResponseEntity<ApiResponse<InventoryReportResponse>> getInventoryReport(
            @AuthenticationPrincipal UserPrincipal principal) {

        InventoryReportResponse report = inventoryReportService.getInventoryReport(
                principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(report));
    }

    @GetMapping("/gst")
    @RequiresFeature(FeatureCode.REPORTS_ADVANCED)
    @PreAuthorize("hasAuthority('REPORT_GST')")
    public ResponseEntity<ApiResponse<GstReportResponse>> getGstReport(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        LocalDate[] range = resolveDefaultDateRange(startDate, endDate);
        GstReportResponse report = gstReportService.getGstReport(
                principal.getTenantId(), range[0], range[1]);
        return ResponseEntity.ok(ApiResponse.success(report));
    }

    @GetMapping("/profit")
    @RequiresFeature(FeatureCode.REPORTS_ADVANCED)
    @PreAuthorize("hasAuthority('REPORT_PROFIT')")
    public ResponseEntity<ApiResponse<ProfitReportResponse>> getProfitReport(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        LocalDate[] range = resolveDefaultDateRange(startDate, endDate);
        ProfitReportResponse report = profitReportService.getProfitReport(
                principal.getTenantId(), range[0], range[1]);
        return ResponseEntity.ok(ApiResponse.success(report));
    }

    @GetMapping("/audit")
    @RequiresFeature(FeatureCode.REPORTS_ADVANCED)
    @PreAuthorize("hasAuthority('REPORT_AUDIT')")
    public ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> getAuditLogs(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String entityType,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        PageResponse<AuditLogResponse> report = auditReportService.getAuditLogs(
                principal.getTenantId(), entityType, pageable);
        return ResponseEntity.ok(ApiResponse.success(report));
    }

    /**
     * Defaults to the current month if startDate or endDate is not provided.
     */
    private LocalDate[] resolveDefaultDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null) {
            startDate = LocalDate.now().withDayOfMonth(1);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }
        return new LocalDate[]{startDate, endDate};
    }
}
