package com.safescan.backend.entity;

import com.safescan.backend.enums.QrSource;
import com.safescan.backend.enums.RiskStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "scan_history", schema = "public")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScanHistory {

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

    @Column(name = "scanned_at", nullable = false, updatable = false)
    private Instant scannedAt;

    @Column(name = "amount", precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(name = "amount_from_qr", nullable = false)
    @Builder.Default
    private boolean amountFromQr = false;

    @Column(name = "currency", length = 10)
    @Builder.Default
    private String currency = "INR";

    @Column(name = "transaction_reference", length = 150)
    private String transactionReference;

    @Column(name = "merchant_code", length = 50)
    private String merchantCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "qr_source", nullable = false, length = 40)
    private QrSource qrSource;

    @Column(name = "raw_qr_payload", columnDefinition = "TEXT")
    private String rawQrPayload;

    @Enumerated(EnumType.STRING)
    @Column(name = "assessment_status", nullable = false, length = 40)
    private RiskStatus assessmentStatus;

    @PrePersist
    void prePersist() {
        if (scannedAt == null) scannedAt = Instant.now();
    }
}
