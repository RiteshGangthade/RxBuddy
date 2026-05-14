package com.rxbuddy.platform.plan;

import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.platform.plan.dto.FeatureResponse;
import com.rxbuddy.platform.plan.dto.PlanRequest;
import com.rxbuddy.platform.plan.dto.PlanResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/admin/plans")
@RequiredArgsConstructor
public class PlanController {

    private final PlanService planService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<PlanResponse>>> getAll() {
        List<PlanResponse> response = planService.getAll();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PlanResponse>> getById(@PathVariable Long id) {
        PlanResponse response = planService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PlanResponse>> create(@Valid @RequestBody PlanRequest request) {
        PlanResponse response = planService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Plan created successfully", response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<PlanResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody PlanRequest request) {
        PlanResponse response = planService.update(id, request);
        return ResponseEntity.ok(ApiResponse.success("Plan updated successfully", response));
    }

    @PatchMapping("/{id}/toggle-active")
    public ResponseEntity<ApiResponse<PlanResponse>> toggleActive(@PathVariable Long id) {
        PlanResponse response = planService.toggleActive(id);
        return ResponseEntity.ok(ApiResponse.success("Plan status updated", response));
    }

    @GetMapping("/features")
    public ResponseEntity<ApiResponse<List<FeatureResponse>>> getAllFeatures() {
        List<FeatureResponse> response = planService.getAllFeatures();
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
