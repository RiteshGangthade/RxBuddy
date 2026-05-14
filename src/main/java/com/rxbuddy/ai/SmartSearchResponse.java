package com.rxbuddy.ai;

import com.rxbuddy.catalog.product.dto.ProductResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SmartSearchResponse {

    private String query;
    private List<String> keywords;
    private List<ProductResponse> results;
    private int totalResults;
    private String aiSuggestion;
    private boolean aiPowered;
}
