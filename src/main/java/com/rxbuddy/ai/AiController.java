package com.rxbuddy.ai;

import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.common.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/ai")
@RequiredArgsConstructor
public class AiController {

    private final SmartSearchService smartSearchService;
    private final DashboardInsightsService dashboardInsightsService;

    /**
     * Smart product search using natural language.
     * Example: GET /api/v1/ai/search?q=fever medicine
     * Falls back to regular search if AI is disabled.
     */
    @GetMapping("/search")
    @PreAuthorize("hasAuthority('AI_SEARCH')")
    public ResponseEntity<ApiResponse<SmartSearchResponse>> smartSearch(
            @RequestParam("q") String query,
            @AuthenticationPrincipal UserPrincipal principal) {

        SmartSearchResponse response = smartSearchService.search(query, principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * AI-generated dashboard insights.
     * Automatically fetches sales + inventory data and generates insights via Gemini.
     * Cached for 5 minutes per tenant.
     */
    @GetMapping("/insights")
    @PreAuthorize("hasAuthority('AI_INSIGHTS')")
    public ResponseEntity<ApiResponse<DashboardInsightsResponse>> getDashboardInsights(
            @AuthenticationPrincipal UserPrincipal principal) {

        DashboardInsightsResponse response = dashboardInsightsService.getInsights(principal.getTenantId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
