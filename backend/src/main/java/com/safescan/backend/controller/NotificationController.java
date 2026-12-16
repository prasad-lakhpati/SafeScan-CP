package com.safescan.backend.controller;

import com.safescan.backend.dto.common.ApiResponse;
import com.safescan.backend.dto.common.PageResponse;
import com.safescan.backend.dto.notification.NotificationResponse;
import com.safescan.backend.security.SecurityUtils;
import com.safescan.backend.service.ActivityAndNotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "User security and report notifications")
public class NotificationController {

    private final ActivityAndNotificationService activityService;

    @GetMapping
    @Operation(summary = "List notifications for authenticated user")
    public ResponseEntity<ApiResponse<PageResponse<NotificationResponse>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int clampedSize = Math.min(Math.max(size, 1), 100);
        return ResponseEntity.ok(ApiResponse.ok(
                activityService.getNotifications(SecurityUtils.getCurrentUserId(), PageRequest.of(page, clampedSize))));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markRead(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read",
                activityService.markNotificationRead(SecurityUtils.getCurrentUserId(), id)));
    }
}
