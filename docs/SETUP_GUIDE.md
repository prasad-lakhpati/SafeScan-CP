# SafeScan Setup, Build & Testing Guide

## 1. Backend Setup & Run (Spring Boot)

1. Configure environment variables (see [SUPABASE_SETUP.md](SUPABASE_SETUP.md)):
   ```powershell
   $env:SUPABASE_DB_URL="jdbc:postgresql://db.ptwgzwsgfyznanouhvhh.supabase.co:5432/postgres?sslmode=require"
   $env:SUPABASE_DB_USERNAME="postgres"
   $env:SUPABASE_DB_PASSWORD="YOUR_SUPABASE_DB_PASSWORD"
   $env:JWT_SECRET="replace-with-a-strong-64-char-random-secret-for-safescan-jwt"
   $env:OTP_DEV_LOG="true"   # Local dev only: prints 6-digit OTPs to backend console
   ```
2. Run backend tests:
   ```powershell
   cd d:\SafeScan\backend
   gradle test --no-daemon
   ```
3. Start the Spring Boot server:
   ```powershell
   cd d:\SafeScan\backend
   gradle bootRun --no-daemon
   ```
   - Health check: `http://localhost:8080/actuator/health`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`

> **Flyway Note**: `application.yml` configures `spring.flyway.baseline-on-migrate: true` and `baseline-version: 6` so Spring Boot starts cleanly against the already-migrated Supabase project while also supporting fresh empty databases.

## 2. Android Application Setup & Run

1. Open `d:\SafeScan\android-app` in Android Studio (or build via CLI).
2. Configure API Base URL in `android-app/app/build.gradle.kts`:
   - **Android Emulator**: `http://10.0.2.2:8080/api/v1/` (already set as default)
   - **Physical Device on same Wi-Fi**: `http://<YOUR_PC_LAN_IP>:8080/api/v1/`
3. Build & run unit tests:
   ```powershell
   cd d:\SafeScan\android-app
   gradle testDebugUnitTest assembleDebug --no-daemon
   ```
4. Install on connected device/emulator via Android Studio **Run** or `adb install app/build/outputs/apk/debug/app-debug.apk`.

## 3. End-to-End Verification Flow

1. Open SafeScan on Android -> complete Onboarding -> **Create New Account**.
2. Check backend console (with `OTP_DEV_LOG=true`) for the 6-digit OTP -> verify in **OTP Verification**.
3. **Log In** -> **Dashboard** loads stats from Supabase.
4. Tap **Scan QR Code** -> scan a UPI QR (e.g. `upi://pay?pa=testshop@okaxis&pn=Test%20Shop&am=100&cu=INR`) -> view **Payment Details** (`NOT_ASSESSED` when ML API is disabled).
5. Tap **Report Receiver** -> submit a report with *Save to personal list* checked.
6. Verify the account appears in the **Reported** tab.
7. **Log Out** from **Profile** -> **Log In** again -> confirm the saved reported account persists in Supabase.
8. Register a second user and confirm they cannot see the first user's personal reported accounts.
