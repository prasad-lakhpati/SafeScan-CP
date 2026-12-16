package com.safescan.backend.entity;

import com.safescan.backend.enums.ReportCategory;
import com.safescan.backend.enums.ReportStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "receiver_reports", schema = "public")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReceiverReport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receiver_profile_id", nullable = false)
    private ReceiverProfile receiverProfile;

    @Enumerated(EnumType.STRING)
    @Column(name = "report_category", nullable = false, length = 50)
    private ReportCategory reportCategory;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "amount_involved", precision = 14, scale = 2)
    private BigDecimal amountInvolved;

    @Column(name = "incident_date")
    private LocalDate incidentDate;

    @Column(name = "evidence_reference", length = 500)
    private String evidenceReference;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 40)
    @Builder.Default
    private ReportStatus status = ReportStatus.SUBMITTED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
