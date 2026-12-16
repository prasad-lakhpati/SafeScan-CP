-- V5: Notifications and user activity logs
CREATE TABLE IF NOT EXISTS public.notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    notification_type VARCHAR(50) NOT NULL,
    related_receiver_id UUID REFERENCES public.receiver_profiles(id) ON DELETE SET NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_notification_type CHECK (notification_type IN ('REPORT_SUBMITTED', 'RISK_ALERT', 'SECURITY_ALERT', 'ACCOUNT_UPDATE', 'SYSTEM'))
);

CREATE INDEX IF NOT EXISTS idx_notifications_user_created ON public.notifications (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_notifications_user_unread ON public.notifications (user_id, is_read) WHERE is_read = FALSE;
CREATE INDEX IF NOT EXISTS idx_notifications_related_receiver ON public.notifications (related_receiver_id);

CREATE TABLE IF NOT EXISTS public.user_activity (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    activity_type VARCHAR(60) NOT NULL,
    description TEXT NOT NULL,
    metadata JSONB,
    ip_address VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_activity_type CHECK (activity_type IN (
        'REGISTER',
        'OTP_VERIFIED',
        'LOGIN',
        'LOGOUT',
        'PASSWORD_CHANGED',
        'PASSWORD_RESET',
        'PROFILE_UPDATED',
        'QR_SCAN',
        'MANUAL_SEARCH',
        'REPORT_SUBMITTED',
        'SAVED_ACCOUNT_ADDED',
        'SAVED_ACCOUNT_UPDATED',
        'SAVED_ACCOUNT_DELETED'
    ))
);

CREATE INDEX IF NOT EXISTS idx_user_activity_user_created ON public.user_activity (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_user_activity_type ON public.user_activity (activity_type);
