package com.rxbuddy.platform.dashboard;

import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.iam.user.UserRepository;
import com.rxbuddy.platform.subscription.SubscriptionRepository;
import com.rxbuddy.platform.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@RestController
@RequestMapping("/v1/admin/dashboard")
@RequiredArgsConstructor
public class PlatformDashboardController {

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboard() {
        // Execute all DB queries in parallel using CompletableFuture
        CompletableFuture<Long> totalTenantsFuture = CompletableFuture.supplyAsync(tenantRepository::count);
        CompletableFuture<Long> activeTenantsFuture = CompletableFuture.supplyAsync(tenantRepository::countActive);
        CompletableFuture<Long> totalUsersFuture = CompletableFuture.supplyAsync(userRepository::count);
        CompletableFuture<Long> activeSubsFuture = CompletableFuture.supplyAsync(subscriptionRepository::countActiveSubscriptions);

        // Wait for all to complete
        CompletableFuture.allOf(totalTenantsFuture, activeTenantsFuture, totalUsersFuture, activeSubsFuture).join();

        Map<String, Object> dashboard = new HashMap<>();
        dashboard.put("totalTenants", totalTenantsFuture.join());
        dashboard.put("activeTenants", activeTenantsFuture.join());
        dashboard.put("totalUsers", totalUsersFuture.join());
        dashboard.put("activeSubscriptions", activeSubsFuture.join());

        return ResponseEntity.ok(ApiResponse.success(dashboard));
    }
}
