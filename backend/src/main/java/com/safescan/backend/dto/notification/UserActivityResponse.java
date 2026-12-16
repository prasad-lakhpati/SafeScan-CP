package com.safescan.backend.dto.notification;

import com.safescan.backend.enums.ActivityType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserActivityResponse {
    private UUID id;
    private ActivityType activityType;
    private String description;
    private Map<String, Object> metadata;
    private Instant createdAt;
}
