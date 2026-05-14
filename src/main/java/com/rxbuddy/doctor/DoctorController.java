package com.rxbuddy.doctor;

import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.security.UserPrincipal;
import com.rxbuddy.doctor.dto.CommissionPaymentRequest;
import com.rxbuddy.doctor.dto.CommissionResponse;
import com.rxbuddy.doctor.dto.DoctorRequest;
import com.rxbuddy.doctor.dto.DoctorResponse;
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
@RequestMapping("/v1/doctors")
@RequiredArgsConstructor
@RequiresFeature(FeatureCode.DOCTOR_COMMISSION)
public class DoctorController {

    private final DoctorService doctorService;

    @GetMapping
    @PreAuthorize("hasAuthority('DOCTOR_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<DoctorResponse>>> getAll(
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal UserPrincipal principal) {
        PageResponse<DoctorResponse> result = doctorService.getAll(principal.getTenantId(), pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('DOCTOR_VIEW')")
    public ResponseEntity<ApiResponse<List<DoctorResponse>>> getActive(
            @AuthenticationPrincipal UserPrincipal principal) {
        List<DoctorResponse> doctors = doctorService.getActive(principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(doctors));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('DOCTOR_VIEW')")
    public ResponseEntity<ApiResponse<DoctorResponse>> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        DoctorResponse doctor = doctorService.getById(id, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(doctor));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('DOCTOR_CREATE')")
    public ResponseEntity<ApiResponse<DoctorResponse>> create(
            @Valid @RequestBody DoctorRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        DoctorResponse doctor = doctorService.create(request, principal.getTenantId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Doctor created", doctor));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('DOCTOR_UPDATE')")
    public ResponseEntity<ApiResponse<DoctorResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody DoctorRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        DoctorResponse doctor = doctorService.update(id, request, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success("Doctor updated", doctor));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('DOCTOR_DELETE')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        doctorService.delete(id, principal.getTenantId(), principal.getId());
        return ResponseEntity.ok(ApiResponse.success("Doctor deleted"));
    }

    // --- Commission endpoints ---

    @GetMapping("/{id}/commissions")
    @PreAuthorize("hasAuthority('DOCTOR_COMMISSION_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<CommissionResponse>>> getCommissions(
            @PathVariable Long id,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal UserPrincipal principal) {
        PageResponse<CommissionResponse> result = doctorService
                .getCommissions(id, principal.getTenantId(), pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/commissions/pending")
    @PreAuthorize("hasAuthority('DOCTOR_COMMISSION_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<CommissionResponse>>> getPendingCommissions(
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal UserPrincipal principal) {
        PageResponse<CommissionResponse> result = doctorService
                .getPendingCommissions(principal.getTenantId(), pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping("/{id}/commissions/pay")
    @PreAuthorize("hasAuthority('DOCTOR_COMMISSION_PAY')")
    public ResponseEntity<ApiResponse<Void>> payCommission(
            @PathVariable Long id,
            @Valid @RequestBody CommissionPaymentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        doctorService.payCommission(id, request, principal.getTenantId(), principal.getId());
        return ResponseEntity.ok(ApiResponse.success("Commission payment recorded"));
    }
}
