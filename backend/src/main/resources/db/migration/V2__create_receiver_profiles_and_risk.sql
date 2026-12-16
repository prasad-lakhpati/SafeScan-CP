-- V2: Receiver profiles, risk assessments, and feature snapshots
CREATE TABLE IF NOT EXISTS public.receiver_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    upi_id VARCHAR(255) NOT NULL,
    display_name VARCHAR(200),
    receiver_type VARCHAR(40) NOT NULL DEFAULT 'UNKNOWN',
    verification_status VARCHAR(40) NOT NULL DEFAULT 'UNVERIFIED',
    data_source VARCHAR(80) NOT NULL DEFAULT 'USER_SUBMITTED',
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_receiver_profiles_upi_id UNIQUE (upi_id),
    CONSTRAINT chk_receiver_type CHECK (receiver_type IN ('INDIVIDUAL', 'MERCHANT', 'UNKNOWN')),
    CONSTRAINT chk_verification_status CHECK (verification_status IN ('VERIFIED_MERCHANT', 'UNVERIFIED', 'FLAGGED', 'UNKNOWN'))
);

CREATE INDEX IF NOT EXISTS idx_receiver_profiles_upi_lower ON public.receiver_profiles (LOWER(upi_id));
CREATE INDEX IF NOT EXISTS idx_receiver_profiles_display_name_lower ON public.receiver_profiles (LOWER(display_name));

CREATE TABLE IF NOT EXISTS public.receiver_risk_assessments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    receiver_profile_id UUID NOT NULL REFERENCES public.receiver_profiles(id) ON DELETE CASCADE,
    risk_status VARCHAR(40) NOT NULL,
    risk_score NUMERIC(5, 2),
    explanation TEXT,
    assessment_source VARCHAR(100) NOT NULL,
    assessed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_risk_status CHECK (risk_status IN ('SAFE', 'SUSPICIOUS', 'DANGEROUS', 'UNKNOWN', 'INSUFFICIENT_DATA', 'NOT_ASSESSED')),
    CONSTRAINT chk_risk_score_range CHECK (risk_score IS NULL OR (risk_score >= 0 AND risk_score <= 100))
);

CREATE INDEX IF NOT EXISTS idx_risk_assessments_receiver_assessed ON public.receiver_risk_assessments (receiver_profile_id, assessed_at DESC);

CREATE TABLE IF NOT EXISTS public.receiver_features (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    receiver_profile_id UUID NOT NULL REFERENCES public.receiver_profiles(id) ON DELETE CASCADE,
    total_reports_count INTEGER NOT NULL DEFAULT 0,
    unique_reporters_count INTEGER NOT NULL DEFAULT 0,
    total_scans_count INTEGER NOT NULL DEFAULT 0,
    total_reported_amount NUMERIC(14, 2) NOT NULL DEFAULT 0.00,
    high_severity_reports_count INTEGER NOT NULL DEFAULT 0,
    last_reported_at TIMESTAMPTZ,
    last_scanned_at TIMESTAMPTZ,
    feature_payload JSONB,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_receiver_features_profile UNIQUE (receiver_profile_id)
);

CREATE INDEX IF NOT EXISTS idx_receiver_features_profile ON public.receiver_features (receiver_profile_id);
