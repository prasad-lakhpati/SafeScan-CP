package com.safescan.backend.service;

import com.safescan.backend.dto.common.PageResponse;
import com.safescan.backend.dto.notification.NotificationResponse;
import com.safescan.backend.dto.notification.UserActivityResponse;
import com.safescan.backend.entity.Notification;
import com.safescan.backend.entity.ReceiverProfile;
import com.safescan.backend.entity.User;
import com.safescan.backend.entity.UserActivity;
import com.safescan.backend.enums.ActivityType;
import com.safescan.backend.enums.NotificationType;
import com.safescan.backend.exception.ResourceNotFoundException;
import com.safescan.backend.mapper.DtoMapper;
import com.safescan.backend.repository.NotificationRepository;
import com.safescan.backend.repository.UserActivityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ActivityAndNotificationService {

    private final NotificationRepository notificationRepository;
    private final UserActivityRepository userActivityRepository;
    private final DtoMapper mapper;

    @Transactional
    public void recordActivity(User user, ActivityType type, String description, Map<String, Object> metadata) {
        UserActivity activity = UserActivity.builder()
                .user(user)
                .activityType(type)
                .description(description)
                .metadata(metadata)
                .build();
        userActivityRepository.save(activity);
    }

    @Transactional
    public void createNotification(User user,
                                   String title,
                                   String message,
                                   NotificationType type,
                                   ReceiverProfile relatedReceiver) {
        Notification notification = Notification.builder()
                .user(user)
                .title(title)
                .message(message)
                .notificationType(type)
                .relatedReceiver(relatedReceiver)
                .read(false)
                .build();
        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> getNotifications(UUID userId, Pageable pageable) {
        Page<NotificationResponse> page = notificationRepository
                .findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(mapper::toNotificationResponse);
        return PageResponse.from(page);
    }

    @Transactional
    public NotificationResponse markNotificationRead(UUID userId, UUID notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notificationRepository.save(notification);
        }
        return mapper.toNotificationResponse(notification);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserActivityResponse> getActivityHistory(UUID userId, Pageable pageable) {
        Page<UserActivityResponse> page = userActivityRepository
                .findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(mapper::toUserActivityResponse);
        return PageResponse.from(page);
    }
}
