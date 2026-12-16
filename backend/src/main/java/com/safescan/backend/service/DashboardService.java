package com.safescan.backend.service;

import com.safescan.backend.dto.dashboard.DashboardResponse;
import com.safescan.backend.dto.notification.NotificationResponse;
import com.safescan.backend.dto.notification.UserActivityResponse;
import com.safescan.backend.dto.report.ReportedAccountResponse;
import com.safescan.backend.dto.scan.ScanHistoryResponse;
import com.safescan.backend.entity.User;
import com.safescan.backend.enums.RiskStatus;
import com.safescan.backend.repository.NotificationRepository;
import com.safescan.backend.repository.ScanHistoryRepository;
import com.safescan.backend.repository.UserReportedAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final UserService userService;
    private final ScanHistoryRepository scanHistoryRepository;
    private final UserReportedAccountRepository reportedAccountRepository;
    private final NotificationRepository notificationRepository;
    private final ScanService scanService;
    private final ReportedAccountService reportedAccountService;
    private final ActivityAndNotificationService activityService;

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(UUID currentUserId) {
        User user = userService.getUserEntity(currentUserId);

        long totalScans = scanHistoryRepository.countByUserId(currentUserId);
        long totalReportedAccounts = reportedAccountRepository.countByUserId(currentUserId);
        long suspiciousIdentified = scanHistoryRepository.countByUserIdAndAssessmentStatusIn(
                currentUserId, List.of(RiskStatus.SUSPICIOUS, RiskStatus.DANGEROUS));
        long unreadNotifications = notificationRepository.countByUserIdAndReadFalse(currentUserId);

        PageRequest topFive = PageRequest.of(0, 5);
        List<ScanHistoryResponse> recentScans = scanService.getScanHistory(currentUserId, topFive).getItems();
        List<ReportedAccountResponse> recentReported = reportedAccountService
                .listSavedAccounts(currentUserId, null, topFive).getItems();
        List<NotificationResponse> alerts = activityService.getNotifications(currentUserId, topFive).getItems();
        List<UserActivityResponse> recentActivity = activityService.getActivityHistory(currentUserId, topFive).getItems();

        return DashboardResponse.builder()
                .fullName(user.getFullName())
                .totalScans(totalScans)
                .totalReportedAccounts(totalReportedAccounts)
                .suspiciousReceiversIdentified(suspiciousIdentified)
                .unreadNotifications(unreadNotifications)
                .recentScans(recentScans)
                .recentReportedAccounts(recentReported)
                .securityAlerts(alerts)
                .recentActivity(recentActivity)
                .build();
    }
}
