package com.safescan.backend.dto.search;

import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@Builder
public class UnifiedSearchResponse {
    String query;
    boolean complete; // True if both databases responded successfully
    List<UnifiedSearchResultItem> results;
}
