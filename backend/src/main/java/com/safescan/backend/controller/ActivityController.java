package com.safescan.backend.controller;

import com.safescan.backend.dto.common.ApiResponse;
import com.safescan.backend.dto.common.PageResponse;
import com.safescan.backend.dto.notification.UserActivityResponse;
import com.safescan.backend.security.SecurityUtils;
import com.safescan.backend.service.ActivityAndNotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/activity")
@RequiredArgsConstructor
@Tag(name = "Activity", description = "Authenticated user activity audit history")
public class ActivityController {

    private final ActivityAndNotificationService activityService;

    @GetMapping
    @Operation(summary = "Get paginated activity history for authenticated user")
    public ResponseEntity<ApiResponse<PageResponse<UserActivityResponse>>> getActivity(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int clampedSize = Math.min(Math.max(size, 1), 100);
        return ResponseEntity.ok(ApiResponse.ok(
                activityService.getActivityHistory(SecurityUtils.getCurrentUserId(), PageRequest.of(page, clampedSize))));
    }
}
