package com.safescan.backend.repository;

import com.safescan.backend.entity.OtpVerification;
import com.safescan.backend.enums.OtpPurpose;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, UUID> {
    Optional<OtpVerification> findTopByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(
            UUID userId, OtpPurpose purpose);

    Optional<OtpVerification> findTopByUserIdAndPurposeOrderByCreatedAtDesc(
            UUID userId, OtpPurpose purpose);
}
