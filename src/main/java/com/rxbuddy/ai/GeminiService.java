package com.rxbuddy.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rxbuddy.common.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class GeminiService {

    private static final String GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/";

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    /**
     * Sends a prompt to Gemini and returns the text response.
     * Returns null if AI is disabled or API key is not configured.
     */
    public String generateContent(String prompt) {
        if (!appProperties.getAi().isEnabled() || appProperties.getAi().getGeminiApiKey() == null
                || appProperties.getAi().getGeminiApiKey().isBlank()) {
            log.debug("AI is disabled or API key not configured");
            return null;
        }

        try {
            String model = appProperties.getAi().getGeminiModel();
            String url = GEMINI_BASE_URL + model + ":generateContent?key=" + appProperties.getAi().getGeminiApiKey();

            Map<String, Object> requestBody = Map.of(
                    "contents", List.of(
                            Map.of("parts", List.of(
                                    Map.of("text", prompt)
                            ))
                    ),
                    "generationConfig", Map.of(
                            "temperature", 0.3,
                            "maxOutputTokens", 1024,
                            "topP", 0.8
                    )
            );

            String responseJson = WebClient.create()
                    .post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(15))
                    .onErrorResume(ex -> {
                        log.error("Gemini API call failed: {}", ex.getMessage());
                        return Mono.empty();
                    })
                    .block();

            if (responseJson == null) return null;

            JsonNode root = objectMapper.readTree(responseJson);
            JsonNode candidates = root.path("candidates");
            if (candidates.isArray() && !candidates.isEmpty()) {
                return candidates.get(0)
                        .path("content")
                        .path("parts")
                        .get(0)
                        .path("text")
                        .asText();
            }

            return null;
        } catch (Exception e) {
            log.error("Error calling Gemini API: {}", e.getMessage(), e);
            return null;
        }
    }
}
