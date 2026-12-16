-- V4: Scan history
CREATE TABLE IF NOT EXISTS public.scan_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    receiver_profile_id UUID NOT NULL REFERENCES public.receiver_profiles(id) ON DELETE CASCADE,
    scanned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    amount NUMERIC(14, 2),
    amount_from_qr BOOLEAN NOT NULL DEFAULT FALSE,
    currency VARCHAR(10) DEFAULT 'INR',
    transaction_reference VARCHAR(150),
    merchant_code VARCHAR(50),
    qr_source VARCHAR(40) NOT NULL,
    raw_qr_payload TEXT,
    assessment_status VARCHAR(40) NOT NULL,
    CONSTRAINT chk_scan_qr_source CHECK (qr_source IN ('CAMERA_QR', 'GALLERY_QR', 'MANUAL_SEARCH')),
    CONSTRAINT chk_scan_assessment_status CHECK (assessment_status IN ('SAFE', 'SUSPICIOUS', 'DANGEROUS', 'UNKNOWN', 'INSUFFICIENT_DATA', 'NOT_ASSESSED')),
    CONSTRAINT chk_scan_amount_non_negative CHECK (amount IS NULL OR amount >= 0)
);

CREATE INDEX IF NOT EXISTS idx_scan_history_user_scanned ON public.scan_history (user_id, scanned_at DESC);
CREATE INDEX IF NOT EXISTS idx_scan_history_receiver ON public.scan_history (receiver_profile_id);
