-- V3: Personal reported accounts and global receiver reports
CREATE TABLE IF NOT EXISTS public.user_reported_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    receiver_profile_id UUID NOT NULL REFERENCES public.receiver_profiles(id) ON DELETE RESTRICT,
    nickname VARCHAR(150),
    notes TEXT,
    saved_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_user_reported_accounts_user_receiver UNIQUE (user_id, receiver_profile_id)
);

CREATE INDEX IF NOT EXISTS idx_user_reported_accounts_user_saved ON public.user_reported_accounts (user_id, saved_at DESC);
CREATE INDEX IF NOT EXISTS idx_user_reported_accounts_receiver ON public.user_reported_accounts (receiver_profile_id);

CREATE TABLE IF NOT EXISTS public.receiver_reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    receiver_profile_id UUID NOT NULL REFERENCES public.receiver_profiles(id) ON DELETE CASCADE,
    report_category VARCHAR(50) NOT NULL,
    description TEXT NOT NULL,
    amount_involved NUMERIC(14, 2),
    incident_date DATE,
    evidence_reference VARCHAR(500),
    status VARCHAR(40) NOT NULL DEFAULT 'SUBMITTED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_report_category CHECK (report_category IN ('PAYMENT_FRAUD', 'FAKE_MERCHANT', 'IMPERSONATION', 'SCAM', 'SUSPICIOUS_ACTIVITY', 'OTHER')),
    CONSTRAINT chk_report_status CHECK (status IN ('SUBMITTED', 'UNDER_REVIEW', 'CONFIRMED', 'DISMISSED')),
    CONSTRAINT chk_report_amount_non_negative CHECK (amount_involved IS NULL OR amount_involved >= 0)
);

CREATE INDEX IF NOT EXISTS idx_receiver_reports_receiver_created ON public.receiver_reports (receiver_profile_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_receiver_reports_user_created ON public.receiver_reports (user_id, created_at DESC);
