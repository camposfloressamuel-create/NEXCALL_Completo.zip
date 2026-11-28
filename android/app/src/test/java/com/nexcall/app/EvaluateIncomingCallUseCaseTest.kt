package com.nexcall.app

import com.nexcall.app.domain.model.CallCategory
import com.nexcall.app.domain.model.PhoneReputationProfile
import com.nexcall.app.domain.model.ProtectionMode
import com.nexcall.app.domain.model.RiskLevel
import com.nexcall.app.domain.model.ScreeningAction
import com.nexcall.app.domain.model.VerificationStatus
import com.nexcall.app.domain.usecase.EvaluateIncomingCallUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EvaluateIncomingCallUseCaseTest {

    private val useCase = EvaluateIncomingCallUseCase()

    private fun sampleProfile(
        category: CallCategory,
        score: Int,
        reports: Int = 6,
        confidence: Double = 0.75
    ) = PhoneReputationProfile(
        normalizedNumber = "+573001112233",
        displayNumber = "300 111 2233",
        countryCode = "CO",
        countryNameEs = "Colombia",
        category = category,
        riskScore = score,
        riskLevel = RiskLevel.fromScore(score),
        confidence = confidence,
        reputationLabel = "Prueba",
        totalReports = reports,
        recentReports = reports,
        confirmedReports = if (category == CallCategory.CONFIRMED_FRAUD) 3 else 0,
        rejectedReports = 0,
        verificationStatus = VerificationStatus.UNVERIFIED,
        isRegisteredInDatabase = true
    )

    @Test
    fun neverBlocksUnknownNumberWhenNoData() {
        val decision = useCase.evaluate(
            profile = null,
            isLocalContact = false,
            isTrustedNumber = false,
            isManuallyBlocked = false,
            settings = EvaluateIncomingCallUseCase.ScreeningSettings(
                protectionMode = ProtectionMode.ADVANCED,
                allowLocalContacts = true,
                blockHighConfidenceSpam = true,
                silenceSuspiciousCalls = true,
                customBlockedCategories = emptySet(),
                customRiskThreshold = 60
            )
        )
        assertEquals(ScreeningAction.ALLOWED, decision.action)
        assertFalse(decision.shouldDisallowCall)
    }

    @Test
    fun trustedNumberAlwaysOverridesBlock() {
        val decision = useCase.evaluate(
            profile = sampleProfile(CallCategory.CONFIRMED_FRAUD, 95),
            isLocalContact = false,
            isTrustedNumber = true,
            isManuallyBlocked = true,
            settings = EvaluateIncomingCallUseCase.ScreeningSettings(
                protectionMode = ProtectionMode.ADVANCED,
                allowLocalContacts = true,
                blockHighConfidenceSpam = true,
                silenceSuspiciousCalls = true,
                customBlockedCategories = emptySet(),
                customRiskThreshold = 60
            )
        )
        assertEquals(ScreeningAction.ALLOWED, decision.action)
    }

    @Test
    fun advancedModeBlocksHighConfidenceFraud() {
        val decision = useCase.evaluate(
            profile = sampleProfile(CallCategory.CONFIRMED_FRAUD, 88, reports = 10, confidence = 0.85),
            isLocalContact = false,
            isTrustedNumber = false,
            isManuallyBlocked = false,
            settings = EvaluateIncomingCallUseCase.ScreeningSettings(
                protectionMode = ProtectionMode.ADVANCED,
                allowLocalContacts = true,
                blockHighConfidenceSpam = true,
                silenceSuspiciousCalls = true,
                customBlockedCategories = emptySet(),
                customRiskThreshold = 60
            )
        )
        assertEquals(ScreeningAction.BLOCKED, decision.action)
        assertTrue(decision.shouldDisallowCall)
        assertTrue(decision.shouldRejectCall)
    }

    @Test
    fun doesNotBlockWhenInsufficientReports() {
        val decision = useCase.evaluate(
            profile = sampleProfile(CallCategory.POSSIBLE_SCAM, 85, reports = 1, confidence = 0.2),
            isLocalContact = false,
            isTrustedNumber = false,
            isManuallyBlocked = false,
            settings = EvaluateIncomingCallUseCase.ScreeningSettings(
                protectionMode = ProtectionMode.ADVANCED,
                allowLocalContacts = true,
                blockHighConfidenceSpam = true,
                silenceSuspiciousCalls = true,
                customBlockedCategories = emptySet(),
                customRiskThreshold = 60
            )
        )
        assertFalse(decision.shouldDisallowCall)
    }
}
