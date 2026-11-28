package com.nexcall.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nexcall.app.domain.model.CallCategory
import com.nexcall.app.domain.model.ProtectionMode
import com.nexcall.app.domain.model.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.nexcallDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexcall_preferences")

data class NexcallPreferences(
    val darkTheme: Boolean = true,
    val languageCode: String = "es-CO",
    val defaultCountryRegion: String = "CO",
    val onboardingCompleted: Boolean = false,
    val protectionMode: ProtectionMode = ProtectionMode.MODERATE,
    val allowLocalContacts: Boolean = true,
    val blockHighConfidenceSpam: Boolean = true,
    val silenceSuspiciousCalls: Boolean = true,
    val customRiskThreshold: Int = 65,
    val customBlockedCategories: Set<CallCategory> = setOf(
        CallCategory.CONFIRMED_FRAUD,
        CallCategory.POSSIBLE_SCAM,
        CallCategory.IMPERSONATION,
        CallCategory.SPAM
    ),
    val notificationsEnabled: Boolean = true,
    val remoteLookupDuringCalls: Boolean = true,
    val autoSyncEnabled: Boolean = true,
    val privacyConsentAccepted: Boolean = false,
    val lastSyncTimestamp: Long? = null,
    val session: UserSession = UserSession()
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val LANGUAGE = stringPreferencesKey("language_code")
        val COUNTRY_REGION = stringPreferencesKey("country_region")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val PROTECTION_MODE = intPreferencesKey("protection_mode")
        val ALLOW_LOCAL_CONTACTS = booleanPreferencesKey("allow_local_contacts")
        val BLOCK_HIGH_CONFIDENCE = booleanPreferencesKey("block_high_confidence")
        val SILENCE_SUSPICIOUS = booleanPreferencesKey("silence_suspicious")
        val CUSTOM_RISK_THRESHOLD = intPreferencesKey("custom_risk_threshold")
        val CUSTOM_BLOCKED_CATEGORIES = stringSetPreferencesKey("custom_blocked_categories")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REMOTE_LOOKUP_CALLS = booleanPreferencesKey("remote_lookup_calls")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync")
        val PRIVACY_CONSENT = booleanPreferencesKey("privacy_consent")
        val LAST_SYNC_TS = longPreferencesKey("last_sync_ts")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val TRUST_SCORE = intPreferencesKey("trust_score")
    }

    val preferencesFlow: Flow<NexcallPreferences> = context.nexcallDataStore.data.map { prefs ->
        val rawCategories = prefs[Keys.CUSTOM_BLOCKED_CATEGORIES]
        val categories = if (rawCategories == null) {
            setOf(
                CallCategory.CONFIRMED_FRAUD,
                CallCategory.POSSIBLE_SCAM,
                CallCategory.IMPERSONATION,
                CallCategory.SPAM
            )
        } else {
            rawCategories.map { CallCategory.fromCode(it) }.toSet()
        }

        NexcallPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            languageCode = prefs[Keys.LANGUAGE] ?: "es-CO",
            defaultCountryRegion = prefs[Keys.COUNTRY_REGION] ?: "CO",
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            protectionMode = ProtectionMode.fromLevel(prefs[Keys.PROTECTION_MODE] ?: 2),
            allowLocalContacts = prefs[Keys.ALLOW_LOCAL_CONTACTS] ?: true,
            blockHighConfidenceSpam = prefs[Keys.BLOCK_HIGH_CONFIDENCE] ?: true,
            silenceSuspiciousCalls = prefs[Keys.SILENCE_SUSPICIOUS] ?: true,
            customRiskThreshold = prefs[Keys.CUSTOM_RISK_THRESHOLD] ?: 65,
            customBlockedCategories = categories,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            remoteLookupDuringCalls = prefs[Keys.REMOTE_LOOKUP_CALLS] ?: true,
            autoSyncEnabled = prefs[Keys.AUTO_SYNC] ?: true,
            privacyConsentAccepted = prefs[Keys.PRIVACY_CONSENT] ?: false,
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_TS],
            session = UserSession(
                userId = prefs[Keys.USER_ID],
                email = prefs[Keys.USER_EMAIL],
                accessToken = prefs[Keys.ACCESS_TOKEN],
                displayName = prefs[Keys.DISPLAY_NAME],
                trustScore = prefs[Keys.TRUST_SCORE] ?: 50
            )
        )
    }

    suspend fun getCurrent(): NexcallPreferences = preferencesFlow.first()

    suspend fun setDarkTheme(enabled: Boolean) {
        context.nexcallDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.nexcallDataStore.edit {
            it[Keys.ONBOARDING_DONE] = completed
            if (completed) it[Keys.PRIVACY_CONSENT] = true
        }
    }

    suspend fun setProtectionMode(mode: ProtectionMode) {
        context.nexcallDataStore.edit { it[Keys.PROTECTION_MODE] = mode.level }
    }

    suspend fun setAllowLocalContacts(enabled: Boolean) {
        context.nexcallDataStore.edit { it[Keys.ALLOW_LOCAL_CONTACTS] = enabled }
    }

    suspend fun setBlockHighConfidenceSpam(enabled: Boolean) {
        context.nexcallDataStore.edit { it[Keys.BLOCK_HIGH_CONFIDENCE] = enabled }
    }

    suspend fun setSilenceSuspiciousCalls(enabled: Boolean) {
        context.nexcallDataStore.edit { it[Keys.SILENCE_SUSPICIOUS] = enabled }
    }

    suspend fun setCustomRiskThreshold(threshold: Int) {
        context.nexcallDataStore.edit { it[Keys.CUSTOM_RISK_THRESHOLD] = threshold.coerceIn(20, 95) }
    }

    suspend fun toggleCustomBlockedCategory(category: CallCategory) {
        context.nexcallDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_BLOCKED_CATEGORIES]?.toMutableSet()
                ?: mutableSetOf(
                    CallCategory.CONFIRMED_FRAUD.code,
                    CallCategory.POSSIBLE_SCAM.code,
                    CallCategory.IMPERSONATION.code,
                    CallCategory.SPAM.code
                )
            if (current.contains(category.code)) {
                current.remove(category.code)
            } else {
                current.add(category.code)
            }
            prefs[Keys.CUSTOM_BLOCKED_CATEGORIES] = current
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.nexcallDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setRemoteLookupDuringCalls(enabled: Boolean) {
        context.nexcallDataStore.edit { it[Keys.REMOTE_LOOKUP_CALLS] = enabled }
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        context.nexcallDataStore.edit { it[Keys.AUTO_SYNC] = enabled }
    }

    suspend fun setLastSyncTimestamp(timestamp: Long) {
        context.nexcallDataStore.edit { it[Keys.LAST_SYNC_TS] = timestamp }
    }

    suspend fun saveSession(session: UserSession) {
        context.nexcallDataStore.edit { prefs ->
            if (session.userId != null) prefs[Keys.USER_ID] = session.userId else prefs.remove(Keys.USER_ID)
            if (session.email != null) prefs[Keys.USER_EMAIL] = session.email else prefs.remove(Keys.USER_EMAIL)
            if (session.accessToken != null) prefs[Keys.ACCESS_TOKEN] = session.accessToken else prefs.remove(Keys.ACCESS_TOKEN)
            if (session.displayName != null) prefs[Keys.DISPLAY_NAME] = session.displayName else prefs.remove(Keys.DISPLAY_NAME)
            prefs[Keys.TRUST_SCORE] = session.trustScore
        }
    }

    suspend fun clearSession() {
        saveSession(UserSession())
    }
}
