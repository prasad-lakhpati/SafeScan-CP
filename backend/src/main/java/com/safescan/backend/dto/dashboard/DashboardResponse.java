package com.safescan.backend.dto.dashboard;

import com.safescan.backend.dto.notification.NotificationResponse;
import com.safescan.backend.dto.notification.UserActivityResponse;
import com.safescan.backend.dto.report.ReportedAccountResponse;
import com.safescan.backend.dto.scan.ScanHistoryResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardResponse {
    private String fullName;
    private long totalScans;
    private long totalReportedAccounts;
    private long suspiciousReceiversIdentified;
    private long unreadNotifications;
    private List<ScanHistoryResponse> recentScans;
    private List<ReportedAccountResponse> recentReportedAccounts;
    private List<NotificationResponse> securityAlerts;
    private List<UserActivityResponse> recentActivity;
}
