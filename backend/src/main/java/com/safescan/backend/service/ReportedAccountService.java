package com.safescan.backend.service;

import com.safescan.backend.dto.common.PageResponse;
import com.safescan.backend.dto.report.CreateReportedAccountRequest;
import com.safescan.backend.dto.report.ReportedAccountResponse;
import com.safescan.backend.dto.report.UpdateReportedAccountRequest;
import com.safescan.backend.entity.ReceiverProfile;
import com.safescan.backend.entity.ReceiverRiskAssessment;
import com.safescan.backend.entity.User;
import com.safescan.backend.entity.UserReportedAccount;
import com.safescan.backend.enums.ActivityType;
import com.safescan.backend.enums.RiskStatus;
import com.safescan.backend.exception.ResourceNotFoundException;
import com.safescan.backend.mapper.DtoMapper;
import com.safescan.backend.repository.ReceiverReportRepository;
import com.safescan.backend.repository.ReceiverRiskAssessmentRepository;
import com.safescan.backend.repository.UserReportedAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReportedAccountService {

    private final UserReportedAccountRepository reportedAccountRepository;
    private final ReceiverReportRepository receiverReportRepository;
    private final ReceiverRiskAssessmentRepository riskAssessmentRepository;
    private final ReceiverService receiverService;
    private final UserService userService;
    private final ActivityAndNotificationService activityService;
    private final DtoMapper mapper;

    @Transactional
    public ReportedAccountResponse saveReportedAccount(UUID currentUserId, CreateReportedAccountRequest request) {
        User user = userService.getUserEntity(currentUserId);
        ReceiverProfile profile = receiverService.getOrCreateProfile(
                request.getUpiId(), request.getReceiverName(), "USER_SUBMITTED");

        UserReportedAccount account = reportedAccountRepository
                .findByUserIdAndReceiverProfileId(currentUserId, profile.getId())
                .map(existing -> {
                    if (request.getNickname() != null) existing.setNickname(request.getNickname().trim());
                    if (request.getNotes() != null) existing.setNotes(request.getNotes().trim());
                    return reportedAccountRepository.save(existing);
                })
                .orElseGet(() -> {
                    UserReportedAccount created = UserReportedAccount.builder()
                            .user(user)
                            .receiverProfile(profile)
                            .nickname(request.getNickname() != null ? request.getNickname().trim() : null)
                            .notes(request.getNotes() != null ? request.getNotes().trim() : null)
                            .build();
                    return reportedAccountRepository.save(created);
                });

        activityService.recordActivity(user, ActivityType.SAVED_ACCOUNT_ADDED,
                "Saved reported account " + profile.getUpiId() + " to personal list",
                Map.of("upiId", profile.getUpiId()));

        return toResponse(account);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReportedAccountResponse> listSavedAccounts(UUID currentUserId, String query, Pageable pageable) {
        Page<UserReportedAccount> page = (query != null && !query.isBlank())
                ? reportedAccountRepository.searchByUserIdAndQuery(currentUserId, query.trim(), pageable)
                : reportedAccountRepository.findByUserIdOrderBySavedAtDesc(currentUserId, pageable);

        return PageResponse.from(page.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public ReportedAccountResponse getSavedAccount(UUID currentUserId, UUID savedAccountId) {
        UserReportedAccount account = reportedAccountRepository.findByIdAndUserId(savedAccountId, currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Saved reported account not found"));
        return toResponse(account);
    }

    @Transactional
    public ReportedAccountResponse updateSavedAccount(UUID currentUserId, UUID savedAccountId, UpdateReportedAccountRequest request) {
        UserReportedAccount account = reportedAccountRepository.findByIdAndUserId(savedAccountId, currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Saved reported account not found"));

        account.setNickname(request.getNickname() != null ? request.getNickname().trim() : null);
        account.setNotes(request.getNotes() != null ? request.getNotes().trim() : null);
        account = reportedAccountRepository.save(account);

        User user = userService.getUserEntity(currentUserId);
        activityService.recordActivity(user, ActivityType.SAVED_ACCOUNT_UPDATED,
                "Updated saved account notes/nickname for " + account.getReceiverProfile().getUpiId(),
                Map.of("upiId", account.getReceiverProfile().getUpiId()));

        return toResponse(account);
    }

    @Transactional
    public void deleteSavedAccount(UUID currentUserId, UUID savedAccountId) {
        // Strictly deletes ONLY the current user's personal saved record; never deletes global receiver_reports
        UserReportedAccount account = reportedAccountRepository.findByIdAndUserId(savedAccountId, currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Saved reported account not found"));
        String upiId = account.getReceiverProfile().getUpiId();
        reportedAccountRepository.delete(account);

        User user = userService.getUserEntity(currentUserId);
        activityService.recordActivity(user, ActivityType.SAVED_ACCOUNT_DELETED,
                "Removed " + upiId + " from personal saved accounts",
                Map.of("upiId", upiId));
    }

    private ReportedAccountResponse toResponse(UserReportedAccount account) {
        UUID receiverId = account.getReceiverProfile().getId();
        long totalReports = receiverReportRepository.countByReceiverProfileId(receiverId);
        RiskStatus riskStatus = riskAssessmentRepository
                .findTopByReceiverProfileIdOrderByAssessedAtDesc(receiverId)
                .map(ReceiverRiskAssessment::getRiskStatus)
                .orElse(RiskStatus.NOT_ASSESSED);
        return mapper.toReportedAccountResponse(account, riskStatus, totalReports);
    }
}
