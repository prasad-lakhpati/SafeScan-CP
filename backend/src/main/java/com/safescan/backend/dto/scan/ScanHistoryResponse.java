package com.safescan.backend.dto.scan;

import com.safescan.backend.enums.QrSource;
import com.safescan.backend.enums.RiskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScanHistoryResponse {
    private UUID id;
    private UUID receiverId;
    private String upiId;
    private String receiverName;
    private BigDecimal amount;
    private boolean amountFromQr;
    private String currency;
    private QrSource qrSource;
    private RiskStatus assessmentStatus;
    private Instant scannedAt;
}
