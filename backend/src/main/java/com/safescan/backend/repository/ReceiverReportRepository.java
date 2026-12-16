package com.safescan.backend.repository;

import com.safescan.backend.entity.ReceiverReport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ReceiverReportRepository extends JpaRepository<ReceiverReport, UUID> {
    long countByReceiverProfileId(UUID receiverProfileId);

    @Query("SELECT COUNT(DISTINCT rr.user.id) FROM ReceiverReport rr WHERE rr.receiverProfile.id = :receiverProfileId")
    long countDistinctReportersByReceiverProfileId(@Param("receiverProfileId") UUID receiverProfileId);

    @Query("SELECT rr.reportCategory, COUNT(rr) FROM ReceiverReport rr WHERE rr.receiverProfile.id = :receiverProfileId GROUP BY rr.reportCategory")
    List<Object[]> countByCategoryForReceiver(@Param("receiverProfileId") UUID receiverProfileId);

    Page<ReceiverReport> findByReceiverProfileIdOrderByCreatedAtDesc(UUID receiverProfileId, Pageable pageable);
}
