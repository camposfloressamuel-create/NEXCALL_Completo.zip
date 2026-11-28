package com.nexcall.app.telecom

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.Connection
import com.nexcall.app.NexcallApplication
import com.nexcall.app.data.local.CallHistoryEntity
import com.nexcall.app.domain.model.ScreeningAction
import com.nexcall.app.domain.usecase.EvaluateIncomingCallUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Implementación oficial del servicio CallScreeningService de Android (API 29+).
 *
 * Respeta estrictamente los límites de Android:
 * - No intercepta ni graba audio de llamadas.
 * - Responde rápidamente dentro del tiempo permitido por Telecom API.
 * - Consulta caché local primero y nunca bloquea una llamada por falta de internet.
 */
class NexcallCallScreeningService : CallScreeningService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onScreenCall(callDetails: Call.Details) {
        // Solo evaluar llamadas entrantes
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val rawNumber = callDetails.handle?.schemeSpecificPart.orEmpty()
        if (rawNumber.isBlank()) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val app = application as? NexcallApplication
        if (app == null) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val container = app.container
        serviceScope.launch {
            try {
                val prefs = container.settingsDataStore.getCurrent()
                val profile = container.phoneRepository.lookupForScreening(
                    rawNumber = rawNumber,
                    allowRemote = prefs.remoteLookupDuringCalls,
                    remoteTimeoutMs = 1800L
                )

                val isLocalContact = if (prefs.allowLocalContacts) {
                    container.protectionStatusChecker.isNumberInLocalContacts(rawNumber)
                } else {
                    false
                }

                val decision = container.evaluateIncomingCallUseCase.evaluate(
                    profile = profile,
                    isLocalContact = isLocalContact,
                    isTrustedNumber = profile.isTrustedLocally,
                    isManuallyBlocked = profile.isBlockedLocally,
                    settings = EvaluateIncomingCallUseCase.ScreeningSettings(
                        protectionMode = prefs.protectionMode,
                        allowLocalContacts = prefs.allowLocalContacts,
                        blockHighConfidenceSpam = prefs.blockHighConfidenceSpam,
                        silenceSuspiciousCalls = prefs.silenceSuspiciousCalls,
                        customBlockedCategories = prefs.customBlockedCategories,
                        customRiskThreshold = prefs.customRiskThreshold
                    )
                )

                val response = CallResponse.Builder()
                    .setDisallowCall(decision.shouldDisallowCall)
                    .setRejectCall(decision.shouldRejectCall)
                    .setSilenceCall(decision.shouldSilenceCall)
                    .setSkipCallLog(decision.shouldSkipCallLog)
                    .setSkipNotification(decision.shouldSkipNotification)
                    .build()

                respondToCall(callDetails, response)

                // Registrar evento en historial local (solo llamadas evaluadas por NEXCALL)
                val verificationStatusLabel = extractVerificationStatus(callDetails)
                container.phoneRepository.recordCallHistory(
                    CallHistoryEntity(
                        normalizedNumber = profile.normalizedNumber,
                        displayNumber = profile.displayNumber,
                        category = profile.category.code,
                        riskScore = profile.riskScore,
                        reportCount = profile.totalReports,
                        screeningAction = decision.action.code,
                        reasonEs = decision.reasonEs,
                        callerVerificationStatus = verificationStatusLabel
                    )
                )

                // Notificación discreta si se bloqueó, silenció o advirtió
                if (decision.action != ScreeningAction.ALLOWED) {
                    val title = when (decision.action) {
                        ScreeningAction.BLOCKED -> "Llamada bloqueada: ${profile.displayNumber}"
                        ScreeningAction.SILENCED -> "Llamada silenciada: ${profile.displayNumber}"
                        ScreeningAction.WARNED -> "Posible llamada sospechosa: ${profile.displayNumber}"
                        ScreeningAction.ALLOWED -> "Llamada identificada"
                    }
                    container.notifier.notifyCallEvent(
                        title = title,
                        body = "${profile.category.labelEs} · Riesgo estimado ${profile.riskScore}/100. ${decision.reasonEs}",
                        enabled = prefs.notificationsEnabled
                    )
                }
            } catch (_: Exception) {
                // Ante cualquier fallo inesperado, nunca bloquear la llamada del usuario
                respondToCall(callDetails, CallResponse.Builder().build())
            }
        }
    }

    private fun extractVerificationStatus(callDetails: Call.Details): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            when (callDetails.callerNumberVerificationStatus) {
                Connection.VERIFICATION_STATUS_PASSED -> "Verificado por operador (STIR/SHAKEN)"
                Connection.VERIFICATION_STATUS_FAILED -> "Verificación de operador fallida"
                else -> "No verificado por operador"
            }
        } else {
            "No disponible en esta versión de Android"
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
