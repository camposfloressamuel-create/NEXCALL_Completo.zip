package com.nexcall.app.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexcall.app.NexcallApplication
import com.nexcall.app.data.local.BlockedNumberEntity
import com.nexcall.app.data.local.BusinessEntity
import com.nexcall.app.data.local.CallHistoryEntity
import com.nexcall.app.data.local.PhoneReportEntity
import com.nexcall.app.data.local.SearchHistoryEntity
import com.nexcall.app.data.local.TrustedNumberEntity
import com.nexcall.app.data.preferences.NexcallPreferences
import com.nexcall.app.data.repository.OperationResult
import com.nexcall.app.data.sync.SyncWorker
import com.nexcall.app.domain.model.BusinessCategory
import com.nexcall.app.domain.model.CallCategory
import com.nexcall.app.domain.model.DashboardSummary
import com.nexcall.app.domain.model.PhoneReputationProfile
import com.nexcall.app.domain.model.ProtectionHealthStatus
import com.nexcall.app.domain.model.ProtectionMode
import com.nexcall.app.domain.model.ProtectionStateSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LookupUiState(
    val query: String = "",
    val isLoading: Boolean = false,
    val profile: PhoneReputationProfile? = null,
    val errorMessage: String? = null
)

class NexcallViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as NexcallApplication
    private val container = app.container

    val preferences: StateFlow<NexcallPreferences> = container.settingsDataStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NexcallPreferences())

    val dashboardSummary: StateFlow<DashboardSummary> = container.phoneRepository.dashboardSummaryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    val callHistory: StateFlow<List<CallHistoryEntity>> = container.phoneRepository.callHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockedNumbers: StateFlow<List<BlockedNumberEntity>> = container.phoneRepository.blockedNumbersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trustedNumbers: StateFlow<List<TrustedNumberEntity>> = container.phoneRepository.trustedNumbersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val businesses: StateFlow<List<BusinessEntity>> = container.phoneRepository.businessesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSearches: StateFlow<List<SearchHistoryEntity>> = container.phoneRepository.recentSearchesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ownReports: StateFlow<List<PhoneReportEntity>> = container.phoneRepository.ownReportsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingSyncCount: StateFlow<Int> = container.phoneRepository.pendingSyncCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _protectionState = MutableStateFlow(
        ProtectionStateSnapshot(
            health = ProtectionHealthStatus.INACTIVE,
            isCallScreeningRoleHeld = false,
            isNotificationsGranted = false,
            isContactsPermissionGranted = false,
            isOnline = false,
            isBackendConfigured = container.isBackendConfigured,
            pendingSyncCount = 0,
            lastSyncTimestamp = null
        )
    )
    val protectionState: StateFlow<ProtectionStateSnapshot> = _protectionState.asStateFlow()

    private val _lookupState = MutableStateFlow(LookupUiState())
    val lookupState: StateFlow<LookupUiState> = _lookupState.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    init {
        refreshProtectionStatus()
        viewModelScope.launch {
            container.phoneRepository.refreshBusinessesFromRemote()
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun refreshProtectionStatus() {
        viewModelScope.launch {
            val prefs = container.settingsDataStore.getCurrent()
            val pending = container.database.syncQueueDao().getPendingCountNow()
            _protectionState.value = container.protectionStatusChecker.buildSnapshot(
                pendingSyncCount = pending,
                lastSyncTimestamp = prefs.lastSyncTimestamp
            )
        }
    }

    fun getCallScreeningRoleIntent(): Intent? =
        container.protectionStatusChecker.createCallScreeningRoleIntent()

    fun completeOnboarding() {
        viewModelScope.launch {
            container.settingsDataStore.setOnboardingCompleted(true)
            refreshProtectionStatus()
        }
    }

    fun updateSearchQuery(query: String) {
        _lookupState.value = _lookupState.value.copy(query = query, errorMessage = null)
    }

    fun performReverseLookup(inputNumber: String, onResultReady: () -> Unit = {}) {
        viewModelScope.launch {
            _lookupState.value = _lookupState.value.copy(
                query = inputNumber,
                isLoading = true,
                errorMessage = null
            )
            when (val result = container.phoneRepository.reverseLookup(inputNumber)) {
                is OperationResult.Success -> {
                    _lookupState.value = _lookupState.value.copy(
                        isLoading = false,
                        profile = result.data,
                        errorMessage = null
                    )
                    onResultReady()
                }
                is OperationResult.Error -> {
                    _lookupState.value = _lookupState.value.copy(
                        isLoading = false,
                        errorMessage = result.messageEs
                    )
                }
            }
        }
    }

    fun submitReport(
        rawNumber: String,
        category: CallCategory,
        comment: String,
        isDispute: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            when (val res = container.phoneRepository.submitReport(rawNumber, category, comment, isDispute)) {
                is OperationResult.Success -> {
                    _feedbackMessage.value = res.messageEs
                    container.notifier.notifyReportSubmitted(
                        numberDisplay = rawNumber,
                        queuedOffline = res.data,
                        enabled = preferences.value.notificationsEnabled
                    )
                    if (res.data) {
                        SyncWorker.enqueueImmediate(app)
                    }
                    // Refrescar resultado si estamos viendo ese número
                    if (_lookupState.value.profile != null) {
                        performReverseLookup(rawNumber)
                    }
                    refreshProtectionStatus()
                    onSuccess()
                }
                is OperationResult.Error -> {
                    _feedbackMessage.value = res.messageEs
                }
            }
        }
    }

    fun cancelOwnReport(reportId: String, normalizedNumber: String) {
        viewModelScope.launch {
            container.phoneRepository.cancelOwnReport(reportId, normalizedNumber)
            _feedbackMessage.value = "Reporte cancelado localmente."
            if (_lookupState.value.profile?.normalizedNumber == normalizedNumber) {
                performReverseLookup(normalizedNumber)
            }
        }
    }

    fun blockNumber(rawNumber: String, reason: String = "Bloqueo manual") {
        viewModelScope.launch {
            container.phoneRepository.blockNumber(rawNumber, reason)
            _feedbackMessage.value = "Número bloqueado: $rawNumber"
            _lookupState.value.profile?.let {
                if (it.normalizedNumber == rawNumber || it.displayNumber == rawNumber) {
                    performReverseLookup(rawNumber)
                }
            }
        }
    }

    fun unblockNumber(normalizedNumber: String) {
        viewModelScope.launch {
            container.phoneRepository.unblockNumber(normalizedNumber)
            _feedbackMessage.value = "Número desbloqueado."
            _lookupState.value.profile?.let {
                if (it.normalizedNumber == normalizedNumber) {
                    performReverseLookup(normalizedNumber)
                }
            }
        }
    }

    fun trustNumber(rawNumber: String, label: String = "Permitido por el usuario") {
        viewModelScope.launch {
            container.phoneRepository.trustNumber(rawNumber, label)
            _feedbackMessage.value = "Número agregado a lista de permitidos."
            _lookupState.value.profile?.let {
                if (it.normalizedNumber == rawNumber || it.displayNumber == rawNumber) {
                    performReverseLookup(rawNumber)
                }
            }
        }
    }

    fun removeTrustedNumber(normalizedNumber: String) {
        viewModelScope.launch {
            container.phoneRepository.removeTrustedNumber(normalizedNumber)
            _feedbackMessage.value = "Número eliminado de lista de permitidos."
        }
    }

    fun submitBusiness(
        tradeName: String,
        rawNumber: String,
        category: BusinessCategory,
        description: String,
        website: String,
        schedule: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            when (
                val res = container.phoneRepository.submitBusinessForVerification(
                    tradeName = tradeName,
                    rawNumber = rawNumber,
                    category = category,
                    description = description,
                    website = website,
                    schedule = schedule
                )
            ) {
                is OperationResult.Success -> {
                    _feedbackMessage.value = res.messageEs
                    SyncWorker.enqueueImmediate(app)
                    refreshProtectionStatus()
                    onSuccess()
                }
                is OperationResult.Error -> _feedbackMessage.value = res.messageEs
            }
        }
    }

    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch {
        container.settingsDataStore.setDarkTheme(enabled)
    }

    fun setProtectionMode(mode: ProtectionMode) = viewModelScope.launch {
        container.settingsDataStore.setProtectionMode(mode)
    }

    fun setAllowLocalContacts(enabled: Boolean) = viewModelScope.launch {
        container.settingsDataStore.setAllowLocalContacts(enabled)
        refreshProtectionStatus()
    }

    fun setBlockHighConfidenceSpam(enabled: Boolean) = viewModelScope.launch {
        container.settingsDataStore.setBlockHighConfidenceSpam(enabled)
    }

    fun setSilenceSuspiciousCalls(enabled: Boolean) = viewModelScope.launch {
        container.settingsDataStore.setSilenceSuspiciousCalls(enabled)
    }

    fun setCustomRiskThreshold(value: Int) = viewModelScope.launch {
        container.settingsDataStore.setCustomRiskThreshold(value)
    }

    fun toggleCustomBlockedCategory(category: CallCategory) = viewModelScope.launch {
        container.settingsDataStore.toggleCustomBlockedCategory(category)
    }

    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        container.settingsDataStore.setNotificationsEnabled(enabled)
    }

    fun setRemoteLookupDuringCalls(enabled: Boolean) = viewModelScope.launch {
        container.settingsDataStore.setRemoteLookupDuringCalls(enabled)
    }

    fun setAutoSyncEnabled(enabled: Boolean) = viewModelScope.launch {
        container.settingsDataStore.setAutoSyncEnabled(enabled)
    }

    fun triggerManualSync() {
        viewModelScope.launch {
            _isSyncing.value = true
            val summary = container.syncRepository.runSync()
            _isSyncing.value = false
            refreshProtectionStatus()
            _feedbackMessage.value = summary.skippedReason
                ?: "Sincronización completada (${summary.syncedItems} enviados, ${summary.failedItems} fallidos)."
        }
    }

    fun clearCallHistory() = viewModelScope.launch {
        container.phoneRepository.clearCallHistory()
        _feedbackMessage.value = "Historial de llamadas limpiado."
    }

    fun clearCache() = viewModelScope.launch {
        container.phoneRepository.clearCache()
        _feedbackMessage.value = "Caché local y búsquedas recientes eliminadas."
    }

    fun signIn(email: String, password: String) = viewModelScope.launch {
        when (val res = container.phoneRepository.signIn(email, password)) {
            is OperationResult.Success -> {
                _feedbackMessage.value = res.messageEs
                SyncWorker.enqueueImmediate(app)
            }
            is OperationResult.Error -> _feedbackMessage.value = res.messageEs
        }
    }

    fun signUp(email: String, password: String) = viewModelScope.launch {
        when (val res = container.phoneRepository.signUp(email, password)) {
            is OperationResult.Success -> _feedbackMessage.value = res.messageEs
            is OperationResult.Error -> _feedbackMessage.value = res.messageEs
        }
    }

    fun signOut() = viewModelScope.launch {
        container.phoneRepository.signOut()
        _feedbackMessage.value = "Sesión cerrada."
    }

    fun requestAccountDeletion() = viewModelScope.launch {
        when (val res = container.phoneRepository.requestAccountDeletion()) {
            is OperationResult.Success -> _feedbackMessage.value = res.messageEs
            is OperationResult.Error -> _feedbackMessage.value = res.messageEs
        }
    }
}
