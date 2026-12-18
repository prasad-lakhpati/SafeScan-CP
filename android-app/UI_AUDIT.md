# SafeScan Android — UI Audit (`UI_AUDIT.md`)

Audit of all 20 XML layouts under `app/src/main/res/layout` prior to the **Signal in the Dark** redesign.

## Global Findings
- **Theme & Palette:** Currently "Midnight Teal" (`#0B1117` bg, `#121A23` surface, `#14B8A6` teal primary) with `AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM` and a Light/Dark toggle in Profile. No dark-only enforcement yet.
- **Typography:** Default system `sans-serif` everywhere; no custom fonts (`Space Grotesk`, `Inter`, `JetBrains Mono`) bundled.
- **Depth & Framing:** Flat 1dp bordered cards (`bg_card_surface`, `bg_card_interactive`), no QR corner brackets, no aurora background glow, no dot-grid module texture, no edge-to-edge window insets handling.
- **Feedback & Loaders:** Bare `ProgressBar` spinners on auth, scanner, lists, and forms; standard `Toast` calls; no skeleton loaders or custom `ModuleLoaderView`.

---

## Per-Screen Audit

1. **`activity_splash.xml` (`SplashActivity`)**
   - *Current:* Centered `logoContainer` (`bg_gradient_header` + `ic_safescan_logo`), `tvAppName`, `tvTagline` on flat `bg_primary`.
   - *Gaps:* No Android 12+ `SplashScreen` API handoff, no `AuroraBackgroundView`, no module-assembly Canvas animation or circular reveal exit.

2. **`activity_onboarding.xml` (`OnboardingActivity`)**
   - *Current:* Static `ScrollView` with logo, title, body, two static text cards (`bg_card_surface`), and a bottom `btnGetStarted` button.
   - *Gaps:* No `ViewPager2` slides, no parallax hero inside `QrFrameView`, no page indicator, no `Skip` / `Continue` flow, flat cards.

3. **`activity_login.xml` (`LoginActivity`)**
   - *Current:* Plain `ScrollView` with logo, "Welcome back" title, two `TextInputLayout`s (`etIdentifier`, `etPassword`), `tvForgotPassword`, `progressBar`, `btnLogin`, `btnGoRegister`.
   - *Gaps:* No aurora backdrop, no floating logo glow, form not framed in `QrFrameView`, bare `ProgressBar`, no error shake or success reveal.

4. **`activity_register.xml` (`RegisterActivity`)**
   - *Current:* Plain `ScrollView` with 5 stacked `TextInputLayout`s (`etFullName`, `etEmail`, `etMobile`, `etPassword`, `etConfirmPassword`), `progressBar`, `btnRegister`, `tvBackToLogin`.
   - *Gaps:* Flat vertical list, no `QrFrameView` card, no password strength module meter, no staggered entrance.

5. **`activity_otp_verification.xml` (`OtpVerificationActivity`)**
   - *Current:* Single `etOtp` `TextInputEditText` with `letterSpacing="0.2"`, `progressBar`, `btnVerifyOtp`, `btnResendOtp`.
   - *Gaps:* Single text box instead of 6 bracket-corner OTP cells with cyan focus glow, no circular resend countdown ring, no wrong-code shake or mint sweep.

6. **`activity_forgot_password.xml` (`ForgotPasswordActivity`)**
   - *Current:* Plain `ScrollView` with `etIdentifier`, `btnSendResetOtp`, `etOtp`, `etNewPassword`, `etConfirmPassword`, `progressBar`, `btnResetPassword`.
   - *Gaps:* Flat unframed form, no lock-and-modules hero, no `QrFrameView` card, bare `ProgressBar`.

7. **`activity_main.xml` (`MainActivity`)**
   - *Current:* `LinearLayout` with `fragmentContainer` above a 1dp divider and full-width `BottomNavigationView` (`bottomNav`) with 4 items (`nav_home`, `nav_scan`, `nav_reported`, `nav_profile`).
   - *Gaps:* Flat edge-to-edge bottom bar instead of floating glass dock with raised circular aurora Scan FAB and animated active dot; no `AuroraBackgroundView` or top status scrim.

8. **`fragment_dashboard.xml` (`DashboardFragment`)**
   - *Current:* `SwipeRefreshLayout` → `ScrollView` with gradient header (`tvGreeting`, `btnNotifications`, `tvUnreadBadge`), 2 equal action buttons (`btnScanQr`, `btnManualSearch`), 2×2 flat stat cards (`tvTotalScans`, `tvTotalReported`, `tvSuspiciousCount`, `cardReportReceiver`), and 3 `LinearLayout` containers (`containerRecentScans`, `containerAlerts`, `containerRecentActivity`).
   - *Gaps:* No hero `QrFrameView` scan-beam card, no protection status pill, no count-up/sparklines on stats, no rotating safety tip card, no skeleton/module loader.

9. **`activity_qr_scanner.xml` (`QrScannerActivity`)**
   - *Current:* `PreviewView` (`previewView`) above `bottomPanel` (`tvScanStatus`, `btnManualFallback`), `topBar` (`btnClose`), and `progressBar`.
   - *Gaps:* No full-bleed camera with dimmed vignette + `PorterDuff.Mode.CLEAR` viewfinder hole, no `QrFrameView` with sweeping cyan scan beam, no flash/gallery glass buttons, no analyzing state with `ModuleLoaderView`.

10. **`activity_payment_details.xml` (`PaymentDetailsActivity`)**
    - *Current:* `ScrollView` with `btnBack`, receiver card (`tvReceiverName`, `tvUpiId`, `tvAmount`, `tvVerificationStatus`), risk card (`tvRiskStatus`, `tvRiskScore`, `tvReportCount`, `tvExplanation`, `tvAssessmentMeta`), `tvDisclaimer`, and 3 stacked buttons (`btnReportReceiver`, `btnSaveToList`, `btnOpenUpiApp`).
    - *Gaps:* No verdict-toned `AuroraBackgroundView`, no animated `SafetyScoreRingView`, receiver card not framed in status-colored `QrFrameView`, no mono UPI copy button, no sticky glass bottom action bar or hold-to-confirm sheet for risky payments.

11. **`activity_manual_search.xml` (`ManualSearchActivity`)**
    - *Current:* `ScrollView` with `btnBack`, title, `etSearchQuery` input, and `btnSearch` button.
    - *Gaps:* Very sparse/empty; no `QrFrameView` card around input, no paste chip, no scanning pulse state.

12. **`activity_search_results.xml` (`SearchResultsActivity`)**
    - *Current:* `LinearLayout` with `btnBack`, `tvResultsHeader`, `progressBar`, `tvEmptyState`, and `recyclerResults`.
    - *Gaps:* Plain header, bare `ProgressBar`, flat empty card, needs glass query pill bar and restyled `item_simple_row` + calm "no data" empty state.

13. **`fragment_reported_accounts.xml` & `item_reported_account.xml` (`ReportedAccountsFragment`)**
    - *Current:* Header with title + `btnAddReport`, `etSearchSaved` input, `progressBar`, `tvEmptyState`, `recyclerReported`. Item card has `tvNickname`, `tvRiskBadge`, `tvUpiId`, `tvNotes`, `btnEdit`, `btnDelete`.
    - *Gaps:* No count badge, flat item cards without left gradient accent bar, mono UPI ID, or swipe actions.

14. **`activity_report_receiver.xml` (`ReportReceiverActivity`)**
    - *Current:* `ScrollView` with `btnBack`, inputs (`etUpiId`, `etReceiverName`, `spinnerCategory`, `etDescription`, `etAmount`, `etEvidence`, `cbSavePersonal`, `etNickname`), `progressBar`, `btnSubmitReport`.
    - *Gaps:* Unframed form, default `Spinner` instead of styled chips/selector, no pinned red `QrFrameView` receiver preview, no live character counter or success confirmation panel.

15. **`activity_edit_saved_account.xml` (`EditSavedAccountActivity`)**
    - *Current:* `ScrollView` with `btnBack`, `tvUpiId`, `etNickname`, `etNotes`, `progressBar`, `btnSave`.
    - *Gaps:* Plain form, no `QrFrameView` card, no mono UPI pill.

16. **`activity_simple_list.xml` & `item_simple_row.xml` (`NotificationsActivity`, `ScanHistoryActivity`, `ActivityHistoryActivity`)**
    - *Current:* Shared layout with `btnBack`, `tvListTitle`, `progressBar`, `tvEmptyState`, `recyclerList`. Row has `tvTitle`, `tvBadge`, `tvSubtitle`.
    - *Gaps:* No count badge or filter chips, flat row without left status squircle icon or mono subtitle, bare `ProgressBar`.

17. **`fragment_profile.xml` (`ProfileFragment`)**
    - *Current:* `ScrollView` with header (`tvInitials`, `tvFullName`, `tvEmail`, `tvVerifiedBadge`), info card (`tvMobile`, `tvCreatedAt`), 5 full-width outlined buttons (`btnEditProfile`, `btnScanHistory`, `btnActivityHistory`, `btnNotifications`, `btnToggleTheme`), and `btnLogout` danger button.
    - *Gaps:* Avatar lacks `QrFrameView` ring, action list uses bulky `OutlinedButton`s instead of grouped glass setting rows with gradient icon squircles & chevrons, `btnToggleTheme` should be hidden/repurposed for dark-only mode.

18. **`activity_edit_profile.xml` (`EditProfileActivity`)**
    - *Current:* `ScrollView` with `btnBack`, `etFullName`, `etMobile`, `btnSaveProfile`, "Change Password" section (`etCurrentPassword`, `etNewPassword`, `etConfirmPassword`, `btnChangePassword`).
    - *Gaps:* Unframed flat form, no avatar header, no unsaved-changes indicator.
