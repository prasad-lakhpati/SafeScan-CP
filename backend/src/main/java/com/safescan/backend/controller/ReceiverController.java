package com.safescan.backend.controller;

import com.safescan.backend.dto.common.ApiResponse;
import com.safescan.backend.dto.common.PageResponse;
import com.safescan.backend.dto.receiver.ReceiverProfileResponse;
import com.safescan.backend.dto.receiver.ReportSummaryResponse;
import com.safescan.backend.dto.receiver.RiskAssessmentResponse;
import com.safescan.backend.security.SecurityUtils;
import com.safescan.backend.service.ReceiverService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/receivers")
@RequiredArgsConstructor
@Tag(name = "Receivers", description = "Manual UPI receiver search, risk assessment, and report summaries")
public class ReceiverController {

    private final ReceiverService receiverService;

    @GetMapping("/search")
    @Operation(summary = "Search receiver profiles by UPI ID or display name")
    public ResponseEntity<ApiResponse<PageResponse<ReceiverProfileResponse>>> search(
            @RequestParam("q") String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int clampedSize = Math.min(Math.max(size, 1), 100);
        return ResponseEntity.ok(ApiResponse.ok(
                receiverService.searchReceivers(SecurityUtils.getCurrentUserId(), query, PageRequest.of(page, clampedSize))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get receiver profile by ID")
    public ResponseEntity<ApiResponse<ReceiverProfileResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                receiverService.getById(SecurityUtils.getCurrentUserId(), id)));
    }

    @GetMapping("/upi/{upiId}")
    @Operation(summary = "Get receiver profile by normalized UPI ID")
    public ResponseEntity<ApiResponse<ReceiverProfileResponse>> getByUpiId(@PathVariable String upiId) {
        return ResponseEntity.ok(ApiResponse.ok(
                receiverService.getByUpiId(SecurityUtils.getCurrentUserId(), upiId)));
    }

    @GetMapping("/{id}/risk")
    @Operation(summary = "Retrieve or compute risk assessment for a receiver")
    public ResponseEntity<ApiResponse<RiskAssessmentResponse>> getRisk(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(receiverService.getOrAssessRisk(id)));
    }

    @GetMapping("/{id}/reports/summary")
    @Operation(summary = "Get aggregated global report summary for a receiver")
    public ResponseEntity<ApiResponse<ReportSummaryResponse>> getReportSummary(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(receiverService.getReportSummary(id)));
    }
}
