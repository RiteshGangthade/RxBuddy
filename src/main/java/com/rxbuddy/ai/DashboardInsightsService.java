package com.rxbuddy.ai;

import com.rxbuddy.common.config.AppProperties;
import com.rxbuddy.report.InventoryReportService;
import com.rxbuddy.report.SalesReportService;
import com.rxbuddy.report.dto.InventoryReportResponse;
import com.rxbuddy.report.dto.SalesReportResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardInsightsService {

    private final GeminiService geminiService;
    private final SalesReportService salesReportService;
    private final InventoryReportService inventoryReportService;
    private final AppProperties appProperties;

    /**
     * Generates AI-powered business insights from current sales and inventory data.
     * Automatically fetches data from report services — no manual input needed.
     * Cached for 5 minutes to avoid excessive API calls.
     */
    @Cacheable(value = "dashboard", key = "#tenantId + '_insights'")
    public DashboardInsightsResponse getInsights(Long tenantId) {
        if (!appProperties.getAi().isEnabled()) {
            return DashboardInsightsResponse.builder()
                    .aiPowered(false)
                    .message("AI insights are not enabled. Set AI_ENABLED=true and provide GEMINI_API_KEY.")
                    .build();
        }

        try {
            // Automatically fetch data from existing report services
            LocalDate today = LocalDate.now();
            LocalDate weekAgo = today.minusDays(7);
            LocalDate monthStart = today.withDayOfMonth(1);

            SalesReportResponse todaySales = salesReportService.getSalesReport(tenantId, today, today);
            SalesReportResponse weekSales = salesReportService.getSalesReport(tenantId, weekAgo, today);
            SalesReportResponse monthSales = salesReportService.getSalesReport(tenantId, monthStart, today);
            InventoryReportResponse inventory = inventoryReportService.getInventoryReport(tenantId);

            // Build context for AI
            String dataContext = buildDataContext(todaySales, weekSales, monthSales, inventory);
            String prompt = buildInsightsPrompt(dataContext);

            String aiResponse = geminiService.generateContent(prompt);

            if (aiResponse == null) {
                return DashboardInsightsResponse.builder()
                        .aiPowered(false)
                        .message("Unable to generate insights at this time.")
                        .build();
            }

            return DashboardInsightsResponse.builder()
                    .insights(aiResponse)
                    .aiPowered(true)
                    .generatedAt(java.time.LocalDateTime.now())
                    .dataSummary(DashboardInsightsResponse.DataSummary.builder()
                            .todayBills(todaySales.getTotalBills())
                            .todaySales(todaySales.getTotalSales())
                            .weekBills(weekSales.getTotalBills())
                            .weekSales(weekSales.getTotalSales())
                            .monthBills(monthSales.getTotalBills())
                            .monthSales(monthSales.getTotalSales())
                            .lowStockCount(inventory.getLowStockCount())
                            .outOfStockCount(inventory.getOutOfStockCount())
                            .expiringIn30Days(inventory.getExpiringWithin30Days())
                            .totalProducts(inventory.getTotalProducts())
                            .build())
                    .build();

        } catch (Exception e) {
            log.error("Failed to generate dashboard insights: {}", e.getMessage(), e);
            return DashboardInsightsResponse.builder()
                    .aiPowered(false)
                    .message("Error generating insights: " + e.getMessage())
                    .build();
        }
    }

    private String buildDataContext(SalesReportResponse today, SalesReportResponse week,
                                    SalesReportResponse month, InventoryReportResponse inventory) {
        return String.format("""
                === TODAY'S SALES ===
                Bills: %d | Total Sales: ₹%s | Tax: ₹%s | Collected: ₹%s | Outstanding: ₹%s
                Average Bill Value: ₹%s

                === THIS WEEK (Last 7 Days) ===
                Bills: %d | Total Sales: ₹%s | Tax: ₹%s | Collected: ₹%s | Outstanding: ₹%s

                === THIS MONTH ===
                Bills: %d | Total Sales: ₹%s | Tax: ₹%s | Discount Given: ₹%s
                Collected: ₹%s | Outstanding: ₹%s

                === INVENTORY STATUS ===
                Total Products: %d | Stock Value: ₹%s
                Low Stock Items: %d | Out of Stock: %d
                Expiring in 30 days: %d | Expiring in 90 days: %d

                === LOW STOCK ITEMS ===
                %s

                === EXPIRING SOON ===
                %s
                """,
                today.getTotalBills(), today.getTotalSales(), today.getTotalTax(),
                today.getTotalCollected(), today.getTotalOutstanding(), today.getAverageBillValue(),
                week.getTotalBills(), week.getTotalSales(), week.getTotalTax(),
                week.getTotalCollected(), week.getTotalOutstanding(),
                month.getTotalBills(), month.getTotalSales(), month.getTotalTax(), month.getTotalDiscount(),
                month.getTotalCollected(), month.getTotalOutstanding(),
                inventory.getTotalProducts(), inventory.getTotalStockValue(),
                inventory.getLowStockCount(), inventory.getOutOfStockCount(),
                inventory.getExpiringWithin30Days(), inventory.getExpiringWithin90Days(),
                formatLowStockItems(inventory),
                formatExpiringItems(inventory)
        );
    }

    private String formatLowStockItems(InventoryReportResponse inventory) {
        if (inventory.getLowStockItems() == null || inventory.getLowStockItems().isEmpty()) {
            return "No low stock items.";
        }
        StringBuilder sb = new StringBuilder();
        inventory.getLowStockItems().stream().limit(10).forEach(item ->
                sb.append(String.format("- %s: %d units (reorder at %d)\n",
                        item.getProductName(), item.getCurrentStock(), item.getReorderLevel())));
        return sb.toString();
    }

    private String formatExpiringItems(InventoryReportResponse inventory) {
        if (inventory.getExpiringItems() == null || inventory.getExpiringItems().isEmpty()) {
            return "No items expiring soon.";
        }
        StringBuilder sb = new StringBuilder();
        inventory.getExpiringItems().stream().limit(10).forEach(item ->
                sb.append(String.format("- %s (Batch: %s): %d units, expires %s\n",
                        item.getProductName(), item.getBatchNumber(), item.getQuantity(), item.getExpiryDate())));
        return sb.toString();
    }

    private String buildInsightsPrompt(String dataContext) {
        return """
                You are a business intelligence assistant for an Indian retail pharmacy.
                Analyze the following real-time business data and provide actionable insights.

                %s

                Generate insights in this format (plain text, NOT markdown):

                BUSINESS SUMMARY:
                Write 2-3 sentences summarizing today's performance.

                KEY ALERTS:
                - List 2-4 important things the pharmacy owner should pay attention to right now
                - Focus on: stock issues, outstanding payments, expiring products, sales trends

                RECOMMENDATIONS:
                - Provide 2-3 specific, actionable recommendations based on the data
                - Include: reorder suggestions, pricing advice, collection reminders

                TREND:
                One sentence about how this week compares to the month overall.

                Keep it concise, practical, and in language a small pharmacy owner in India would understand.
                Use ₹ for currency. No jargon. Be specific with numbers.
                """.formatted(dataContext);
    }
}
