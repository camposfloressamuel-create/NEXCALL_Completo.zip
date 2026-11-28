package com.nexcall.app

import com.nexcall.app.core.risk.RiskEngine
import com.nexcall.app.domain.model.CallCategory
import com.nexcall.app.domain.model.RiskLevel
import com.nexcall.app.domain.model.VerificationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskEngineTest {

    @Test
    fun singleUserCannotTriggerHighRiskOrConfirmedFraud() {
        val eval = RiskEngine.evaluate(
            RiskEngine.RiskInput(
                totalReports = 1,
                uniqueReporters = 1,
                recentReports30d = 1,
                confirmedReports = 0,
                rejectedReports = 0,
                disputeCount = 0,
                dominantCategory = CallCategory.CONFIRMED_FRAUD,
                categoryConsistencyRatio = 1.0,
                averageReporterTrust = 80.0,
                verificationStatus = VerificationStatus.UNVERIFIED
            )
        )
        assertTrue("Un solo usuario no debe superar 34 de riesgo", eval.score <= 34)
        assertTrue("No debe clasificarse como fraude confirmado con 1 reporte", eval.recommendedCategory != CallCategory.CONFIRMED_FRAUD)
    }

    @Test
    fun multipleTrustedReportersProduceHighRisk() {
        val eval = RiskEngine.evaluate(
            RiskEngine.RiskInput(
                totalReports = 18,
                uniqueReporters = 14,
                recentReports30d = 15,
                confirmedReports = 3,
                rejectedReports = 0,
                disputeCount = 0,
                dominantCategory = CallCategory.CONFIRMED_FRAUD,
                categoryConsistencyRatio = 0.9,
                averageReporterTrust = 85.0,
                verificationStatus = VerificationStatus.UNVERIFIED
            )
        )
        assertTrue(eval.score >= 80)
        assertEquals(RiskLevel.VERY_HIGH, eval.level)
        assertEquals(CallCategory.CONFIRMED_FRAUD, eval.recommendedCategory)
    }

    @Test
    fun verifiedBusinessStaysLowRisk() {
        val eval = RiskEngine.evaluate(
            RiskEngine.RiskInput(
                totalReports = 2,
                uniqueReporters = 2,
                recentReports30d = 1,
                confirmedReports = 0,
                rejectedReports = 0,
                disputeCount = 0,
                dominantCategory = CallCategory.TELEMARKETING,
                categoryConsistencyRatio = 0.5,
                averageReporterTrust = 50.0,
                verificationStatus = VerificationStatus.VERIFIED
            )
        )
        assertEquals(RiskLevel.LOW, eval.level)
        assertEquals(CallCategory.VERIFIED_BUSINESS, eval.recommendedCategory)
    }
}
