package com.safescan.backend.repository;

import com.safescan.backend.entity.UserReportedAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserReportedAccountRepository extends JpaRepository<UserReportedAccount, UUID> {

    @EntityGraph(attributePaths = {"receiverProfile"})
    Page<UserReportedAccount> findByUserIdOrderBySavedAtDesc(UUID userId, Pageable pageable);

    @EntityGraph(attributePaths = {"receiverProfile"})
    @Query("""
            SELECT ura FROM UserReportedAccount ura
            JOIN ura.receiverProfile rp
            WHERE ura.user.id = :userId
              AND (
                   LOWER(rp.upiId) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(COALESCE(rp.displayName, '')) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(COALESCE(ura.nickname, '')) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(COALESCE(ura.notes, '')) LIKE LOWER(CONCAT('%', :q, '%'))
              )
            ORDER BY ura.savedAt DESC
            """)
    Page<UserReportedAccount> searchByUserIdAndQuery(@Param("userId") UUID userId, @Param("q") String q, Pageable pageable);

    @EntityGraph(attributePaths = {"receiverProfile"})
    Optional<UserReportedAccount> findByIdAndUserId(UUID id, UUID userId);

    Optional<UserReportedAccount> findByUserIdAndReceiverProfileId(UUID userId, UUID receiverProfileId);

    long countByUserId(UUID userId);
}
