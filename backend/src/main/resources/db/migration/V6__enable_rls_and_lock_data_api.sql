-- V6: Enable Row Level Security across all public tables to block direct Supabase Data API access.
-- All application traffic goes through the Spring Boot backend over authenticated JDBC.

ALTER TABLE public.users ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.otp_verifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.refresh_tokens ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.receiver_profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.receiver_risk_assessments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.receiver_features ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_reported_accounts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.receiver_reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.scan_history ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_activity ENABLE ROW LEVEL SECURITY;

REVOKE ALL ON TABLE
    public.users,
    public.otp_verifications,
    public.refresh_tokens,
    public.receiver_profiles,
    public.receiver_risk_assessments,
    public.receiver_features,
    public.user_reported_accounts,
    public.receiver_reports,
    public.scan_history,
    public.notifications,
    public.user_activity
FROM anon, authenticated;

CREATE POLICY deny_direct_api_users ON public.users FOR ALL TO anon, authenticated USING (FALSE) WITH CHECK (FALSE);
CREATE POLICY deny_direct_api_otp_verifications ON public.otp_verifications FOR ALL TO anon, authenticated USING (FALSE) WITH CHECK (FALSE);
CREATE POLICY deny_direct_api_refresh_tokens ON public.refresh_tokens FOR ALL TO anon, authenticated USING (FALSE) WITH CHECK (FALSE);
CREATE POLICY deny_direct_api_receiver_profiles ON public.receiver_profiles FOR ALL TO anon, authenticated USING (FALSE) WITH CHECK (FALSE);
CREATE POLICY deny_direct_api_receiver_risk_assessments ON public.receiver_risk_assessments FOR ALL TO anon, authenticated USING (FALSE) WITH CHECK (FALSE);
CREATE POLICY deny_direct_api_receiver_features ON public.receiver_features FOR ALL TO anon, authenticated USING (FALSE) WITH CHECK (FALSE);
CREATE POLICY deny_direct_api_user_reported_accounts ON public.user_reported_accounts FOR ALL TO anon, authenticated USING (FALSE) WITH CHECK (FALSE);
CREATE POLICY deny_direct_api_receiver_reports ON public.receiver_reports FOR ALL TO anon, authenticated USING (FALSE) WITH CHECK (FALSE);
CREATE POLICY deny_direct_api_scan_history ON public.scan_history FOR ALL TO anon, authenticated USING (FALSE) WITH CHECK (FALSE);
CREATE POLICY deny_direct_api_notifications ON public.notifications FOR ALL TO anon, authenticated USING (FALSE) WITH CHECK (FALSE);
CREATE POLICY deny_direct_api_user_activity ON public.user_activity FOR ALL TO anon, authenticated USING (FALSE) WITH CHECK (FALSE);
