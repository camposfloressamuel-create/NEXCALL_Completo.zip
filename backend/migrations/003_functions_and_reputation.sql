-- ============================================================================
-- NEXCALL — Migración 003: Funciones PostgreSQL de reputación, anti-abuso y moderación
-- ============================================================================

-- 1. Recalcular reputación y riesgo (0-100) con regla anti-manipulación
CREATE OR REPLACE FUNCTION public.recalculate_phone_reputation(p_normalized_number TEXT)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_total INTEGER;
    v_unique_reporters INTEGER;
    v_recent INTEGER;
    v_confirmed INTEGER;
    v_rejected INTEGER;
    v_disputes INTEGER;
    v_avg_trust NUMERIC;
    v_dominant_cat TEXT;
    v_score INTEGER;
    v_confidence NUMERIC(4,3);
    v_label TEXT;
    v_ver_status TEXT;
    v_prev_score INTEGER;
    v_prev_cat TEXT;
BEGIN
    SELECT verification_status, risk_score, category
      INTO v_ver_status, v_prev_score, v_prev_cat
      FROM public.phone_numbers
     WHERE normalized_number = p_normalized_number;

    SELECT
        COUNT(*) FILTER (WHERE is_dispute = FALSE AND status IN ('PENDING', 'APPROVED')),
        COUNT(DISTINCT reporter_id) FILTER (WHERE is_dispute = FALSE AND status IN ('PENDING', 'APPROVED')),
        COUNT(*) FILTER (WHERE is_dispute = FALSE AND status IN ('PENDING', 'APPROVED') AND created_at >= NOW() - INTERVAL '30 days'),
        COUNT(*) FILTER (WHERE is_dispute = FALSE AND status = 'APPROVED'),
        COUNT(*) FILTER (WHERE status = 'REJECTED'),
        COUNT(*) FILTER (WHERE is_dispute = TRUE AND status IN ('PENDING', 'APPROVED'))
    INTO v_total, v_unique_reporters, v_recent, v_confirmed, v_rejected, v_disputes
    FROM public.reports
    WHERE normalized_number = p_normalized_number;

    SELECT COALESCE(AVG(up.trust_score), 50)
      INTO v_avg_trust
      FROM public.reports r
      JOIN public.user_profiles up ON up.id = r.reporter_id
     WHERE r.normalized_number = p_normalized_number
       AND r.status IN ('PENDING', 'APPROVED');

    SELECT category
      INTO v_dominant_cat
      FROM public.reports
     WHERE normalized_number = p_normalized_number
       AND is_dispute = FALSE
       AND status IN ('PENDING', 'APPROVED')
     GROUP BY category
     ORDER BY COUNT(*) DESC
     LIMIT 1;

    v_dominant_cat := COALESCE(v_dominant_cat, 'INSUFFICIENT_INFO');

    IF v_ver_status = 'VERIFIED' AND v_confirmed = 0 AND v_recent < 5 THEN
        v_score := 5;
        v_confidence := 0.950;
        v_dominant_cat := 'VERIFIED_BUSINESS';
        v_label := 'Empresa verificada';
    ELSIF v_total = 0 THEN
        v_score := 0;
        v_confidence := 0.000;
        v_dominant_cat := 'INSUFFICIENT_INFO';
        v_label := 'Sin información suficiente';
    ELSE
        v_score := ROUND(
            (
                CASE v_dominant_cat
                    WHEN 'CONFIRMED_FRAUD' THEN 34
                    WHEN 'POSSIBLE_SCAM' THEN 28
                    WHEN 'IMPERSONATION' THEN 28
                    WHEN 'SPAM' THEN 20
                    WHEN 'REPETITIVE_CALLS' THEN 20
                    WHEN 'DEBT_COLLECTION' THEN 16
                    WHEN 'TELEMARKETING' THEN 14
                    WHEN 'ADVERTISING' THEN 14
                    WHEN 'SURVEY' THEN 10
                    ELSE 4
                END
                + (LN(1 + GREATEST(v_unique_reporters, 1)) * 14.5)
                + (LN(1 + v_total) * 6.5)
                + ((v_recent::NUMERIC / GREATEST(v_total, 1)) * 14.0)
            ) * (0.5 + (v_avg_trust / 100.0) * 0.75)
            + LEAST(v_confirmed * 8, 24)
            - LEAST(v_disputes * 7, 25)
        );

        -- Regla anti-manipulación: 1 solo reportante nunca genera riesgo alto ni fraude confirmado
        IF v_unique_reporters <= 1 AND v_confirmed = 0 THEN
            v_score := LEAST(v_score, 34);
            IF v_dominant_cat IN ('CONFIRMED_FRAUD', 'POSSIBLE_SCAM', 'IMPERSONATION') THEN
                v_dominant_cat := 'SPAM';
            END IF;
        ELSIF v_dominant_cat = 'CONFIRMED_FRAUD' AND (v_confirmed < 2 OR v_unique_reporters < 3) THEN
            v_dominant_cat := 'POSSIBLE_SCAM';
        END IF;

        v_score := GREATEST(0, LEAST(100, v_score));
        v_confidence := LEAST(0.990, GREATEST(0.050, (v_unique_reporters::NUMERIC / 8.0) * 0.65 + (v_total::NUMERIC / 15.0) * 0.25));
        v_label := CASE
            WHEN v_score >= 80 THEN 'Riesgo muy alto estimado por múltiples reportes'
            WHEN v_score >= 60 THEN 'Riesgo alto estimado por actividad sospechosa'
            WHEN v_score >= 40 THEN 'Precaución: reportes comunitarios frecuentes'
            WHEN v_score >= 20 THEN 'Advertencia moderada (evidencia preliminar)'
            ELSE 'Sin alertas relevantes recientes'
        END;
    END IF;

    UPDATE public.phone_numbers
       SET category = v_dominant_cat,
           risk_score = v_score,
           confidence = v_confidence,
           reputation_label = v_label,
           total_reports = v_total,
           recent_reports = v_recent,
           confirmed_reports = v_confirmed,
           rejected_reports = v_rejected,
           dispute_count = v_disputes,
           last_activity_at = NOW(),
           updated_at = NOW()
     WHERE normalized_number = p_normalized_number;

    IF v_prev_score IS DISTINCT FROM v_score OR v_prev_cat IS DISTINCT FROM v_dominant_cat THEN
        INSERT INTO public.reputation_events (
            normalized_number, previous_score, new_score, previous_category, new_category, trigger_reason
        ) VALUES (
            p_normalized_number, v_prev_score, v_score, v_prev_cat, v_dominant_cat, 'recalculate_phone_reputation'
        );
    END IF;
END;
$$;

-- 2. Enviar reporte comunitario con rate limiting, anti-abuso y validación en servidor
CREATE OR REPLACE FUNCTION public.submit_report_safe(
    p_normalized_number TEXT,
    p_country_code TEXT DEFAULT 'CO',
    p_category TEXT DEFAULT 'SPAM',
    p_comment TEXT DEFAULT '',
    p_is_dispute BOOLEAN DEFAULT FALSE
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_suspended BOOLEAN;
    v_recent_hour_count INTEGER;
    v_clean_comment TEXT := trim(COALESCE(p_comment, ''));
    v_report_id UUID;
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Autenticación requerida para publicar reportes comunitarios.';
    END IF;

    SELECT is_suspended INTO v_suspended FROM public.user_profiles WHERE id = v_uid;
    IF COALESCE(v_suspended, FALSE) THEN
        RAISE EXCEPTION 'Tu cuenta tiene suspendidas temporalmente las contribuciones comunitarias.';
    END IF;

    IF p_normalized_number !~ '^\+[1-9][0-9]{6,14}$' AND p_normalized_number !~ '^SHORT:[A-Z]{2}:[0-9]{3,6}$' THEN
        RAISE EXCEPTION 'Formato de número telefónico inválido.';
    END IF;

    IF char_length(v_clean_comment) > 280 THEN
        RAISE EXCEPTION 'El comentario excede los 280 caracteres permitidos.';
    END IF;

    -- Rate limit: máximo 10 reportes por hora por usuario
    SELECT COUNT(*) INTO v_recent_hour_count
      FROM public.reports
     WHERE reporter_id = v_uid
       AND created_at >= NOW() - INTERVAL '1 hour';

    IF v_recent_hour_count >= 10 THEN
        INSERT INTO public.abuse_detection (user_id, normalized_number, signal_type, severity, details)
        VALUES (v_uid, p_normalized_number, 'RATE_LIMIT_EXCEEDED', 3, 'Más de 10 reportes en 1 hora');
        RAISE EXCEPTION 'Has alcanzado el límite horario de reportes. Intenta más tarde.';
    END IF;

    -- Asegurar registro del número
    INSERT INTO public.phone_numbers (normalized_number, country_code)
    VALUES (p_normalized_number, COALESCE(p_country_code, 'CO'))
    ON CONFLICT (normalized_number) DO NOTHING;

    INSERT INTO public.reports (normalized_number, reporter_id, category, comment, is_dispute, status)
    VALUES (p_normalized_number, v_uid, p_category, v_clean_comment, p_is_dispute, 'PENDING')
    RETURNING id INTO v_report_id;

    INSERT INTO public.moderation_queue (item_type, item_id, normalized_number, priority)
    VALUES (CASE WHEN p_is_dispute THEN 'DISPUTE' ELSE 'REPORT' END, v_report_id, p_normalized_number, CASE WHEN p_is_dispute THEN 2 ELSE 1 END);

    PERFORM public.recalculate_phone_reputation(p_normalized_number);

    RETURN jsonb_build_object('report_id', v_report_id, 'status', 'PENDING');
END;
$$;

-- 3. Moderación administrativa (aprobar/rechazar reportes con auditoría)
CREATE OR REPLACE FUNCTION public.moderate_report(
    p_report_id UUID,
    p_new_status TEXT,
    p_note TEXT DEFAULT NULL
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_number TEXT;
BEGIN
    IF NOT public.is_admin_or_moderator() THEN
        RAISE EXCEPTION 'Acceso denegado: se requieren privilegios de moderador o administrador.';
    END IF;

    IF p_new_status NOT IN ('APPROVED', 'REJECTED') THEN
        RAISE EXCEPTION 'Estado de moderación inválido.';
    END IF;

    UPDATE public.reports
       SET status = p_new_status,
           moderator_note = p_note,
           reviewed_by = auth.uid(),
           reviewed_at = NOW(),
           updated_at = NOW()
     WHERE id = p_report_id
     RETURNING normalized_number INTO v_number;

    UPDATE public.moderation_queue
       SET status = 'RESOLVED',
           assigned_to = auth.uid(),
           resolved_at = NOW()
     WHERE item_id = p_report_id;

    INSERT INTO public.admin_audit_logs (admin_id, action, target_type, target_id, details)
    VALUES (auth.uid(), 'MODERATE_REPORT_' || p_new_status, 'REPORT', p_report_id::TEXT, jsonb_build_object('note', p_note));

    IF v_number IS NOT NULL THEN
        PERFORM public.recalculate_phone_reputation(v_number);
    END IF;
END;
$$;

-- 4. Solicitud de eliminación de cuenta (Ley 1581 de 2012)
CREATE OR REPLACE FUNCTION public.request_account_deletion()
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Sesión requerida.';
    END IF;

    DELETE FROM public.blocked_numbers WHERE user_id = v_uid;
    UPDATE public.user_profiles
       SET deletion_requested_at = NOW(),
           display_name = 'Usuario eliminado',
           updated_at = NOW()
     WHERE id = v_uid;
END;
$$;
