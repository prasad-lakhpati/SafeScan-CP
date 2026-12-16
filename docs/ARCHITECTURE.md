# SafeScan Architecture

## High-Level System Architecture

```text
Android Application (Java, CameraX, ML Kit, Retrofit, Android Keystore)
        │
        │  HTTPS / REST + Bearer JWT
        ▼
Spring Boot Backend (Java 17, Spring Security, JPA, Flyway)
        │
        ├──► Supabase PostgreSQL (Primary & Only Application Database)
        │
        └──► External ML Risk Assessment API (Optional, via RiskAssessmentProvider)
```

## Key Design Decisions

1. **Authentication Ownership**: Spring Security + JWT (HS256 access tokens + rotated opaque SHA-256 hashed refresh tokens) is the sole authentication authority. The Android client never connects directly to Supabase or bypasses the backend API.
2. **Database Isolation & Security**: All 11 tables live in `public` in Supabase PostgreSQL with Row Level Security (RLS) enabled and `anon`/`authenticated` Data API privileges revoked. Every user-scoped query in Spring Boot extracts the user ID from `SecurityContextHolder` (`SecurityUtils.getCurrentUserId()`), never from client-supplied IDs.
3. **Separation of QR Parsing and Risk Assessment**:
   - Client-side `UpiQrParser` validates UPI URI syntax (`upi://pay?pa=...`) before calling `/api/v1/scans/qr`.
   - Backend `ScanService` validates and normalizes `pa`, creates/retrieves `ReceiverProfile`, and invokes `ReceiverService.assessAndPersist` independently.
4. **Independent ML Service Integration**:
   - `RiskAssessmentProvider` is a clean integration interface.
   - `DefaultRiskAssessmentProvider` returns `NOT_ASSESSED` (with `riskScore = null`) when `ML_API_ENABLED=false` or when the external ML API times out / is unreachable. No fake scores are ever fabricated.
5. **Personal vs. Global Reports**:
   - `receiver_reports` stores global community reports.
   - `user_reported_accounts` stores each user's personal watchlist with `nickname` and `notes`. Deleting a personal saved account never deletes global reports.
