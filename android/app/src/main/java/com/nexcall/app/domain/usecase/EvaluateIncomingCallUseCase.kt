package com.nexcall.app.domain.usecase

import com.nexcall.app.domain.model.CallCategory
import com.nexcall.app.domain.model.PhoneReputationProfile
import com.nexcall.app.domain.model.ProtectionMode
import com.nexcall.app.domain.model.ScreeningAction

/**
 * Reglas determinísticas de evaluación de llamadas entrantes.
 * Respeta excepciones de contactos locales, lista de confianza, lista manual de bloqueados,
 * y los 4 modos de protección configurables sin bloquear por evidencia insuficiente.
 */
class EvaluateIncomingCallUseCase {

    data class ScreeningSettings(
        val protectionMode: ProtectionMode,
        val allowLocalContacts: Boolean,
        val blockHighConfidenceSpam: Boolean,
        val silenceSuspiciousCalls: Boolean,
        val customBlockedCategories: Set<CallCategory>,
        val customRiskThreshold: Int
    )

    data class ScreeningDecision(
        val action: ScreeningAction,
        val shouldDisallowCall: Boolean,
        val shouldRejectCall: Boolean,
        val shouldSilenceCall: Boolean,
        val shouldSkipCallLog: Boolean,
        val shouldSkipNotification: Boolean,
        val reasonEs: String
    )

    fun evaluate(
        profile: PhoneReputationProfile?,
        isLocalContact: Boolean,
        isTrustedNumber: Boolean,
        isManuallyBlocked: Boolean,
        settings: ScreeningSettings
    ): ScreeningDecision {
        // 1. Lista de confianza / excepciones siempre tiene prioridad máxima
        if (isTrustedNumber) {
            return allow("Número en tu lista de permitidos")
        }

        // 2. Contactos locales permitidos si el usuario activó esa excepción
        if (settings.allowLocalContacts && isLocalContact) {
            return allow("Contacto guardado localmente en tu dispositivo")
        }

        // 3. Bloqueo manual del usuario siempre se respeta
        if (isManuallyBlocked) {
            return block("Número bloqueado manualmente por ti")
        }

        // 4. Sin perfil disponible (sin conexión o sin registros): nunca bloquear por falta de datos
        if (profile == null || !profile.isRegisteredInDatabase ||
            profile.category == CallCategory.INSUFFICIENT_INFO ||
            profile.category == CallCategory.UNKNOWN
        ) {
            return allow("Sin información suficiente; llamada permitida")
        }

        // 5. Empresas verificadas o números conocidos: permitir
        if (profile.category == CallCategory.VERIFIED_BUSINESS ||
            profile.category == CallCategory.KNOWN ||
            profile.category == CallCategory.CUSTOMER_SERVICE
        ) {
            return allow(profile.businessName ?: profile.category.labelEs)
        }

        // Evitar bloqueos automáticos con evidencia insuficiente (< 2 reportes o baja confianza)
        val hasSufficientEvidence = profile.totalReports >= 2 && profile.confidence >= 0.35

        return when (settings.protectionMode) {
            ProtectionMode.INFORMATIVE -> {
                ScreeningDecision(
                    action = if (profile.riskScore >= 40) ScreeningAction.WARNED else ScreeningAction.ALLOWED,
                    shouldDisallowCall = false,
                    shouldRejectCall = false,
                    shouldSilenceCall = false,
                    shouldSkipCallLog = false,
                    shouldSkipNotification = false,
                    reasonEs = "Modo informativo: ${profile.category.labelEs} (riesgo ${profile.riskScore}/100)"
                )
            }

            ProtectionMode.MODERATE -> {
                if (hasSufficientEvidence &&
                    profile.category == CallCategory.CONFIRMED_FRAUD &&
                    profile.riskScore >= 80
                ) {
                    silence("Fraude confirmado por reportes confiables (riesgo ${profile.riskScore}/100)")
                } else if (profile.riskScore >= 40) {
                    warn("Posible llamada sospechosa: ${profile.category.labelEs}")
                } else {
                    allow("Riesgo bajo o moderado")
                }
            }

            ProtectionMode.ADVANCED -> {
                if (hasSufficientEvidence &&
                    settings.blockHighConfidenceSpam &&
                    (profile.category == CallCategory.CONFIRMED_FRAUD ||
                        profile.category == CallCategory.POSSIBLE_SCAM ||
                        profile.category == CallCategory.IMPERSONATION ||
                        profile.category == CallCategory.SPAM) &&
                    profile.riskScore >= 70 &&
                    profile.confidence >= 0.50
                ) {
                    block("Bloqueado por protección avanzada: ${profile.category.labelEs} (${profile.riskScore}/100)")
                } else if (hasSufficientEvidence &&
                    settings.silenceSuspiciousCalls &&
                    profile.riskScore >= 45
                ) {
                    silence("Silenciado por riesgo elevado: ${profile.category.labelEs}")
                } else if (profile.riskScore >= 30) {
                    warn("Advertencia: ${profile.category.labelEs}")
                } else {
                    allow("Llamada permitida")
                }
            }

            ProtectionMode.CUSTOM -> {
                val categoryMatched = profile.category in settings.customBlockedCategories
                val thresholdReached = profile.riskScore >= settings.customRiskThreshold
                if (hasSufficientEvidence && (categoryMatched || thresholdReached)) {
                    if (settings.silenceSuspiciousCalls && profile.riskScore < 80) {
                        silence("Silenciado por regla personalizada (${profile.category.labelEs})")
                    } else {
                        block("Bloqueado por regla personalizada (${profile.category.labelEs}, riesgo ${profile.riskScore}/100)")
                    }
                } else if (profile.riskScore >= 35) {
                    warn("Advertencia personalizada: ${profile.category.labelEs}")
                } else {
                    allow("Llamada permitida según tus reglas")
                }
            }
        }
    }

    private fun allow(reason: String) = ScreeningDecision(
        action = ScreeningAction.ALLOWED,
        shouldDisallowCall = false,
        shouldRejectCall = false,
        shouldSilenceCall = false,
        shouldSkipCallLog = false,
        shouldSkipNotification = false,
        reasonEs = reason
    )

    private fun warn(reason: String) = ScreeningDecision(
        action = ScreeningAction.WARNED,
        shouldDisallowCall = false,
        shouldRejectCall = false,
        shouldSilenceCall = false,
        shouldSkipCallLog = false,
        shouldSkipNotification = false,
        reasonEs = reason
    )

    private fun silence(reason: String) = ScreeningDecision(
        action = ScreeningAction.SILENCED,
        shouldDisallowCall = false,
        shouldRejectCall = false,
        shouldSilenceCall = true,
        shouldSkipCallLog = false,
        shouldSkipNotification = false,
        reasonEs = reason
    )

    private fun block(reason: String) = ScreeningDecision(
        action = ScreeningAction.BLOCKED,
        shouldDisallowCall = true,
        shouldRejectCall = true,
        shouldSilenceCall = true,
        shouldSkipCallLog = false,
        shouldSkipNotification = false,
        reasonEs = reason
    )
}
