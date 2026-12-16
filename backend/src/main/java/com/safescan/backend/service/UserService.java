package com.safescan.backend.service;

import com.safescan.backend.dto.user.ChangePasswordRequest;
import com.safescan.backend.dto.user.UpdateProfileRequest;
import com.safescan.backend.dto.user.UserProfileResponse;
import com.safescan.backend.entity.User;
import com.safescan.backend.enums.ActivityType;
import com.safescan.backend.enums.NotificationType;
import com.safescan.backend.exception.BadRequestException;
import com.safescan.backend.exception.ConflictException;
import com.safescan.backend.exception.ResourceNotFoundException;
import com.safescan.backend.mapper.DtoMapper;
import com.safescan.backend.repository.RefreshTokenRepository;
import com.safescan.backend.repository.UserRepository;
import com.safescan.backend.validation.UpiNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityAndNotificationService activityService;
    private final DtoMapper mapper;

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentUser(UUID userId) {
        User user = getUserEntity(userId);
        return mapper.toUserProfile(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = getUserEntity(userId);
        String normalizedMobile = UpiNormalizer.normalizeMobile(request.getMobileNumber());

        if (userRepository.existsByMobileNumberAndIdNot(normalizedMobile, userId)) {
            throw new ConflictException("MOBILE_EXISTS", "Mobile number is already in use by another account");
        }

        user.setFullName(request.getFullName().trim());
        user.setMobileNumber(normalizedMobile);
        user = userRepository.save(user);

        activityService.recordActivity(user, ActivityType.PROFILE_UPDATED, "Profile details updated", null);
        return mapper.toUserProfile(user);
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("PASSWORD_MISMATCH", "New password and confirm password do not match");
        }

        User user = getUserEntity(userId);
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("INVALID_PASSWORD", "Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllForUser(userId, Instant.now());

        activityService.recordActivity(user, ActivityType.PASSWORD_CHANGED, "Account password changed", null);
        activityService.createNotification(
                user,
                "Password Changed",
                "Your SafeScan account password was updated.",
                NotificationType.SECURITY_ALERT,
                null
        );
    }

    @Transactional(readOnly = true)
    public User getUserEntity(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
