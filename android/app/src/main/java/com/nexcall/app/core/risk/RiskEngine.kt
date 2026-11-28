package com.nexcall.app.core.risk

import com.nexcall.app.domain.model.CallCategory
import com.nexcall.app.domain.model.RiskLevel
import com.nexcall.app.domain.model.VerificationStatus
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Motor determinístico de evaluación de riesgo y reputación (0 a 100).
 *
 * Reglas de integridad:
 * - Un solo usuario nunca genera automáticamente una clasificación definitiva de fraude o riesgo alto.
 * - Combina volumen, diversidad de reportantes únicos, frescura, consistencia de categoría,
 *   reputación promedio de los contribuyentes, confirmaciones y disputas.
 * - La puntuación se presenta siempre como estimación basada en evidencia comunitaria, nunca certeza absoluta.
 */
object RiskEngine {

    data class RiskInput(
        val totalReports: Int,
        val uniqueReporters: Int,
        val recentReports30d: Int,
        val confirmedReports: Int,
        val rejectedReports: Int,
        val disputeCount: Int,
        val dominantCategory: CallCategory,
        val categoryConsistencyRatio: Double, // 0.0..1.0
        val averageReporterTrust: Double,     // 0.0..100.0
        val verificationStatus: VerificationStatus,
        val abuseSignalCount: Int = 0
    )

    data class RiskEvaluation(
        val score: Int,
        val level: RiskLevel,
        val confidence: Double,
        val recommendedCategory: CallCategory,
        val reputationLabel: String
    )

    fun evaluate(input: RiskInput): RiskEvaluation {
        // Empresas verificadas sin disputas activas ni alertas confirmadas mantienen riesgo bajo
        if (input.verificationStatus == VerificationStatus.VERIFIED &&
            input.confirmedReports == 0 &&
            input.recentReports30d < 5
        ) {
            return RiskEvaluation(
                score = 5,
                level = RiskLevel.LOW,
                confidence = 0.95,
                recommendedCategory = CallCategory.VERIFIED_BUSINESS,
                reputationLabel = "Empresa verificada con buena reputación"
            )
        }

        val effectiveReports = (input.totalReports - input.rejectedReports).coerceAtLeast(0)
        if (effectiveReports == 0) {
            return RiskEvaluation(
                score = 0,
                level = RiskLevel.LOW,
                confidence = 0.0,
                recommendedCategory = CallCategory.INSUFFICIENT_INFO,
                reputationLabel = "Sin información suficiente"
            )
        }

        // 1. Severidad base según categoría dominante
        val categoryBaseWeight = when (input.dominantCategory) {
            CallCategory.CONFIRMED_FRAUD -> 34.0
            CallCategory.POSSIBLE_SCAM, CallCategory.IMPERSONATION -> 28.0
            CallCategory.SPAM, CallCategory.REPETITIVE_CALLS -> 20.0
            CallCategory.DEBT_COLLECTION -> 16.0
            CallCategory.TELEMARKETING, CallCategory.ADVERTISING -> 14.0
            CallCategory.SURVEY -> 10.0
            CallCategory.VERIFIED_BUSINESS, CallCategory.CUSTOMER_SERVICE, CallCategory.KNOWN -> 2.0
            else -> 6.0
        }

        // 2. Volumen y diversidad de reportantes únicos (curva logarítmica anti-inflado)
        val diversityFactor = ln(1.0 + input.uniqueReporters.coerceAtLeast(1).toDouble()) * 14.5
        val volumeFactor = ln(1.0 + effectiveReports.toDouble()) * 6.5

        // 3. Frescura (reportes de los últimos 30 días pesan más que históricos antiguos)
        val recencyRatio = (input.recentReports30d.toDouble() / effectiveReports.toDouble()).coerceIn(0.0, 1.0)
        val recencyBonus = recencyRatio * 14.0

        // 4. Consistencia entre categorías reportadas
        val consistencyBonus = input.categoryConsistencyRatio.coerceIn(0.0, 1.0) * 10.0

        // 5. Reputación de los contribuyentes (0.5x a 1.25x)
        val trustMultiplier = (0.5 + (input.averageReporterTrust.coerceIn(0.0, 100.0) / 100.0) * 0.75)

        // 6. Confirmaciones por moderación vs. disputas/abuso
        val confirmationBonus = (input.confirmedReports * 8.0).coerceAtMost(24.0)
        val disputePenalty = (input.disputeCount * 7.0).coerceAtMost(25.0)
        val abusePenalty = (input.abuseSignalCount * 12.0).coerceAtMost(35.0)

        var rawScore = ((categoryBaseWeight + diversityFactor + volumeFactor + recencyBonus + consistencyBonus) * trustMultiplier) +
            confirmationBonus - disputePenalty - abusePenalty

        // Regla anti-manipulación: un solo usuario único no puede superar riesgo moderado (34)
        // ni generar clasificación definitiva de fraude confirmado.
        if (input.uniqueReporters <= 1 && input.confirmedReports == 0) {
            rawScore = rawScore.coerceAtMost(34.0)
        } else if (input.uniqueReporters == 2 && input.confirmedReports == 0) {
            rawScore = rawScore.coerceAtMost(55.0)
        }

        // Categorías benignas no deben disparar riesgo alto sin reportes confirmados
        if (!input.dominantCategory.isSuspiciousByDefault && input.confirmedReports == 0) {
            rawScore = rawScore.coerceAtMost(25.0)
        }

        val finalScore = rawScore.roundToInt().coerceIn(0, 100)
        val level = RiskLevel.fromScore(finalScore)

        val confidence = calculateConfidence(
            uniqueReporters = input.uniqueReporters,
            effectiveReports = effectiveReports,
            consistency = input.categoryConsistencyRatio,
            confirmedReports = input.confirmedReports,
            abuseSignals = input.abuseSignalCount
        )

        val safeCategory = resolveSafeCategory(
            dominant = input.dominantCategory,
            uniqueReporters = input.uniqueReporters,
            confirmedReports = input.confirmedReports,
            score = finalScore
        )

        val reputationLabel = when {
            safeCategory == CallCategory.INSUFFICIENT_INFO -> "Evidencia insuficiente"
            safeCategory == CallCategory.VERIFIED_BUSINESS -> "Empresa verificada"
            safeCategory == CallCategory.CUSTOMER_SERVICE -> "Atención al cliente reportada"
            finalScore >= 80 -> "Riesgo muy alto estimado por múltiples reportes"
            finalScore >= 60 -> "Riesgo alto estimado por actividad sospechosa"
            finalScore >= 40 -> "Precaución: reportes comunitarios frecuentes"
            finalScore >= 20 -> "Advertencia moderada (evidencia preliminar)"
            else -> "Sin alertas relevantes recientes"
        }

        return RiskEvaluation(
            score = finalScore,
            level = level,
            confidence = confidence,
            recommendedCategory = safeCategory,
            reputationLabel = reputationLabel
        )
    }

    private fun calculateConfidence(
        uniqueReporters: Int,
        effectiveReports: Int,
        consistency: Double,
        confirmedReports: Int,
        abuseSignals: Int
    ): Double {
        val reporterTerm = (uniqueReporters.toDouble() / 8.0).coerceAtMost(0.55)
        val reportTerm = (effectiveReports.toDouble() / 15.0).coerceAtMost(0.20)
        val consistencyTerm = consistency.coerceIn(0.0, 1.0) * 0.15
        val confirmationTerm = if (confirmedReports > 0) 0.10 else 0.0
        val penalty = (abuseSignals * 0.15).coerceAtMost(0.45)
        return (reporterTerm + reportTerm + consistencyTerm + confirmationTerm - penalty).coerceIn(0.05, 0.99)
    }

    private fun resolveSafeCategory(
        dominant: CallCategory,
        uniqueReporters: Int,
        confirmedReports: Int,
        score: Int
    ): CallCategory {
        if (uniqueReporters <= 0) return CallCategory.INSUFFICIENT_INFO
        // No presentar acusaciones de fraude confirmado sin reportes confiables/confirmados
        if (dominant == CallCategory.CONFIRMED_FRAUD && (confirmedReports < 2 || uniqueReporters < 3)) {
            return CallCategory.POSSIBLE_SCAM
        }
        if ((dominant == CallCategory.POSSIBLE_SCAM || dominant == CallCategory.IMPERSONATION) &&
            uniqueReporters == 1 && confirmedReports == 0 && score < 35
        ) {
            return CallCategory.SPAM
        }
        return dominant
    }
}
