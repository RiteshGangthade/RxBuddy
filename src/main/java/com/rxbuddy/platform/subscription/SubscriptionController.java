package com.rxbuddy.platform.subscription;

import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.platform.subscription.dto.SubscriptionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/admin/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<SubscriptionResponse>>> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<SubscriptionResponse> result = subscriptionService.getAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(result)));
    }

    @GetMapping("/{tenantId}")
    public ResponseEntity<ApiResponse<SubscriptionResponse>> getByTenantId(@PathVariable Long tenantId) {
        SubscriptionResponse response = subscriptionService.getByTenantId(tenantId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{tenantId}/renew")
    public ResponseEntity<ApiResponse<SubscriptionResponse>> renew(
            @PathVariable Long tenantId,
            @RequestParam Long planId,
            @RequestParam(defaultValue = "12") int months) {
        SubscriptionResponse response = subscriptionService.renewSubscription(tenantId, planId, months);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Subscription renewed successfully", response));
    }
}
