-- ============================================================================
-- NEXCALL — Migración 002: Políticas estrictas de Row Level Security (RLS)
-- Garantiza que ningún usuario común pueda escalar privilegios ni leer datos ajenos.
-- ============================================================================

CREATE OR REPLACE FUNCTION public.is_admin_or_moderator()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.user_profiles
        WHERE id = auth.uid()
          AND role IN ('admin', 'moderator')
          AND is_suspended = FALSE
    );
$$;

-- Habilitar RLS en todas las tablas
ALTER TABLE public.user_profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.phone_numbers ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.report_votes ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.businesses ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.business_verifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.blocked_numbers ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.moderation_queue ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.reputation_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.search_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.abuse_detection ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.application_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.admin_audit_logs ENABLE ROW LEVEL SECURITY;

-- user_profiles: solo el propio usuario o administradores; prohibido auto-ascender el campo role
CREATE POLICY "profiles_select_own_or_admin" ON public.user_profiles
    FOR SELECT USING (auth.uid() = id OR public.is_admin_or_moderator());

CREATE POLICY "profiles_update_own_safe" ON public.user_profiles
    FOR UPDATE USING (auth.uid() = id)
    WITH CHECK (
        auth.uid() = id
        AND role = (SELECT role FROM public.user_profiles WHERE id = auth.uid())
        AND is_suspended = (SELECT is_suspended FROM public.user_profiles WHERE id = auth.uid())
    );

CREATE POLICY "profiles_admin_manage" ON public.user_profiles
    FOR UPDATE USING (public.is_admin_or_moderator());

-- phone_numbers: lectura pública para buscador inverso; escritura solo mediante funciones seguras o admins
CREATE POLICY "phone_numbers_public_read" ON public.phone_numbers
    FOR SELECT USING (TRUE);

CREATE POLICY "phone_numbers_admin_write" ON public.phone_numbers
    FOR ALL USING (public.is_admin_or_moderator());

-- reports: lectura pública solo de reportes aprobados; usuarios ven y cancelan los propios; admins gestionan todos
CREATE POLICY "reports_read_approved_or_own" ON public.reports
    FOR SELECT USING (
        status = 'APPROVED'
        OR reporter_id = auth.uid()
        OR public.is_admin_or_moderator()
    );

CREATE POLICY "reports_update_own_cancel" ON public.reports
    FOR UPDATE USING (reporter_id = auth.uid() AND status = 'PENDING')
    WITH CHECK (reporter_id = auth.uid() AND status IN ('PENDING', 'CANCELLED'));

CREATE POLICY "reports_admin_all" ON public.reports
    FOR ALL USING (public.is_admin_or_moderator());

-- report_votes: usuarios autenticados votan una vez por reporte
CREATE POLICY "report_votes_read" ON public.report_votes
    FOR SELECT USING (TRUE);

CREATE POLICY "report_votes_insert_own" ON public.report_votes
    FOR INSERT WITH CHECK (auth.uid() = voter_id);

CREATE POLICY "report_votes_delete_own" ON public.report_votes
    FOR DELETE USING (auth.uid() = voter_id);

-- businesses: lectura pública; usuarios autenticados pueden proponer con estado PENDING; admins verifican
CREATE POLICY "businesses_public_read" ON public.businesses
    FOR SELECT USING (TRUE);

CREATE POLICY "businesses_insert_pending" ON public.businesses
    FOR INSERT WITH CHECK (
        auth.uid() IS NOT NULL
        AND verification_status = 'PENDING'
    );

CREATE POLICY "businesses_admin_all" ON public.businesses
    FOR ALL USING (public.is_admin_or_moderator());

-- business_verifications: solo solicitante o admins
CREATE POLICY "biz_verif_select" ON public.business_verifications
    FOR SELECT USING (requested_by = auth.uid() OR public.is_admin_or_moderator());

CREATE POLICY "biz_verif_admin_all" ON public.business_verifications
    FOR ALL USING (public.is_admin_or_moderator());

-- blocked_numbers: estrictamente privados del propietario
CREATE POLICY "blocked_own_all" ON public.blocked_numbers
    FOR ALL USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

-- Tablas exclusivas de moderación y administración
CREATE POLICY "moderation_queue_admin_only" ON public.moderation_queue
    FOR ALL USING (public.is_admin_or_moderator());

CREATE POLICY "reputation_events_public_read" ON public.reputation_events
    FOR SELECT USING (TRUE);

CREATE POLICY "reputation_events_admin_write" ON public.reputation_events
    FOR INSERT WITH CHECK (public.is_admin_or_moderator());

CREATE POLICY "search_events_admin_read" ON public.search_events
    FOR SELECT USING (public.is_admin_or_moderator());

CREATE POLICY "abuse_detection_admin_only" ON public.abuse_detection
    FOR ALL USING (public.is_admin_or_moderator());

CREATE POLICY "app_settings_public_read" ON public.application_settings
    FOR SELECT USING (TRUE);

CREATE POLICY "app_settings_admin_write" ON public.application_settings
    FOR ALL USING (public.is_admin_or_moderator());

CREATE POLICY "admin_audit_logs_admin_only" ON public.admin_audit_logs
    FOR ALL USING (public.is_admin_or_moderator());
