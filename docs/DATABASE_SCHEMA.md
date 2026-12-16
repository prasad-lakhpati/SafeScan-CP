# SafeScan Database Schema (Supabase PostgreSQL)

All tables use `UUID` primary keys (`gen_random_uuid()`), foreign keys, check constraints, indexes, and UTC `TIMESTAMPTZ` columns. Migrations are versioned in `backend/src/main/resources/db/migration/` (`V1`–`V6`).

## Tables

1. **`users`**: `id`, `full_name`, `email` (unique), `mobile_number` (unique), `password_hash` (BCrypt), `is_verified`, `created_at`, `updated_at`.
2. **`otp_verifications`**: `id`, `user_id` (FK -> `users`), `purpose` (`REGISTRATION`, `PASSWORD_RESET`, `LOGIN_VERIFICATION`), `channel` (`EMAIL`, `SMS`), `target`, `otp_hash`, `expires_at`, `attempts`, `max_attempts`, `last_sent_at`, `consumed_at`, `created_at`.
3. **`refresh_tokens`**: `id`, `user_id` (FK -> `users`), `token_hash` (SHA-256, unique), `family_id`, `expires_at`, `revoked`, `revoked_at`, `replaced_by_token_hash`, `device_info`, `created_at`.
4. **`receiver_profiles`**: `id`, `upi_id` (normalized lowercase, unique), `display_name`, `receiver_type`, `verification_status`, `data_source`, `is_demo`, `created_at`, `updated_at`.
5. **`receiver_risk_assessments`**: `id`, `receiver_profile_id` (FK), `risk_status` (`SAFE`, `SUSPICIOUS`, `DANGEROUS`, `UNKNOWN`, `INSUFFICIENT_DATA`, `NOT_ASSESSED`), `risk_score`, `explanation`, `assessment_source`, `assessed_at`, `created_at`.
6. **`receiver_features`**: `id`, `receiver_profile_id` (unique FK), `total_reports_count`, `unique_reporters_count`, `total_scans_count`, `total_reported_amount`, `high_severity_reports_count`, `last_reported_at`, `last_scanned_at`, `feature_payload` (`JSONB`), `updated_at`.
7. **`user_reported_accounts`**: `id`, `user_id` (FK), `receiver_profile_id` (FK), `nickname`, `notes`, `saved_at`, `updated_at`, unique `(user_id, receiver_profile_id)`.
8. **`receiver_reports`**: `id`, `user_id` (FK), `receiver_profile_id` (FK), `report_category` (`PAYMENT_FRAUD`, `FAKE_MERCHANT`, `IMPERSONATION`, `SCAM`, `SUSPICIOUS_ACTIVITY`, `OTHER`), `description`, `amount_involved`, `incident_date`, `evidence_reference`, `status`, `created_at`.
9. **`scan_history`**: `id`, `user_id` (FK), `receiver_profile_id` (FK), `scanned_at`, `amount`, `amount_from_qr`, `currency`, `transaction_reference`, `merchant_code`, `qr_source`, `raw_qr_payload`, `assessment_status`.
10. **`notifications`**: `id`, `user_id` (FK), `title`, `message`, `notification_type`, `related_receiver_id`, `is_read`, `read_at`, `created_at`.
11. **`user_activity`**: `id`, `user_id` (FK), `activity_type`, `description`, `metadata` (`JSONB`), `ip_address`, `created_at`.
