-- ============================================================================
-- NEXCALL — Migración 001: Esquema Central PostgreSQL (Supabase)
-- Compatible con nivel gratuito de Supabase. Mercado inicial: Colombia (+57).
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Perfiles de usuario (vinculados a auth.users de Supabase)
CREATE TABLE IF NOT EXISTS public.user_profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    display_name TEXT,
    role TEXT NOT NULL DEFAULT 'user' CHECK (role IN ('user', 'moderator', 'admin')),
    trust_score INTEGER NOT NULL DEFAULT 50 CHECK (trust_score BETWEEN 0 AND 100),
    is_suspended BOOLEAN NOT NULL DEFAULT FALSE,
    suspension_reason TEXT,
    deletion_requested_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. Números telefónicos normalizados (E.164) y reputación agregada
CREATE TABLE IF NOT EXISTS public.phone_numbers (
    normalized_number TEXT PRIMARY KEY,
    country_code TEXT NOT NULL DEFAULT 'CO',
    category TEXT NOT NULL DEFAULT 'INSUFFICIENT_INFO',
    risk_score INTEGER NOT NULL DEFAULT 0 CHECK (risk_score BETWEEN 0 AND 100),
    confidence NUMERIC(4,3) NOT NULL DEFAULT 0.000 CHECK (confidence BETWEEN 0 AND 1),
    reputation_label TEXT NOT NULL DEFAULT 'Sin información suficiente',
    total_reports INTEGER NOT NULL DEFAULT 0,
    recent_reports INTEGER NOT NULL DEFAULT 0,
    confirmed_reports INTEGER NOT NULL DEFAULT 0,
    rejected_reports INTEGER NOT NULL DEFAULT 0,
    dispute_count INTEGER NOT NULL DEFAULT 0,
    verification_status TEXT NOT NULL DEFAULT 'UNVERIFIED'
        CHECK (verification_status IN ('UNVERIFIED', 'PENDING', 'VERIFIED', 'DISPUTED')),
    business_name TEXT,
    last_activity_at TIMESTAMPTZ DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_phone_numbers_risk ON public.phone_numbers (risk_score DESC);
CREATE INDEX IF NOT EXISTS idx_phone_numbers_category ON public.phone_numbers (category);
CREATE INDEX IF NOT EXISTS idx_phone_numbers_country ON public.phone_numbers (country_code);

-- 3. Reportes comunitarios y disputas
CREATE TABLE IF NOT EXISTS public.reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    normalized_number TEXT NOT NULL REFERENCES public.phone_numbers(normalized_number) ON DELETE CASCADE,
    reporter_id UUID NOT NULL REFERENCES public.user_profiles(id) ON DELETE CASCADE,
    category TEXT NOT NULL,
    comment TEXT NOT NULL DEFAULT '' CHECK (char_length(comment) <= 280),
    is_dispute BOOLEAN NOT NULL DEFAULT FALSE,
    status TEXT NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),
    moderator_note TEXT,
    reviewed_by UUID REFERENCES public.user_profiles(id),
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_reports_number ON public.reports (normalized_number, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_reports_reporter ON public.reports (reporter_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_reports_status ON public.reports (status);

-- 4. Votos de utilidad / confirmación sobre reportes
CREATE TABLE IF NOT EXISTS public.report_votes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    report_id UUID NOT NULL REFERENCES public.reports(id) ON DELETE CASCADE,
    voter_id UUID NOT NULL REFERENCES public.user_profiles(id) ON DELETE CASCADE,
    vote SMALLINT NOT NULL CHECK (vote IN (-1, 1)),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (report_id, voter_id)
);

-- 5. Directorio empresarial
CREATE TABLE IF NOT EXISTS public.businesses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    trade_name TEXT NOT NULL CHECK (char_length(trade_name) >= 2),
    normalized_number TEXT NOT NULL,
    category TEXT NOT NULL DEFAULT 'COMPANIES',
    description TEXT NOT NULL DEFAULT '',
    website TEXT,
    schedule TEXT,
    verification_status TEXT NOT NULL DEFAULT 'PENDING'
        CHECK (verification_status IN ('UNVERIFIED', 'PENDING', 'VERIFIED', 'DISPUTED')),
    submitted_by UUID REFERENCES public.user_profiles(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_businesses_number ON public.businesses (normalized_number);
CREATE INDEX IF NOT EXISTS idx_businesses_status ON public.businesses (verification_status);

-- 6. Solicitudes y evidencia de verificación empresarial
CREATE TABLE IF NOT EXISTS public.business_verifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_id UUID NOT NULL REFERENCES public.businesses(id) ON DELETE CASCADE,
    requested_by UUID REFERENCES public.user_profiles(id),
    evidence_summary TEXT,
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    reviewed_by UUID REFERENCES public.user_profiles(id),
    reviewed_at TIMESTAMPTZ,
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. Números bloqueados personales sincronizados opcionalmente
CREATE TABLE IF NOT EXISTS public.blocked_numbers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.user_profiles(id) ON DELETE CASCADE,
    normalized_number TEXT NOT NULL,
    reason TEXT DEFAULT 'Bloqueo manual',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, normalized_number)
);

-- 8. Cola de moderación (reportes, comentarios y disputas)
CREATE TABLE IF NOT EXISTS public.moderation_queue (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    item_type TEXT NOT NULL CHECK (item_type IN ('REPORT', 'DISPUTE', 'BUSINESS', 'COMMENT')),
    item_id UUID NOT NULL,
    normalized_number TEXT,
    priority SMALLINT NOT NULL DEFAULT 1,
    status TEXT NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED', 'DISMISSED')),
    assigned_to UUID REFERENCES public.user_profiles(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_moderation_queue_status ON public.moderation_queue (status, priority DESC, created_at ASC);

-- 9. Historial de eventos de reputación (trazabilidad)
CREATE TABLE IF NOT EXISTS public.reputation_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    normalized_number TEXT NOT NULL REFERENCES public.phone_numbers(normalized_number) ON DELETE CASCADE,
    previous_score INTEGER,
    new_score INTEGER NOT NULL,
    previous_category TEXT,
    new_category TEXT NOT NULL,
    trigger_reason TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 10. Eventos de búsqueda agregados y anonimizados (sin PII)
CREATE TABLE IF NOT EXISTS public.search_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    normalized_number TEXT NOT NULL,
    country_code TEXT DEFAULT 'CO',
    searched_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_search_events_time ON public.search_events (searched_at DESC);

-- 11. Detección de abuso y rate limiting
CREATE TABLE IF NOT EXISTS public.abuse_detection (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES public.user_profiles(id) ON DELETE SET NULL,
    normalized_number TEXT,
    signal_type TEXT NOT NULL,
    severity SMALLINT NOT NULL DEFAULT 1 CHECK (severity BETWEEN 1 AND 5),
    details TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_abuse_detection_user ON public.abuse_detection (user_id, created_at DESC);

-- 12. Configuración global del sistema y registro de auditoría administrativa
CREATE TABLE IF NOT EXISTS public.application_settings (
    key TEXT PRIMARY KEY,
    value JSONB NOT NULL,
    updated_by UUID REFERENCES public.user_profiles(id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.admin_audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    admin_id UUID NOT NULL REFERENCES public.user_profiles(id),
    action TEXT NOT NULL,
    target_type TEXT NOT NULL,
    target_id TEXT NOT NULL,
    details JSONB DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Valores iniciales de configuración del sistema
INSERT INTO public.application_settings (key, value)
VALUES
    ('rate_limit_reports_per_hour', '{"max": 10}'::jsonb),
    ('min_unique_reporters_for_high_risk', '{"min": 3}'::jsonb),
    ('supported_countries', '["CO","MX","AR","CL","PE","EC","PA","CR"]'::jsonb)
ON CONFLICT (key) DO NOTHING;

-- Trigger automático para crear perfil al registrarse en auth.users
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    INSERT INTO public.user_profiles (id, display_name, role, trust_score)
    VALUES (NEW.id, split_part(COALESCE(NEW.email, 'usuario'), '@', 1), 'user', 50)
    ON CONFLICT (id) DO NOTHING;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION public.handle_new_user();
