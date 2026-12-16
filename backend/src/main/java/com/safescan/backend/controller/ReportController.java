package com.safescan.backend.controller;

import com.safescan.backend.dto.common.ApiResponse;
import com.safescan.backend.dto.report.CreateReportRequest;
import com.safescan.backend.dto.report.ReportResponse;
import com.safescan.backend.security.SecurityUtils;
import com.safescan.backend.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Tag(name = "Global Reports", description = "Submit fraud and suspicious receiver reports")
public class ReportController {

    private final ReportService reportService;

    @PostMapping
    @Operation(summary = "Submit a global report against a suspicious UPI receiver")
    public ResponseEntity<ApiResponse<ReportResponse>> submitReport(@Valid @RequestBody CreateReportRequest request) {
        ReportResponse response = reportService.submitReport(SecurityUtils.getCurrentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Report submitted successfully", response));
    }
}
