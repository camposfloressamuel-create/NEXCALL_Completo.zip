// Supabase Edge Function (Deno): submit-report
// Validación y moderación en servidor antes de delegar a submit_report_safe.
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

const PROHIBITED = ["matar", "amenaza", "golpear", "secuestrar", "idiota", "imbecil", "malparido"];
const EMAIL_RE = /[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}/;
const ADDRESS_RE = /\b(calle|cll|carrera|cra|kr|avenida|av|transversal|diagonal|manzana)\s*#?\s*\d+/i;
const DOC_RE = /\b(cc|c\.c\.|cedula|cédula|nit|pasaporte)\s*[:#]?\s*\d{6,12}\b/i;

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    const authHeader = req.headers.get("Authorization");
    if (!authHeader) {
      return new Response(JSON.stringify({ error: "Autenticación requerida." }), {
        status: 401,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const body = await req.json();
    const number = String(body.normalized_number ?? "").trim();
    const country = String(body.country_code ?? "CO").trim();
    const category = String(body.category ?? "SPAM").trim();
    const comment = String(body.comment ?? "").trim();
    const isDispute = Boolean(body.is_dispute ?? false);

    const lower = comment.toLowerCase();
    if (
      comment.length > 280 ||
      PROHIBITED.some((w) => lower.includes(w)) ||
      EMAIL_RE.test(comment) ||
      ADDRESS_RE.test(comment) ||
      DOC_RE.test(comment)
    ) {
      return new Response(
        JSON.stringify({ error: "El comentario incumple las normas comunitarias o contiene datos personales." }),
        { status: 400, headers: { ...corsHeaders, "Content-Type": "application/json" } },
      );
    }

    const supabase = createClient(
      Deno.env.get("SUPABASE_URL") ?? "",
      Deno.env.get("SUPABASE_ANON_KEY") ?? "",
      { global: { headers: { Authorization: authHeader } } },
    );

    const { data, error } = await supabase.rpc("submit_report_safe", {
      p_normalized_number: number,
      p_country_code: country,
      p_category: category,
      p_comment: comment,
      p_is_dispute: isDispute,
    });

    if (error) {
      return new Response(JSON.stringify({ error: error.message }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    return new Response(JSON.stringify({ ok: true, data }), {
      status: 200,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  } catch (_err) {
    return new Response(JSON.stringify({ error: "Error procesando el reporte." }), {
      status: 500,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  }
});
