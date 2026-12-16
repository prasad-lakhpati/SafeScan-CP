package com.safescan.backend.dto.report;

import com.safescan.backend.enums.ReportCategory;
import com.safescan.backend.enums.ReportStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportResponse {
    private UUID id;
    private UUID receiverId;
    private String upiId;
    private String receiverName;
    private ReportCategory reportCategory;
    private String description;
    private BigDecimal amountInvolved;
    private LocalDate incidentDate;
    private String evidenceReference;
    private ReportStatus status;
    private UUID savedAccountId;
    private Instant createdAt;
}
