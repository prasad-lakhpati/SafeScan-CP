package com.safescan.backend.repository;

import com.safescan.backend.entity.ScanHistory;
import com.safescan.backend.enums.RiskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface ScanHistoryRepository extends JpaRepository<ScanHistory, UUID> {

    @EntityGraph(attributePaths = {"receiverProfile"})
    Page<ScanHistory> findByUserIdOrderByScannedAtDesc(UUID userId, Pageable pageable);

    @EntityGraph(attributePaths = {"receiverProfile"})
    Optional<ScanHistory> findByIdAndUserId(UUID id, UUID userId);

    long countByUserId(UUID userId);

    long countByUserIdAndAssessmentStatusIn(UUID userId, Collection<RiskStatus> statuses);
}
