package com.safescan.backend.controller;

import com.safescan.backend.dto.common.ApiResponse;
import com.safescan.backend.dto.search.UnifiedSearchResponse;
import com.safescan.backend.security.SecurityUtils;
import com.safescan.backend.service.UnifiedReceiverSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/unified-search")
@RequiredArgsConstructor
@Tag(name = "Unified Search", description = "Search across both Primary (QR) and Manual Neon databases")
public class UnifiedSearchController {

    private final UnifiedReceiverSearchService unifiedSearchService;

    @GetMapping
    @Operation(summary = "Search both databases for receivers matching query")
    public ResponseEntity<ApiResponse<UnifiedSearchResponse>> search(@RequestParam("q") String query) {
        return ResponseEntity.ok(ApiResponse.ok(
                unifiedSearchService.searchBothDatabases(SecurityUtils.getCurrentUserId(), query)));
    }
}
