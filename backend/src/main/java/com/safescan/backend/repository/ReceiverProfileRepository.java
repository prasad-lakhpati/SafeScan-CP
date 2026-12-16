package com.safescan.backend.repository;

import com.safescan.backend.entity.ReceiverProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ReceiverProfileRepository extends JpaRepository<ReceiverProfile, UUID> {
    Optional<ReceiverProfile> findByUpiIdIgnoreCase(String upiId);

    @Query("""
            SELECT rp FROM ReceiverProfile rp
            WHERE LOWER(rp.upiId) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(COALESCE(rp.displayName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
            ORDER BY
               CASE WHEN LOWER(rp.upiId) = LOWER(:query) THEN 0
                    WHEN LOWER(rp.upiId) LIKE LOWER(CONCAT(:query, '%')) THEN 1
                    ELSE 2 END,
               rp.updatedAt DESC
            """)
    Page<ReceiverProfile> searchByQuery(@Param("query") String query, Pageable pageable);

    @Query(value = """
            SELECT rp FROM ReceiverProfile rp
            WHERE LOWER(rp.upiId) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(COALESCE(rp.displayName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
               OR EXISTS (
                   SELECT 1 FROM UserReportedAccount ura
                   WHERE ura.receiverProfile.id = rp.id
                     AND ura.user.id = :userId
                     AND (
                          LOWER(COALESCE(ura.nickname, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                       OR LOWER(COALESCE(ura.notes, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                     )
               )
            ORDER BY
               CASE WHEN LOWER(rp.upiId) = LOWER(:query) THEN 0
                    WHEN LOWER(rp.upiId) LIKE LOWER(CONCAT(:query, '%')) THEN 1
                    ELSE 2 END,
               rp.updatedAt DESC
            """)
    Page<ReceiverProfile> searchSharedAndPersonalByQuery(@Param("userId") UUID userId, @Param("query") String query, Pageable pageable);
}
