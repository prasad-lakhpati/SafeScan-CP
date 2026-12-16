package com.safescan.backend.dto.notification;

import com.safescan.backend.enums.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
    private UUID id;
    private String title;
    private String message;
    private NotificationType notificationType;
    private UUID relatedReceiverId;
    private boolean read;
    private Instant readAt;
    private Instant createdAt;
}
