package com.safescan.backend.repository.manual;

import com.safescan.backend.entity.manual.ManualReceiver;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ManualReceiverRepository extends JpaRepository<ManualReceiver, Long> {

    @Query("""
            SELECT mr FROM ManualReceiver mr
            WHERE LOWER(COALESCE(mr.upiId, '')) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(COALESCE(mr.upiName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
               OR COALESCE(mr.phoneNumber, '') LIKE CONCAT('%', :query, '%')
            ORDER BY
               CASE WHEN LOWER(mr.upiId) = LOWER(:query) THEN 0
                    WHEN LOWER(mr.upiId) LIKE LOWER(CONCAT(:query, '%')) THEN 1
                    ELSE 2 END,
               mr.id DESC
            """)
    Page<ManualReceiver> searchByQuery(@Param("query") String query, Pageable pageable);
}
