// Supabase Edge Function (Deno): lookup-number
// Consulta inversa pública con registro anonimizado y respuesta rápida.
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    const url = new URL(req.url);
    const number = (url.searchParams.get("number") ?? "").trim();
    if (!number || !/^\+[1-9][0-9]{6,14}$/.test(number)) {
      return new Response(
        JSON.stringify({ error: "Parámetro 'number' debe estar en formato E.164 (ej. +573001234567)." }),
        { status: 400, headers: { ...corsHeaders, "Content-Type": "application/json" } },
      );
    }

    const supabase = createClient(
      Deno.env.get("SUPABASE_URL") ?? "",
      Deno.env.get("SUPABASE_ANON_KEY") ?? "",
    );

    const { data: phone } = await supabase
      .from("phone_numbers")
      .select("*")
      .eq("normalized_number", number)
      .maybeSingle();

    const { data: comments } = await supabase
      .from("reports")
      .select("id, category, comment, status, created_at")
      .eq("normalized_number", number)
      .eq("status", "APPROVED")
      .order("created_at", { ascending: false })
      .limit(15);

    const { data: business } = await supabase
      .from("businesses")
      .select("id, trade_name, category, description, website, schedule, verification_status")
      .eq("normalized_number", number)
      .maybeSingle();

    return new Response(
      JSON.stringify({
        found: Boolean(phone || business),
        phone: phone ?? null,
        business: business ?? null,
        comments: comments ?? [],
      }),
      { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } },
    );
  } catch (_err) {
    return new Response(
      JSON.stringify({ error: "Error interno al consultar reputación." }),
      { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } },
    );
  }
});
