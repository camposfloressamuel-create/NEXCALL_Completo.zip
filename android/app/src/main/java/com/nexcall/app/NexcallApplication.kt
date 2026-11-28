package com.nexcall.app

import android.app.Application
import com.nexcall.app.core.network.ConnectivityMonitor
import com.nexcall.app.core.notifications.NexcallNotifier
import com.nexcall.app.core.permissions.ProtectionStatusChecker
import com.nexcall.app.data.local.NexcallDatabase
import com.nexcall.app.data.preferences.SettingsDataStore
import com.nexcall.app.data.remote.SupabaseClientFactory
import com.nexcall.app.data.repository.PhoneRepository
import com.nexcall.app.data.repository.SyncRepository
import com.nexcall.app.data.sync.SyncWorker
import com.nexcall.app.domain.usecase.EvaluateIncomingCallUseCase

class AppContainer(application: Application) {
    val database: NexcallDatabase = NexcallDatabase.getInstance(application)
    val settingsDataStore: SettingsDataStore = SettingsDataStore(application)
    val connectivityMonitor: ConnectivityMonitor = ConnectivityMonitor(application)
    val notifier: NexcallNotifier = NexcallNotifier(application)
    val supabaseApi = SupabaseClientFactory.createOrNull()
    val isBackendConfigured: Boolean = SupabaseClientFactory.isConfigured()

    val protectionStatusChecker: ProtectionStatusChecker = ProtectionStatusChecker(
        context = application,
        connectivityMonitor = connectivityMonitor,
        isBackendConfigured = isBackendConfigured
    )

    val evaluateIncomingCallUseCase: EvaluateIncomingCallUseCase = EvaluateIncomingCallUseCase()

    val phoneRepository: PhoneRepository = PhoneRepository(
        db = database,
        settings = settingsDataStore,
        supabaseApi = supabaseApi,
        connectivityMonitor = connectivityMonitor
    )

    val syncRepository: SyncRepository = SyncRepository(
        db = database,
        settings = settingsDataStore,
        supabaseApi = supabaseApi,
        connectivityMonitor = connectivityMonitor,
        phoneRepository = phoneRepository
    )
}

class NexcallApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notifier.ensureChannels()
        SyncWorker.schedulePeriodic(this)
    }
}
