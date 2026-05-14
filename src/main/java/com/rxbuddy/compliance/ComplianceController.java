package com.rxbuddy.compliance;

import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.security.UserPrincipal;
import com.rxbuddy.compliance.dto.ConsentRequest;
import com.rxbuddy.compliance.dto.ConsentResponse;
import com.rxbuddy.compliance.dto.DataExportResponse;
import com.rxbuddy.platform.plan.FeatureCode;
import com.rxbuddy.platform.plan.RequiresFeature;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/compliance")
@RequiredArgsConstructor
public class ComplianceController {

    private final ConsentService consentService;
    private final DataPortabilityService dataPortabilityService;

    @PostMapping("/consent")
    @PreAuthorize("hasAuthority('SETTINGS_UPDATE')")
    public ResponseEntity<ApiResponse<ConsentResponse>> recordConsent(
            @Valid @RequestBody ConsentRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest) {

        String ipAddress = httpRequest.getRemoteAddr();
        ConsentResponse response = consentService.recordConsent(request, principal.getTenantId(), ipAddress);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Consent recorded", response));
    }

    @DeleteMapping("/consent")
    @PreAuthorize("hasAuthority('SETTINGS_UPDATE')")
    public ResponseEntity<ApiResponse<ConsentResponse>> withdrawConsent(
            @RequestParam String dataSubjectType,
            @RequestParam Long dataSubjectId,
            @RequestParam String purpose,
            @AuthenticationPrincipal UserPrincipal principal) {

        ConsentResponse response = consentService.withdrawConsent(
                principal.getTenantId(), dataSubjectType, dataSubjectId, purpose);
        return ResponseEntity.ok(ApiResponse.success("Consent withdrawn", response));
    }

    @GetMapping("/consent")
    @PreAuthorize("hasAuthority('SETTINGS_VIEW')")
    public ResponseEntity<ApiResponse<List<ConsentResponse>>> getConsents(
            @RequestParam String dataSubjectType,
            @RequestParam Long dataSubjectId,
            @AuthenticationPrincipal UserPrincipal principal) {

        List<ConsentResponse> consents = consentService.getConsents(
                principal.getTenantId(), dataSubjectType, dataSubjectId);
        return ResponseEntity.ok(ApiResponse.success(consents));
    }

    @GetMapping("/consents")
    @PreAuthorize("hasAuthority('SETTINGS_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<ConsentResponse>>> getAllConsents(
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal UserPrincipal principal) {

        PageResponse<ConsentResponse> result = consentService.getAllConsents(principal.getTenantId(), pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping("/export")
    @PreAuthorize("hasAuthority('SETTINGS_UPDATE')")
    @RequiresFeature(FeatureCode.DATA_EXPORT)
    public ResponseEntity<ApiResponse<DataExportResponse>> requestExport(
            @RequestParam String dataSubjectType,
            @RequestParam Long dataSubjectId,
            @AuthenticationPrincipal UserPrincipal principal) {

        DataExportResponse response = dataPortabilityService.requestExport(
                principal.getTenantId(), dataSubjectType, dataSubjectId, principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Data export requested", response));
    }

    @GetMapping("/exports")
    @PreAuthorize("hasAuthority('SETTINGS_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<DataExportResponse>>> getExportRequests(
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal UserPrincipal principal) {

        PageResponse<DataExportResponse> result = dataPortabilityService.getExportRequests(
                principal.getTenantId(), pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/exports/{id}/download")
    @PreAuthorize("hasAuthority('SETTINGS_VIEW')")
    public ResponseEntity<byte[]> downloadExport(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {

        byte[] data = dataPortabilityService.downloadExport(id, principal.getTenantId());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"data-export-" + id + ".json\"")
                .contentType(MediaType.APPLICATION_JSON)
                .body(data);
    }
}
