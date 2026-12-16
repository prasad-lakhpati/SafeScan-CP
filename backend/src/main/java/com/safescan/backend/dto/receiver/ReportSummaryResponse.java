package com.safescan.backend.dto.receiver;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportSummaryResponse {
    private UUID receiverId;
    private String upiId;
    private long totalReports;
    private long uniqueReporters;
    private Map<String, Long> categoryBreakdown;
}
