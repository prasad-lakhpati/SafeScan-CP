# SafeScan REST API Documentation

Base Path: `/api/v1`  
Interactive Swagger UI (when backend is running): `http://localhost:8080/swagger-ui.html`  
OpenAPI JSON: `http://localhost:8080/v3/api-docs`

All responses follow the envelope:
```json
{
  "success": true,
  "message": "...",
  "data": { ... },
  "timestamp": "2026-12-04T07:00:00Z"
}
```

## Endpoints

### Authentication (Public, except `/logout`)
- `POST /api/v1/auth/register` — Register user and issue 6-digit OTP
- `POST /api/v1/auth/verify-otp` — Verify OTP (`REGISTRATION` / `PASSWORD_RESET`)
- `POST /api/v1/auth/resend-otp` — Resend OTP (enforces cooldown)
- `POST /api/v1/auth/login` — Authenticate and receive `accessToken` + `refreshToken`
- `POST /api/v1/auth/refresh` — Rotate refresh token and issue new access token
- `POST /api/v1/auth/logout` — Revoke refresh token session (Authenticated)
- `POST /api/v1/auth/forgot-password` — Request password reset OTP
- `POST /api/v1/auth/reset-password` — Reset password using OTP

### Authenticated Endpoints (`Authorization: Bearer <accessToken>`)
- `GET /api/v1/users/me` — Get current user profile
- `PUT /api/v1/users/me` — Update name and mobile number
- `PUT /api/v1/users/me/password` — Change password
- `GET /api/v1/dashboard` — Dashboard stats, recent scans, reported accounts, alerts, activity
- `POST /api/v1/scans/qr` — Validate UPI QR payload, look up receiver, assess risk, record scan
- `GET /api/v1/scans/history?page=0&size=20` — Paginated scan history
- `GET /api/v1/scans/{id}` — Scan details
- `GET /api/v1/receivers/search?q=...&page=0&size=20` — Search receivers by UPI ID or name
- `GET /api/v1/receivers/{id}` — Receiver profile
- `GET /api/v1/receivers/upi/{upiId}` — Receiver profile by UPI ID
- `GET /api/v1/receivers/{id}/risk` — Current risk assessment
- `GET /api/v1/receivers/{id}/reports/summary` — Global report summary for receiver
- `POST /api/v1/reported-accounts` — Save receiver to personal list
- `GET /api/v1/reported-accounts?q=...&page=0&size=20` — List/search personal saved accounts
- `GET /api/v1/reported-accounts/{id}` — Get personal saved account
- `PUT /api/v1/reported-accounts/{id}` — Update personal nickname/notes
- `DELETE /api/v1/reported-accounts/{id}` — Remove from personal list (does not delete global reports)
- `POST /api/v1/reports` — Submit global fraud report (optionally saves to personal list)
- `GET /api/v1/notifications?page=0&size=20` — List notifications
- `PUT /api/v1/notifications/{id}/read` — Mark notification read
- `GET /api/v1/activity?page=0&size=20` — User activity audit log
