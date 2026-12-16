package com.safescan.backend.controller;

import com.safescan.backend.dto.common.ApiResponse;
import com.safescan.backend.dto.common.PageResponse;
import com.safescan.backend.dto.scan.PaymentDetailsResponse;
import com.safescan.backend.dto.scan.QrScanRequest;
import com.safescan.backend.dto.scan.ScanHistoryResponse;
import com.safescan.backend.security.SecurityUtils;
import com.safescan.backend.service.ScanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/scans")
@RequiredArgsConstructor
@Tag(name = "Scans", description = "UPI QR scanning, validation, and scan history")
public class ScanController {

    private final ScanService scanService;

    @PostMapping("/qr")
    @Operation(summary = "Validate UPI QR payload, look up receiver, assess risk, and record scan")
    public ResponseEntity<ApiResponse<PaymentDetailsResponse>> scanQr(@Valid @RequestBody QrScanRequest request) {
        PaymentDetailsResponse response = scanService.processQrScan(SecurityUtils.getCurrentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("QR scanned and assessed", response));
    }

    @GetMapping("/history")
    @Operation(summary = "Get paginated scan history for authenticated user")
    public ResponseEntity<ApiResponse<PageResponse<ScanHistoryResponse>>> getHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int clampedSize = Math.min(Math.max(size, 1), 100);
        return ResponseEntity.ok(ApiResponse.ok(
                scanService.getScanHistory(SecurityUtils.getCurrentUserId(), PageRequest.of(page, clampedSize))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get details for a specific scan record owned by authenticated user")
    public ResponseEntity<ApiResponse<PaymentDetailsResponse>> getScanById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                scanService.getScanDetails(SecurityUtils.getCurrentUserId(), id)));
    }
}
