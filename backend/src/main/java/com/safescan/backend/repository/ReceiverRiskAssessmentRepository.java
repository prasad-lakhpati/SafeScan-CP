package com.safescan.backend.repository;

import com.safescan.backend.entity.ReceiverRiskAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ReceiverRiskAssessmentRepository extends JpaRepository<ReceiverRiskAssessment, UUID> {
    Optional<ReceiverRiskAssessment> findTopByReceiverProfileIdOrderByAssessedAtDesc(UUID receiverProfileId);
}
