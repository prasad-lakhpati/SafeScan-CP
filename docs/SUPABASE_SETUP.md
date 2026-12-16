# Supabase Setup Guide

## Connected Project Details
- **Project Name**: `safescan`
- **Project Ref / ID**: `ptwgzwsgfyznanouhvhh`
- **Region**: `ap-south-1` (Mumbai)
- **API URL**: `https://ptwgzwsgfyznanouhvhh.supabase.co`
- **Database Host**: `db.ptwgzwsgfyznanouhvhh.supabase.co`
- **PostgreSQL Engine**: `17.12`
- **Schema Status**: All 11 tables and RLS lock-down policies (`V1`–`V6`) have already been applied and verified.

## Manual Step Required: Database Password
Supabase MCP does not expose database passwords. To connect Spring Boot to Supabase:

1. Open [Supabase Dashboard](https://supabase.com/dashboard/project/ptwgzwsgfyznanouhvhh/settings/database).
2. Copy or reset your **Database Password**.
3. Copy `backend/.env.example` to `backend/.env` (never commit `.env`) and set:
   - `SUPABASE_DB_URL=jdbc:postgresql://aws-0-ap-south-1.pooler.supabase.com:6543/postgres?sslmode=require&prepareThreshold=0`
     *(or direct connection `jdbc:postgresql://db.ptwgzwsgfyznanouhvhh.supabase.co:5432/postgres?sslmode=require`)*
   - `SUPABASE_DB_USERNAME=postgres.ptwgzwsgfyznanouhvhh` *(use `postgres` if using direct `db.*.supabase.co:5432`)*
   - `SUPABASE_DB_PASSWORD=<your-database-password>`
   - `JWT_SECRET=<at-least-32-character-random-secret>`

## Verify Tables in Supabase
In Supabase Dashboard -> **Table Editor** or **SQL Editor**, verify all 11 tables exist in `public` with RLS enabled:
`users`, `otp_verifications`, `refresh_tokens`, `receiver_profiles`, `receiver_risk_assessments`, `receiver_features`, `user_reported_accounts`, `receiver_reports`, `scan_history`, `notifications`, `user_activity`.
