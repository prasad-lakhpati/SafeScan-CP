package com.safescan.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "receiver_features", schema = "public")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReceiverFeature {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receiver_profile_id", nullable = false, unique = true)
    private ReceiverProfile receiverProfile;

    @Column(name = "total_reports_count", nullable = false)
    @Builder.Default
    private int totalReportsCount = 0;

    @Column(name = "unique_reporters_count", nullable = false)
    @Builder.Default
    private int uniqueReportersCount = 0;

    @Column(name = "total_scans_count", nullable = false)
    @Builder.Default
    private int totalScansCount = 0;

    @Column(name = "total_reported_amount", nullable = false, precision = 14, scale = 2)
    @Builder.Default
    private BigDecimal totalReportedAmount = BigDecimal.ZERO;

    @Column(name = "high_severity_reports_count", nullable = false)
    @Builder.Default
    private int highSeverityReportsCount = 0;

    @Column(name = "last_reported_at")
    private Instant lastReportedAt;

    @Column(name = "last_scanned_at")
    private Instant lastScannedAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "feature_payload", columnDefinition = "jsonb")
    private Map<String, Object> featurePayload;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }
}
