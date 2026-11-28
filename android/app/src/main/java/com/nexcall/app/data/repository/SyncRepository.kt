package com.nexcall.app.data.repository

import com.google.gson.Gson
import com.nexcall.app.core.network.ConnectivityMonitor
import com.nexcall.app.data.local.NexcallDatabase
import com.nexcall.app.data.preferences.SettingsDataStore
import com.nexcall.app.data.remote.CreateBusinessRequest
import com.nexcall.app.data.remote.SubmitReportRpcRequest
import com.nexcall.app.data.remote.SupabaseApi

class SyncRepository(
    private val db: NexcallDatabase,
    private val settings: SettingsDataStore,
    private val supabaseApi: SupabaseApi?,
    private val connectivityMonitor: ConnectivityMonitor,
    private val phoneRepository: PhoneRepository
) {
    private val gson = Gson()

    data class SyncSummary(
        val syncedItems: Int,
        val failedItems: Int,
        val skippedReason: String? = null
    )

    suspend fun runSync(): SyncSummary {
        // Limpieza de caché vencida incluso sin backend
        db.cachedReputationDao().purgeExpired()

        if (supabaseApi == null) {
            return SyncSummary(0, 0, "Backend Supabase no configurado (modo local activo).")
        }
        if (!connectivityMonitor.isOnline()) {
            return SyncSummary(0, 0, "Sin conexión a internet.")
        }

        val prefs = settings.getCurrent()
        val token = prefs.session.accessToken

        // 1. Actualizar directorio de empresas públicas (no requiere sesión)
        phoneRepository.refreshBusinessesFromRemote()

        // 2. Procesar cola de escritura pendiente si hay sesión activa
        val pending = db.syncQueueDao().getPendingItems()
        if (pending.isEmpty()) {
            settings.setLastSyncTimestamp(System.currentTimeMillis())
            return SyncSummary(0, 0)
        }
        if (token.isNullOrBlank()) {
            return SyncSummary(0, 0, "Inicia sesión para sincronizar ${pending.size} elemento(s) pendiente(s).")
        }

        var synced = 0
        var failed = 0
        val bearer = "Bearer $token"

        for (item in pending) {
            try {
                val success = when (item.entityType) {
                    "REPORT", "DISPUTE" -> {
                        val req = gson.fromJson(item.payloadJson, SubmitReportRpcRequest::class.java)
                        val resp = supabaseApi.submitReport(bearer, req)
                        if (resp.isSuccessful) {
                            db.phoneReportDao().updateSyncStatus(item.entityId, "SYNCED")
                            true
                        } else {
                            false
                        }
                    }
                    "BUSINESS_SUBMISSION" -> {
                        val req = gson.fromJson(item.payloadJson, CreateBusinessRequest::class.java)
                        supabaseApi.submitBusiness(bearer, req).isSuccessful
                    }
                    else -> true
                }

                if (success) {
                    db.syncQueueDao().updateStatus(item.id, "DONE", item.retryCount, null)
                    synced++
                } else {
                    db.syncQueueDao().updateStatus(item.id, "FAILED", item.retryCount + 1, "Respuesta no exitosa del servidor")
                    failed++
                }
            } catch (e: Exception) {
                db.syncQueueDao().updateStatus(item.id, "FAILED", item.retryCount + 1, e.message)
                failed++
            }
        }

        db.syncQueueDao().purgeCompleted()
        settings.setLastSyncTimestamp(System.currentTimeMillis())
        return SyncSummary(synced, failed)
    }
}
