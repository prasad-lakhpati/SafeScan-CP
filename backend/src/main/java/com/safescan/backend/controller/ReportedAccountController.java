package com.safescan.backend.controller;

import com.safescan.backend.dto.common.ApiResponse;
import com.safescan.backend.dto.common.PageResponse;
import com.safescan.backend.dto.report.CreateReportedAccountRequest;
import com.safescan.backend.dto.report.ReportedAccountResponse;
import com.safescan.backend.dto.report.UpdateReportedAccountRequest;
import com.safescan.backend.security.SecurityUtils;
import com.safescan.backend.service.ReportedAccountService;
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
@RequestMapping("/api/v1/reported-accounts")
@RequiredArgsConstructor
@Tag(name = "Personal Reported Accounts", description = "User-isolated personal saved reported accounts")
public class ReportedAccountController {

    private final ReportedAccountService reportedAccountService;

    @PostMapping
    @Operation(summary = "Save a receiver to the authenticated user's personal reported accounts list")
    public ResponseEntity<ApiResponse<ReportedAccountResponse>> create(
            @Valid @RequestBody CreateReportedAccountRequest request) {
        ReportedAccountResponse saved = reportedAccountService
                .saveReportedAccount(SecurityUtils.getCurrentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Account saved to personal list", saved));
    }

    @GetMapping
    @Operation(summary = "List or search personal saved reported accounts")
    public ResponseEntity<ApiResponse<PageResponse<ReportedAccountResponse>>> list(
            @RequestParam(value = "q", required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int clampedSize = Math.min(Math.max(size, 1), 100);
        return ResponseEntity.ok(ApiResponse.ok(
                reportedAccountService.listSavedAccounts(SecurityUtils.getCurrentUserId(), query, PageRequest.of(page, clampedSize))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a personal saved reported account by ID")
    public ResponseEntity<ApiResponse<ReportedAccountResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                reportedAccountService.getSavedAccount(SecurityUtils.getCurrentUserId(), id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update nickname or notes on a personal saved reported account")
    public ResponseEntity<ApiResponse<ReportedAccountResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateReportedAccountRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Saved account updated",
                reportedAccountService.updateSavedAccount(SecurityUtils.getCurrentUserId(), id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove a personal saved account (does not delete global reports)")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        reportedAccountService.deleteSavedAccount(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Saved account removed", null));
    }
}
