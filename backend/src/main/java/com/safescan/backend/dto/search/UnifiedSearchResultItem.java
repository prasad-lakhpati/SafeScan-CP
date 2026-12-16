package com.safescan.backend.dto.search;

import com.safescan.backend.enums.RiskStatus;
import lombok.Builder;
import lombok.Value;

import java.util.UUID;

@Value
@Builder
public class UnifiedSearchResultItem {
    String source; // "QR" or "MANUAL"
    String sourceRecordId; // UUID as String for QR, Long as String for MANUAL
    String upiId;
    String receiverName;
    String phoneNumber;
    long reportCount;
    RiskStatus riskLevel;
    String status; // e.g., "VERIFIED_MERCHANT", "PENDING", etc.
}
