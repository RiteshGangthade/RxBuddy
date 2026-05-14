package com.rxbuddy.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rxbuddy.catalog.product.ProductRepository;
import com.rxbuddy.catalog.product.dto.ProductResponse;
import com.rxbuddy.common.config.AppProperties;
import com.rxbuddy.inventory.StockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmartSearchService {

    private final GeminiService geminiService;
    private final ProductRepository productRepository;
    private final StockRepository stockRepository;
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    /**
     * Takes a natural language query like "fever medicines" or "BP tablets for elderly"
     * and uses Gemini to extract search keywords, then searches products.
     */
    public SmartSearchResponse search(String naturalQuery, Long tenantId) {
        if (!appProperties.getAi().isEnabled()) {
            // Fallback: use the query directly for a regular search
            return fallbackSearch(naturalQuery, tenantId);
        }

        String prompt = buildSearchPrompt(naturalQuery);
        String aiResponse = geminiService.generateContent(prompt);

        if (aiResponse == null) {
            return fallbackSearch(naturalQuery, tenantId);
        }

        try {
            // Parse AI response to extract keywords
            List<String> keywords = parseKeywords(aiResponse);
            log.debug("AI extracted keywords for '{}': {}", naturalQuery, keywords);

            // Search products with each keyword and merge results
            List<ProductResponse> results = new ArrayList<>();
            for (String keyword : keywords) {
                var page = productRepository.search(tenantId, keyword.trim(), PageRequest.of(0, 20));
                page.getContent().forEach(p -> {
                    int stock = stockRepository.findByProductIdAndTenantId(p.getId(), tenantId)
                            .map(s -> s.getQuantity())
                            .orElse(0);
                    ProductResponse resp = ProductResponse.fromEntity(p, stock);
                    if (results.stream().noneMatch(r -> r.getId().equals(resp.getId()))) {
                        results.add(resp);
                    }
                });
            }

            // Also search with the original query
            var directPage = productRepository.search(tenantId, naturalQuery, PageRequest.of(0, 10));
            directPage.getContent().forEach(p -> {
                int stock = stockRepository.findByProductIdAndTenantId(p.getId(), tenantId)
                        .map(s -> s.getQuantity())
                        .orElse(0);
                ProductResponse resp = ProductResponse.fromEntity(p, stock);
                if (results.stream().noneMatch(r -> r.getId().equals(resp.getId()))) {
                    results.add(resp);
                }
            });

            // Extract AI suggestion/context
            String suggestion = extractSuggestion(aiResponse);

            return SmartSearchResponse.builder()
                    .query(naturalQuery)
                    .keywords(keywords)
                    .results(results)
                    .totalResults(results.size())
                    .aiSuggestion(suggestion)
                    .aiPowered(true)
                    .build();

        } catch (Exception e) {
            log.error("Smart search AI parsing failed, falling back: {}", e.getMessage());
            return fallbackSearch(naturalQuery, tenantId);
        }
    }

    private SmartSearchResponse fallbackSearch(String query, Long tenantId) {
        var page = productRepository.search(tenantId, query, PageRequest.of(0, 30));
        List<ProductResponse> results = page.getContent().stream()
                .map(p -> {
                    int stock = stockRepository.findByProductIdAndTenantId(p.getId(), tenantId)
                            .map(s -> s.getQuantity())
                            .orElse(0);
                    return ProductResponse.fromEntity(p, stock);
                })
                .collect(Collectors.toList());

        return SmartSearchResponse.builder()
                .query(query)
                .keywords(List.of(query))
                .results(results)
                .totalResults(results.size())
                .aiPowered(false)
                .build();
    }

    private String buildSearchPrompt(String query) {
        return """
                You are a pharmacy product search assistant for an Indian retail pharmacy.

                The user is searching for: "%s"

                Your task:
                1. Extract 2-5 relevant medical/pharmacy search keywords (generic drug names, brand names, or product categories)
                2. If the query mentions symptoms, map them to common medicines sold in Indian pharmacies
                3. Provide a brief one-line suggestion for the pharmacist

                Respond ONLY in this exact JSON format (no markdown, no backticks):
                {
                  "keywords": ["keyword1", "keyword2", "keyword3"],
                  "suggestion": "Brief helpful note for the pharmacist"
                }

                Examples:
                - "fever medicine" → {"keywords": ["paracetamol", "dolo", "crocin", "ibuprofen"], "suggestion": "Common antipyretics for fever. Check for allergies before dispensing."}
                - "BP tablets" → {"keywords": ["amlodipine", "telmisartan", "atenolol", "losartan"], "suggestion": "Anti-hypertensives. Verify patient's current prescription."}
                - "sugar patient" → {"keywords": ["metformin", "glimepiride", "insulin", "glucometer"], "suggestion": "Diabetes management products. Check patient's HbA1c levels."}
                """.formatted(query);
    }

    private List<String> parseKeywords(String aiResponse) {
        try {
            // Clean up response — remove markdown backticks if present
            String cleaned = aiResponse.trim();
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceAll("```json?\\s*", "").replaceAll("```", "").trim();
            }

            JsonNode root = objectMapper.readTree(cleaned);
            JsonNode keywordsNode = root.path("keywords");
            List<String> keywords = new ArrayList<>();
            if (keywordsNode.isArray()) {
                for (JsonNode kw : keywordsNode) {
                    keywords.add(kw.asText());
                }
            }
            return keywords.isEmpty() ? List.of(aiResponse.trim()) : keywords;
        } catch (Exception e) {
            // If JSON parsing fails, split the response by commas or newlines
            log.debug("Could not parse AI response as JSON, using raw text");
            return List.of(aiResponse.trim().split("[,\\n]+"));
        }
    }

    private String extractSuggestion(String aiResponse) {
        try {
            String cleaned = aiResponse.trim();
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceAll("```json?\\s*", "").replaceAll("```", "").trim();
            }
            JsonNode root = objectMapper.readTree(cleaned);
            return root.path("suggestion").asText(null);
        } catch (Exception e) {
            return null;
        }
    }
}
