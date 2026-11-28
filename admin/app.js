// Panel Administrativo NEXCALL — Lógica conectada a Supabase Auth + RLS + RPC
(function () {
  let supabase = null;
  let currentAdminId = null;

  const loginView = document.getElementById("login-view");
  const appShell = document.getElementById("app-shell");
  const configWarning = document.getElementById("config-warning");
  const manualFields = document.getElementById("manual-supabase-fields");
  const loginForm = document.getElementById("login-form");
  const loginError = document.getElementById("login-error");
  const statusToast = document.getElementById("status-toast");

  function showToast(msg) {
    statusToast.textContent = msg;
    statusToast.classList.remove("hidden");
    setTimeout(() => statusToast.classList.add("hidden"), 3500);
  }

  function escapeHtml(str) {
    return String(str ?? "")
      .replaceAll("&", "&amp;")
      .replaceAll("<", "&lt;")
      .replaceAll(">", "&gt;")
      .replaceAll('"', "&quot;");
  }

  function initClientFromConfig() {
    const cfg = window.NEXCALL_ADMIN_CONFIG;
    if (cfg && cfg.SUPABASE_URL && cfg.SUPABASE_ANON_KEY) {
      supabase = window.supabase.createClient(cfg.SUPABASE_URL, cfg.SUPABASE_ANON_KEY);
      return true;
    }
    configWarning.classList.remove("hidden");
    manualFields.classList.remove("hidden");
    return false;
  }

  initClientFromConfig();

  // Navegación por pestañas
  document.querySelectorAll(".nav-item").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll(".nav-item").forEach((b) => b.classList.remove("active"));
      document.querySelectorAll(".tab-panel").forEach((p) => p.classList.remove("active"));
      btn.classList.add("active");
      const tab = btn.dataset.tab;
      document.getElementById(`tab-${tab}`).classList.add("active");
      document.getElementById("view-title").textContent = btn.textContent;
    });
  });

  loginForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    loginError.classList.add("hidden");

    if (!supabase) {
      const url = document.getElementById("supabase-url").value.trim();
      const key = document.getElementById("supabase-key").value.trim();
      if (!url || !key) {
        loginError.textContent = "Debes ingresar la URL y la Anon Key de Supabase.";
        loginError.classList.remove("hidden");
        return;
      }
      supabase = window.supabase.createClient(url, key);
    }

    const email = document.getElementById("admin-email").value.trim();
    const password = document.getElementById("admin-password").value;

    const { data, error } = await supabase.auth.signInWithPassword({ email, password });
    if (error || !data.user) {
      loginError.textContent = "Credenciales inválidas o error de conexión.";
      loginError.classList.remove("hidden");
      return;
    }

    // Verificación estricta de rol en user_profiles
    const { data: profile, error: profErr } = await supabase
      .from("user_profiles")
      .select("role, display_name, is_suspended")
      .eq("id", data.user.id)
      .single();

    if (profErr || !profile || !["admin", "moderator"].includes(profile.role) || profile.is_suspended) {
      await supabase.auth.signOut();
      loginError.textContent = "Acceso denegado: tu cuenta no tiene privilegios de administrador o moderador.";
      loginError.classList.remove("hidden");
      return;
    }

    currentAdminId = data.user.id;
    document.getElementById("admin-badge").textContent = `${profile.display_name || email} (${profile.role})`;
    loginView.classList.add("hidden");
    appShell.classList.remove("hidden");
    await loadAllData();
  });

  document.getElementById("logout-btn").addEventListener("click", async () => {
    if (supabase) await supabase.auth.signOut();
    appShell.classList.add("hidden");
    loginView.classList.remove("hidden");
  });

  document.getElementById("refresh-all-btn").addEventListener("click", () => loadAllData());

  async function logAdminAction(action, targetType, targetId, details) {
    await supabase.from("admin_audit_logs").insert({
      admin_id: currentAdminId,
      action,
      target_type: targetType,
      target_id: String(targetId),
      details: details || {},
    });
  }

  async function loadAllData() {
    const [numbersRes, reportsRes, bizRes, usersRes, auditRes, settingsRes] = await Promise.all([
      supabase.from("phone_numbers").select("*").order("total_reports", { ascending: false }).limit(50),
      supabase.from("reports").select("*").order("created_at", { ascending: false }).limit(80),
      supabase.from("businesses").select("*").order("created_at", { ascending: false }).limit(50),
      supabase.from("user_profiles").select("*").order("created_at", { ascending: false }).limit(50),
      supabase.from("admin_audit_logs").select("*").order("created_at", { ascending: false }).limit(50),
      supabase.from("application_settings").select("*").order("key", { ascending: true }),
    ]);

    const numbers = numbersRes.data || [];
    const reports = reportsRes.data || [];
    const businesses = bizRes.data || [];
    const users = usersRes.data || [];
    const audits = auditRes.data || [];
    const settings = settingsRes.data || [];

    // KPIs
    document.getElementById("kpi-pending").textContent = reports.filter((r) => r.status === "PENDING").length;
    document.getElementById("kpi-approved").textContent = reports.filter((r) => r.status === "APPROVED").length;
    document.getElementById("kpi-rejected").textContent = reports.filter((r) => r.status === "REJECTED").length;
    document.getElementById("kpi-biz-pending").textContent = businesses.filter((b) => b.verification_status === "PENDING").length;

    // Top numbers
    document.getElementById("top-numbers-body").innerHTML = numbers.slice(0, 15).map((n) => `
      <tr>
        <td><strong>${escapeHtml(n.normalized_number)}</strong></td>
        <td>${escapeHtml(n.category)}</td>
        <td><span class="badge ${n.risk_score >= 60 ? "badge-red" : n.risk_score >= 25 ? "badge-amber" : "badge-emerald"}">${n.risk_score}/100</span></td>
        <td>${n.total_reports}</td>
        <td>${escapeHtml(n.verification_status)}</td>
      </tr>
    `).join("") || "<tr><td colspan='5' class='muted'>Sin registros todavía.</td></tr>";

    // Reports & Disputes
    const normalReports = reports.filter((r) => !r.is_dispute);
    const disputes = reports.filter((r) => r.is_dispute);

    document.getElementById("reports-body").innerHTML = normalReports.map((r) => `
      <tr>
        <td>${escapeHtml(r.normalized_number)}</td>
        <td>${escapeHtml(r.category)}</td>
        <td>${escapeHtml(r.comment || "—")}</td>
        <td><span class="badge ${r.status === "APPROVED" ? "badge-emerald" : r.status === "REJECTED" ? "badge-red" : "badge-amber"}">${escapeHtml(r.status)}</span></td>
        <td>
          <button class="btn btn-primary btn-sm" onclick="window.__nexcallModerate('${r.id}','APPROVED')">Aprobar</button>
          <button class="btn btn-danger btn-sm" onclick="window.__nexcallModerate('${r.id}','REJECTED')">Rechazar</button>
          <button class="btn btn-secondary btn-sm" onclick="window.__nexcallClearComment('${r.id}')">Borrar texto</button>
        </td>
      </tr>
    `).join("") || "<tr><td colspan='5' class='muted'>No hay reportes registrados.</td></tr>";

    document.getElementById("disputes-body").innerHTML = disputes.map((d) => `
      <tr>
        <td>${escapeHtml(d.normalized_number)}</td>
        <td>${escapeHtml(d.category)}</td>
        <td>${escapeHtml(d.comment || "—")}</td>
        <td>${escapeHtml(d.status)}</td>
        <td>
          <button class="btn btn-primary btn-sm" onclick="window.__nexcallModerate('${d.id}','APPROVED')">Aceptar disputa</button>
          <button class="btn btn-danger btn-sm" onclick="window.__nexcallModerate('${d.id}','REJECTED')">Desestimar</button>
        </td>
      </tr>
    `).join("") || "<tr><td colspan='5' class='muted'>No hay disputas pendientes.</td></tr>";

    // Numbers management
    document.getElementById("numbers-body").innerHTML = numbers.map((n) => `
      <tr>
        <td>${escapeHtml(n.normalized_number)}</td>
        <td>${escapeHtml(n.country_code)}</td>
        <td>${escapeHtml(n.category)}</td>
        <td>${n.risk_score}/100</td>
        <td>
          <button class="btn btn-secondary btn-sm" onclick="window.__nexcallRecalc('${escapeHtml(n.normalized_number)}')">Recalcular</button>
          <button class="btn btn-primary btn-sm" onclick="window.__nexcallMarkSafe('${escapeHtml(n.normalized_number)}')">Marcar verificado</button>
        </td>
      </tr>
    `).join("") || "<tr><td colspan='5' class='muted'>Sin números registrados.</td></tr>";

    // Businesses
    document.getElementById("businesses-body").innerHTML = businesses.map((b) => `
      <tr>
        <td><strong>${escapeHtml(b.trade_name)}</strong></td>
        <td>${escapeHtml(b.normalized_number)}</td>
        <td>${escapeHtml(b.category)}</td>
        <td><span class="badge ${b.verification_status === "VERIFIED" ? "badge-emerald" : "badge-amber"}">${escapeHtml(b.verification_status)}</span></td>
        <td>
          <button class="btn btn-primary btn-sm" onclick="window.__nexcallVerifyBiz('${b.id}','VERIFIED','${escapeHtml(b.normalized_number)}','${escapeHtml(b.trade_name)}')">Verificar</button>
          <button class="btn btn-danger btn-sm" onclick="window.__nexcallVerifyBiz('${b.id}','UNVERIFIED','${escapeHtml(b.normalized_number)}','${escapeHtml(b.trade_name)}')">Rechazar</button>
        </td>
      </tr>
    `).join("") || "<tr><td colspan='5' class='muted'>Sin empresas en el directorio.</td></tr>";

    // Users
    document.getElementById("users-body").innerHTML = users.map((u) => `
      <tr>
        <td>${escapeHtml(u.display_name || u.id)}</td>
        <td>${escapeHtml(u.role)}</td>
        <td>${u.trust_score}/100</td>
        <td>${u.is_suspended ? "<span class='badge badge-red'>Suspendido</span>" : "<span class='badge badge-emerald'>Activo</span>"}</td>
        <td>
          <button class="btn ${u.is_suspended ? "btn-primary" : "btn-danger"} btn-sm" onclick="window.__nexcallToggleSuspend('${u.id}', ${!u.is_suspended})">
            ${u.is_suspended ? "Reactivar" : "Suspender"}
          </button>
        </td>
      </tr>
    `).join("");

    // Audit log
    document.getElementById("audit-body").innerHTML = audits.map((a) => `
      <tr>
        <td>${new Date(a.created_at).toLocaleString("es-CO")}</td>
        <td><code>${escapeHtml(a.action)}</code></td>
        <td>${escapeHtml(a.target_type)}: ${escapeHtml(a.target_id)}</td>
        <td><code>${escapeHtml(JSON.stringify(a.details || {}))}</code></td>
      </tr>
    `).join("") || "<tr><td colspan='4' class='muted'>Sin eventos de auditoría aún.</td></tr>";

    // Settings
    document.getElementById("settings-list").innerHTML = settings.map((s) => `
      <div class="kpi-card">
        <span>${escapeHtml(s.key)}</span>
        <code>${escapeHtml(JSON.stringify(s.value))}</code>
      </div>
    `).join("");
  }

  // Acciones administrativas expuestas de forma controlada
  window.__nexcallModerate = async (reportId, status) => {
    const { error } = await supabase.rpc("moderate_report", {
      p_report_id: reportId,
      p_new_status: status,
      p_note: `Moderado desde panel web (${status})`,
    });
    if (error) return showToast("Error: " + error.message);
    showToast(`Reporte marcado como ${status}`);
    await loadAllData();
  };

  window.__nexcallClearComment = async (reportId) => {
    await supabase.from("reports").update({ comment: "[Comentario retirado por moderación]" }).eq("id", reportId);
    await logAdminAction("REMOVE_COMMENT", "REPORT", reportId, {});
    showToast("Comentario retirado.");
    await loadAllData();
  };

  window.__nexcallRecalc = async (number) => {
    await supabase.rpc("recalculate_phone_reputation", { p_normalized_number: number });
    await logAdminAction("RECALCULATE_REPUTATION", "PHONE", number, {});
    showToast(`Reputación recalculada para ${number}`);
    await loadAllData();
  };

  window.__nexcallMarkSafe = async (number) => {
    await supabase.from("phone_numbers").update({
      verification_status: "VERIFIED",
      category: "VERIFIED_BUSINESS",
      risk_score: 5,
      reputation_label: "Empresa verificada",
    }).eq("normalized_number", number);
    await logAdminAction("MARK_NUMBER_VERIFIED", "PHONE", number, {});
    showToast(`Número ${number} marcado como verificado.`);
    await loadAllData();
  };

  window.__nexcallVerifyBiz = async (bizId, status, number, tradeName) => {
    await supabase.from("businesses").update({ verification_status: status }).eq("id", bizId);
    if (status === "VERIFIED") {
      await supabase.from("phone_numbers").upsert({
        normalized_number: number,
        category: "VERIFIED_BUSINESS",
        verification_status: "VERIFIED",
        business_name: tradeName,
        risk_score: 5,
        confidence: 0.95,
        reputation_label: "Empresa verificada",
      });
    }
    await logAdminAction("VERIFY_BUSINESS_" + status, "BUSINESS", bizId, { number, tradeName });
    showToast(`Empresa actualizada a ${status}.`);
    await loadAllData();
  };

  window.__nexcallToggleSuspend = async (userId, suspend) => {
    await supabase.from("user_profiles").update({
      is_suspended: suspend,
      suspension_reason: suspend ? "Suspendido por moderación antiabuso" : null,
    }).eq("id", userId);
    await logAdminAction(suspend ? "SUSPEND_USER" : "UNSUSPEND_USER", "USER", userId, {});
    showToast(suspend ? "Usuario suspendido." : "Usuario reactivado.");
    await loadAllData();
  };
})();
