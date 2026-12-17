package com.safescan.backend.service;

import com.safescan.backend.config.AppProperties;
import com.safescan.backend.dto.auth.*;
import com.safescan.backend.entity.OtpVerification;
import com.safescan.backend.entity.RefreshToken;
import com.safescan.backend.entity.User;
import com.safescan.backend.enums.ActivityType;
import com.safescan.backend.enums.NotificationType;
import com.safescan.backend.enums.OtpChannel;
import com.safescan.backend.enums.OtpPurpose;
import com.safescan.backend.exception.*;
import com.safescan.backend.integration.OtpProvider;
import com.safescan.backend.mapper.DtoMapper;
import com.safescan.backend.repository.OtpVerificationRepository;
import com.safescan.backend.repository.RefreshTokenRepository;
import com.safescan.backend.repository.UserRepository;
import com.safescan.backend.security.JwtService;
import com.safescan.backend.validation.UpiNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final OtpVerificationRepository otpRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final OtpProvider otpProvider;
    private final ActivityAndNotificationService activityService;
    private final AppProperties appProperties;
    private final DtoMapper mapper;

    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("PASSWORD_MISMATCH", "Password and confirm password do not match");
        }

        String normalizedEmail = UpiNormalizer.normalizeEmail(request.getEmail());
        String normalizedMobile = UpiNormalizer.normalizeMobile(request.getMobileNumber());

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("EMAIL_EXISTS", "An account with this email already exists");
        }
        if (userRepository.existsByMobileNumber(normalizedMobile)) {
            throw new ConflictException("MOBILE_EXISTS", "An account with this mobile number already exists");
        }

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .email(normalizedEmail)
                .mobileNumber(normalizedMobile)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .verified(false)
                .build();
        user = userRepository.save(user);

        issueOtp(user, OtpPurpose.REGISTRATION, OtpChannel.SMS);
        activityService.recordActivity(user, ActivityType.REGISTER, "Account registered", Map.of("email", user.getEmail()));

        return RegisterResponse.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .mobileNumber(user.getMobileNumber())
                .verificationRequired(true)
                .otpExpiresInMinutes(appProperties.getOtp().getExpirationMinutes())
                .build();
    }

    @Transactional
    public void verifyOtp(VerifyOtpRequest request) {
        User user = findByIdentifier(request.getIdentifier());
        OtpPurpose purpose = request.getPurpose() != null ? request.getPurpose() : OtpPurpose.REGISTRATION;

        OtpVerification otpEntity = validateAndConsumeOtp(user, purpose, request.getOtp());

        if (purpose == OtpPurpose.REGISTRATION && !user.isVerified()) {
            user.setVerified(true);
            userRepository.save(user);
            activityService.recordActivity(user, ActivityType.OTP_VERIFIED, "Account verified via OTP", null);
            activityService.createNotification(
                    user,
                    "Welcome to SafeScan",
                    "Your SafeScan account is verified. Always review receiver risk details before making UPI payments.",
                    NotificationType.ACCOUNT_UPDATE,
                    null
            );
        } else {
            activityService.recordActivity(user, ActivityType.OTP_VERIFIED,
                    "OTP verified for " + otpEntity.getPurpose(), null);
        }
    }

    @Transactional
    public void resendOtp(ResendOtpRequest request) {
        User user = findByIdentifier(request.getIdentifier());
        OtpPurpose purpose = request.getPurpose() != null ? request.getPurpose() : OtpPurpose.REGISTRATION;

        if (purpose == OtpPurpose.REGISTRATION && user.isVerified()) {
            throw new BadRequestException("ALREADY_VERIFIED", "Account is already verified");
        }

        otpRepository.findTopByUserIdAndPurposeOrderByCreatedAtDesc(user.getId(), purpose)
                .ifPresent(latest -> {
                    long cooldown = appProperties.getOtp().getResendCooldownSeconds();
                    long elapsed = Duration.between(latest.getLastSentAt(), Instant.now()).getSeconds();
                    if (elapsed < cooldown) {
                        throw new TooManyRequestsException("Please wait " + (cooldown - elapsed) + " seconds before requesting another OTP");
                    }
                });

        OtpChannel preferredChannel = request.getIdentifier().contains("@") ? OtpChannel.EMAIL : OtpChannel.SMS;
        issueOtp(user, purpose, preferredChannel);
    }

    @Transactional
    public AuthTokenResponse login(LoginRequest request) {
        User user = findByIdentifier(request.getIdentifier());

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email/mobile or password");
        }

        if (!user.isVerified()) {
            throw new UnauthorizedException("ACCOUNT_NOT_VERIFIED", "Please verify your account with OTP before logging in");
        }

        UUID familyId = UUID.randomUUID();
        AuthTokenResponse response = issueTokenPair(user, familyId, request.getDeviceInfo());

        activityService.recordActivity(user, ActivityType.LOGIN, "User logged in",
                request.getDeviceInfo() != null ? Map.of("device", request.getDeviceInfo()) : null);
        activityService.createNotification(
                user,
                "New Login Detected",
                "Your SafeScan account was signed in.",
                NotificationType.SECURITY_ALERT,
                null
        );

        return response;
    }

    @Transactional
    public AuthTokenResponse refresh(RefreshTokenRequest request) {
        String tokenHash = jwtService.hashToken(request.getRefreshToken().trim());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("INVALID_REFRESH_TOKEN", "Invalid refresh token"));

        if (existing.isRevoked()) {
            // Reuse detection: revoke entire token family
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), Instant.now());
            throw new UnauthorizedException("TOKEN_REUSED", "Refresh token has been revoked. Please log in again.");
        }

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            existing.setRevoked(true);
            existing.setRevokedAt(Instant.now());
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("REFRESH_TOKEN_EXPIRED", "Refresh token has expired. Please log in again.");
        }

        User user = existing.getUser();
        if (!user.isVerified()) {
            throw new UnauthorizedException("ACCOUNT_NOT_VERIFIED", "Account is not verified");
        }

        String newRawRefresh = jwtService.generateOpaqueRefreshToken();
        String newRefreshHash = jwtService.hashToken(newRawRefresh);

        existing.setRevoked(true);
        existing.setRevokedAt(Instant.now());
        existing.setReplacedByTokenHash(newRefreshHash);
        refreshTokenRepository.save(existing);

        RefreshToken replacement = RefreshToken.builder()
                .user(user)
                .tokenHash(newRefreshHash)
                .familyId(existing.getFamilyId())
                .expiresAt(Instant.now().plusMillis(appProperties.getSecurity().getJwt().getRefreshExpirationMs()))
                .deviceInfo(request.getDeviceInfo())
                .build();
        refreshTokenRepository.save(replacement);

        String accessToken = jwtService.generateAccessToken(user);
        return AuthTokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(newRawRefresh)
                .tokenType("Bearer")
                .expiresInSeconds(appProperties.getSecurity().getJwt().getAccessExpirationMs() / 1000)
                .user(mapper.toUserProfile(user))
                .build();
    }

    @Transactional
    public void logout(UUID currentUserId, LogoutRequest request) {
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (request != null && request.getRefreshToken() != null && !request.getRefreshToken().isBlank()) {
            String hash = jwtService.hashToken(request.getRefreshToken().trim());
            refreshTokenRepository.findByTokenHash(hash).ifPresent(rt -> {
                if (rt.getUser().getId().equals(currentUserId)) {
                    refreshTokenRepository.revokeFamily(rt.getFamilyId(), Instant.now());
                }
            });
        } else {
            refreshTokenRepository.revokeAllForUser(currentUserId, Instant.now());
        }

        activityService.recordActivity(user, ActivityType.LOGOUT, "User logged out", null);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        User user = findByIdentifier(request.getIdentifier());

        otpRepository.findTopByUserIdAndPurposeOrderByCreatedAtDesc(user.getId(), OtpPurpose.PASSWORD_RESET)
                .ifPresent(latest -> {
                    long cooldown = appProperties.getOtp().getResendCooldownSeconds();
                    long elapsed = Duration.between(latest.getLastSentAt(), Instant.now()).getSeconds();
                    if (elapsed < cooldown) {
                        throw new TooManyRequestsException("Please wait " + (cooldown - elapsed) + " seconds before requesting another OTP");
                    }
                });

        OtpChannel preferredChannel = request.getIdentifier().contains("@") ? OtpChannel.EMAIL : OtpChannel.SMS;
        issueOtp(user, OtpPurpose.PASSWORD_RESET, preferredChannel);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("PASSWORD_MISMATCH", "New password and confirm password do not match");
        }

        User user = findByIdentifier(request.getIdentifier());
        validateAndConsumeOtp(user, OtpPurpose.PASSWORD_RESET, request.getOtp());

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllForUser(user.getId(), Instant.now());

        activityService.recordActivity(user, ActivityType.PASSWORD_RESET, "Password reset via OTP", null);
        activityService.createNotification(
                user,
                "Password Reset Successful",
                "Your SafeScan password was reset. All previous sessions were signed out.",
                NotificationType.SECURITY_ALERT,
                null
        );
    }

    private AuthTokenResponse issueTokenPair(User user, UUID familyId, String deviceInfo) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = jwtService.generateOpaqueRefreshToken();
        String refreshHash = jwtService.hashToken(rawRefreshToken);

        RefreshToken tokenEntity = RefreshToken.builder()
                .user(user)
                .tokenHash(refreshHash)
                .familyId(familyId)
                .expiresAt(Instant.now().plusMillis(appProperties.getSecurity().getJwt().getRefreshExpirationMs()))
                .deviceInfo(deviceInfo)
                .build();
        refreshTokenRepository.save(tokenEntity);

        return AuthTokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(rawRefreshToken)
                .tokenType("Bearer")
                .expiresInSeconds(appProperties.getSecurity().getJwt().getAccessExpirationMs() / 1000)
                .user(mapper.toUserProfile(user))
                .build();
    }

    private void issueOtp(User user, OtpPurpose purpose, OtpChannel channel) {
        // Invalidate any prior unconsumed OTP for this user & purpose
        otpRepository.findTopByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(user.getId(), purpose)
                .ifPresent(prev -> {
                    prev.setConsumedAt(Instant.now());
                    otpRepository.save(prev);
                });

        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        Instant now = Instant.now();
        String target = channel == OtpChannel.EMAIL ? user.getEmail() : user.getMobileNumber();

        OtpVerification otp = OtpVerification.builder()
                .user(user)
                .purpose(purpose)
                .channel(channel)
                .target(target)
                .otpHash(passwordEncoder.encode(code))
                .expiresAt(now.plus(appProperties.getOtp().getExpirationMinutes(), ChronoUnit.MINUTES))
                .attempts(0)
                .maxAttempts(appProperties.getOtp().getMaxAttempts())
                .lastSentAt(now)
                .build();
        otpRepository.save(otp);

        otpProvider.sendOtp(user, code, channel, purpose);
    }

    private OtpVerification validateAndConsumeOtp(User user, OtpPurpose purpose, String rawOtp) {
        OtpVerification otp = otpRepository
                .findTopByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(user.getId(), purpose)
                .orElseThrow(() -> new BadRequestException("OTP_NOT_FOUND", "No active OTP found. Please request a new one."));

        if (otp.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("OTP_EXPIRED", "OTP has expired. Please request a new one.");
        }

        if (otp.getAttempts() >= otp.getMaxAttempts()) {
            throw new TooManyRequestsException("Maximum OTP verification attempts exceeded. Please request a new OTP.");
        }

        otp.setAttempts(otp.getAttempts() + 1);
        if (!passwordEncoder.matches(rawOtp.trim(), otp.getOtpHash())) {
            otpRepository.save(otp);
            throw new BadRequestException("INVALID_OTP", "Invalid OTP code");
        }

        otp.setConsumedAt(Instant.now());
        return otpRepository.save(otp);
    }

    private User findByIdentifier(String rawIdentifier) {
        String identifier = rawIdentifier.trim();
        if (identifier.contains("@")) {
            return userRepository.findByEmailIgnoreCase(UpiNormalizer.normalizeEmail(identifier))
                    .orElseThrow(() -> new UnauthorizedException("INVALID_CREDENTIALS", "Account not found"));
        }
        String mobile = UpiNormalizer.normalizeMobile(identifier);
        return userRepository.findByMobileNumber(mobile)
                .orElseThrow(() -> new UnauthorizedException("INVALID_CREDENTIALS", "Account not found"));
    }
}
