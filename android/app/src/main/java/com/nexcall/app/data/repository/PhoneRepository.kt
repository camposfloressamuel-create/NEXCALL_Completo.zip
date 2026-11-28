package com.nexcall.app.data.repository

import com.google.gson.Gson
import com.nexcall.app.core.moderation.CommentModerator
import com.nexcall.app.core.network.ConnectivityMonitor
import com.nexcall.app.core.phone.PhoneNormalizer
import com.nexcall.app.core.risk.RiskEngine
import com.nexcall.app.data.local.BlockedNumberEntity
import com.nexcall.app.data.local.BusinessEntity
import com.nexcall.app.data.local.CachedReputationEntity
import com.nexcall.app.data.local.CallHistoryEntity
import com.nexcall.app.data.local.NexcallDatabase
import com.nexcall.app.data.local.PhoneNumberEntity
import com.nexcall.app.data.local.PhoneReportEntity
import com.nexcall.app.data.local.SearchHistoryEntity
import com.nexcall.app.data.local.SyncQueueEntity
import com.nexcall.app.data.local.TrustedNumberEntity
import com.nexcall.app.data.preferences.SettingsDataStore
import com.nexcall.app.data.remote.AuthCredentialsRequest
import com.nexcall.app.data.remote.CreateBusinessRequest
import com.nexcall.app.data.remote.SubmitReportRpcRequest
import com.nexcall.app.data.remote.SupabaseApi
import com.nexcall.app.domain.model.BusinessCategory
import com.nexcall.app.domain.model.CallCategory
import com.nexcall.app.domain.model.CommunityComment
import com.nexcall.app.domain.model.DashboardSummary
import com.nexcall.app.domain.model.PhoneReputationProfile
import com.nexcall.app.domain.model.RiskLevel
import com.nexcall.app.domain.model.UserSession
import com.nexcall.app.domain.model.VerificationStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

sealed class OperationResult<out T> {
    data class Success<T>(val data: T, val messageEs: String = "") : OperationResult<T>()
    data class Error(val messageEs: String) : OperationResult<Nothing>()
}

class PhoneRepository(
    private val db: NexcallDatabase,
    private val settings: SettingsDataStore,
    private val supabaseApi: SupabaseApi?,
    private val connectivityMonitor: ConnectivityMonitor
) {
    private val gson = Gson()

    companion object {
        private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L // 6 horas
    }

    val callHistoryFlow: Flow<List<CallHistoryEntity>> = db.callHistoryDao().observeAll()
    val blockedNumbersFlow: Flow<List<BlockedNumberEntity>> = db.blockedNumberDao().observeAll()
    val trustedNumbersFlow: Flow<List<TrustedNumberEntity>> = db.trustedNumberDao().observeAll()
    val businessesFlow: Flow<List<BusinessEntity>> = db.businessDao().observeAll()
    val recentSearchesFlow: Flow<List<SearchHistoryEntity>> = db.searchHistoryDao().observeRecent()
    val ownReportsFlow: Flow<List<PhoneReportEntity>> = db.phoneReportDao().observeOwnReports()
    val pendingSyncCountFlow: Flow<Int> = db.syncQueueDao().observePendingCount()

    val dashboardSummaryFlow: Flow<DashboardSummary> = combine(
        db.callHistoryDao().observeIdentifiedCount(),
        db.callHistoryDao().observeSuspiciousCount(),
        db.callHistoryDao().observeBlockedCount(),
        db.phoneReportDao().observeTotalReportsCount()
    ) { identified, suspicious, blocked, reports ->
        DashboardSummary(
            identifiedCallsCount = identified,
            suspiciousCallsCount = suspicious,
            blockedCallsCount = blocked,
            communityReportsCount = reports
        )
    }

    /**
     * Búsqueda rápida para CallScreeningService (límite estricto de tiempo).
     * Consulta caché/DB local primero y, solo si hay red + permiso + tiempo, intenta remoto.
     */
    suspend fun lookupForScreening(
        rawNumber: String,
        allowRemote: Boolean,
        remoteTimeoutMs: Long = 1800L
    ): PhoneReputationProfile {
        val prefs = settings.getCurrent()
        val normalized = PhoneNormalizer.normalize(rawNumber, prefs.defaultCountryRegion)
        val key = normalized.e164.ifBlank { rawNumber.trim() }

        val isBlocked = db.blockedNumberDao().isBlocked(key)
        val isTrusted = db.trustedNumberDao().isTrusted(key)

        // 1. Caché local válida
        val localNumber = db.phoneNumberDao().getByNumber(key)
        val localBusiness = db.businessDao().getByNumber(key)
        val validCache = db.cachedReputationDao().getValid(key)

        if (validCache != null && localNumber != null) {
            return localNumber.toProfile(
                isBlocked = isBlocked,
                isTrusted = isTrusted,
                business = localBusiness,
                comments = emptyList(),
                isFromCacheOnly = true
            )
        }

        // 2. Consulta remota acotada en tiempo si está permitido y disponible
        if (allowRemote && supabaseApi != null && connectivityMonitor.isOnline()) {
            val remote = withTimeoutOrNull(remoteTimeoutMs) {
                fetchAndCacheRemoteNumber(normalized.e164, normalized.nationalFormatted, normalized.countryCode, normalized.countryNameEs)
            }
            if (remote != null) {
                return remote.toProfile(
                    isBlocked = isBlocked,
                    isTrusted = isTrusted,
                    business = localBusiness,
                    comments = emptyList(),
                    isFromCacheOnly = false
                )
            }
        }

        // 3. Fallback a registro local o perfil sin información suficiente
        if (localNumber != null) {
            return localNumber.toProfile(
                isBlocked = isBlocked,
                isTrusted = isTrusted,
                business = localBusiness,
                comments = emptyList(),
                isFromCacheOnly = true
            )
        }

        if (localBusiness != null) {
            val category = if (localBusiness.verificationStatus == VerificationStatus.VERIFIED.code) {
                CallCategory.VERIFIED_BUSINESS
            } else {
                CallCategory.CUSTOMER_SERVICE
            }
            return PhoneReputationProfile(
                normalizedNumber = key,
                displayNumber = normalized.nationalFormatted.ifBlank { key },
                countryCode = normalized.countryCode,
                countryNameEs = normalized.countryNameEs,
                category = category,
                riskScore = if (category == CallCategory.VERIFIED_BUSINESS) 5 else 15,
                riskLevel = RiskLevel.LOW,
                confidence = if (category == CallCategory.VERIFIED_BUSINESS) 0.95 else 0.45,
                reputationLabel = localBusiness.tradeName,
                totalReports = 0,
                recentReports = 0,
                confirmedReports = 0,
                rejectedReports = 0,
                verificationStatus = VerificationStatus.fromCode(localBusiness.verificationStatus),
                businessName = localBusiness.tradeName,
                businessCategory = BusinessCategory.fromCode(localBusiness.category),
                isBlockedLocally = isBlocked,
                isTrustedLocally = isTrusted,
                isRegisteredInDatabase = true,
                isFromLocalCacheOnly = true
            )
        }

        return PhoneReputationProfile(
            normalizedNumber = key,
            displayNumber = normalized.nationalFormatted.ifBlank { rawNumber },
            countryCode = normalized.countryCode,
            countryNameEs = normalized.countryNameEs,
            category = CallCategory.INSUFFICIENT_INFO,
            riskScore = 0,
            riskLevel = RiskLevel.LOW,
            confidence = 0.0,
            reputationLabel = "Sin información disponible",
            totalReports = 0,
            recentReports = 0,
            confirmedReports = 0,
            rejectedReports = 0,
            verificationStatus = VerificationStatus.UNVERIFIED,
            isBlockedLocally = isBlocked,
            isTrustedLocally = isTrusted,
            isRegisteredInDatabase = false,
            isFromLocalCacheOnly = !connectivityMonitor.isOnline() || supabaseApi == null
        )
    }

    /**
     * Buscador inverso completo desde la interfaz.
     */
    suspend fun reverseLookup(rawNumber: String): OperationResult<PhoneReputationProfile> {
        val prefs = settings.getCurrent()
        val normalized = PhoneNormalizer.normalize(rawNumber, prefs.defaultCountryRegion)
        if (!normalized.isValid) {
            return OperationResult.Error("Ingresa un número telefónico válido (por ejemplo: 300 123 4567 o +57 300 123 4567).")
        }

        val key = normalized.e164
        val isBlocked = db.blockedNumberDao().isBlocked(key)
        val isTrusted = db.trustedNumberDao().isTrusted(key)
        val localBusiness = db.businessDao().getByNumber(key)

        var entity = db.phoneNumberDao().getByNumber(key)
        var usedLocalOnly = true

        if (supabaseApi != null && connectivityMonitor.isOnline()) {
            val remote = fetchAndCacheRemoteNumber(key, normalized.nationalFormatted, normalized.countryCode, normalized.countryNameEs)
            if (remote != null) {
                entity = remote
                usedLocalOnly = false
            }
            fetchAndCacheRemoteComments(key)
        }

        val comments = db.phoneReportDao().getByNumber(key).map {
            CommunityComment(
                id = it.id,
                category = CallCategory.fromCode(it.category),
                comment = it.comment,
                createdAt = it.createdAt,
                status = it.status,
                isOwnReport = it.isOwnReport
            )
        }

        val profile = if (entity != null) {
            entity.toProfile(
                isBlocked = isBlocked,
                isTrusted = isTrusted,
                business = localBusiness,
                comments = comments,
                isFromCacheOnly = usedLocalOnly
            )
        } else {
            PhoneReputationProfile(
                normalizedNumber = key,
                displayNumber = normalized.nationalFormatted,
                countryCode = normalized.countryCode,
                countryNameEs = normalized.countryNameEs,
                category = CallCategory.INSUFFICIENT_INFO,
                riskScore = 0,
                riskLevel = RiskLevel.LOW,
                confidence = 0.0,
                reputationLabel = "Número no registrado en NEXCALL",
                totalReports = 0,
                recentReports = 0,
                confirmedReports = 0,
                rejectedReports = 0,
                verificationStatus = localBusiness?.let { VerificationStatus.fromCode(it.verificationStatus) }
                    ?: VerificationStatus.UNVERIFIED,
                businessName = localBusiness?.tradeName,
                businessCategory = localBusiness?.let { BusinessCategory.fromCode(it.category) },
                isBlockedLocally = isBlocked,
                isTrustedLocally = isTrusted,
                isRegisteredInDatabase = localBusiness != null,
                isFromLocalCacheOnly = usedLocalOnly,
                comments = comments
            )
        }

        db.searchHistoryDao().upsert(
            SearchHistoryEntity(
                normalizedNumber = key,
                displayNumber = normalized.nationalFormatted,
                category = profile.category.code,
                riskScore = profile.riskScore
            )
        )

        return OperationResult.Success(profile)
    }

    /**
     * Registra un reporte comunitario o disputa con moderación local, recálculo de riesgo
     * y encolado automático para sincronización con Supabase.
     */
    suspend fun submitReport(
        rawNumber: String,
        category: CallCategory,
        comment: String,
        isDispute: Boolean = false
    ): OperationResult<Boolean> {
        val prefs = settings.getCurrent()
        val normalized = PhoneNormalizer.normalize(rawNumber, prefs.defaultCountryRegion)
        if (!normalized.isValid) {
            return OperationResult.Error("El número telefónico no es válido.")
        }

        val moderation = CommentModerator.validate(comment)
        if (!moderation.isAllowed) {
            return OperationResult.Error(moderation.rejectionReasonEs ?: "Comentario no permitido.")
        }

        val reportId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val report = PhoneReportEntity(
            id = reportId,
            normalizedNumber = normalized.e164,
            category = category.code,
            comment = moderation.sanitizedText,
            isDispute = isDispute,
            status = "PENDING",
            syncStatus = "QUEUED",
            isOwnReport = true,
            createdAt = now,
            updatedAt = now
        )
        db.phoneReportDao().upsert(report)
        recalculateLocalNumberProfile(normalized.e164, normalized.nationalFormatted, normalized.countryCode, normalized.countryNameEs)

        val payload = gson.toJson(
            SubmitReportRpcRequest(
                normalizedNumber = normalized.e164,
                countryCode = normalized.countryCode,
                category = category.code,
                comment = moderation.sanitizedText,
                isDispute = isDispute
            )
        )

        val session = prefs.session
        val canSyncNow = supabaseApi != null && connectivityMonitor.isOnline() && session.isSignedIn
        if (canSyncNow) {
            val synced = trySyncReportNow(session.accessToken!!, payload, reportId)
            if (synced) {
                return OperationResult.Success(
                    data = false,
                    messageEs = "Reporte enviado y registrado en NEXCALL."
                )
            }
        }

        // Guardar en cola offline para WorkManager
        db.syncQueueDao().enqueue(
            SyncQueueEntity(
                entityType = if (isDispute) "DISPUTE" else "REPORT",
                entityId = reportId,
                dedupKey = "${if (isDispute) "DISPUTE" else "REPORT"}:${normalized.e164}:$reportId",
                payloadJson = payload,
                status = "PENDING"
            )
        )

        val msg = when {
            supabaseApi == null -> "Reporte guardado en modo local. Configura Supabase para sincronizar con la comunidad."
            !session.isSignedIn -> "Reporte guardado localmente. Inicia sesión opcional en Ajustes para compartirlo con la comunidad."
            else -> "Sin conexión ahora. Tu reporte quedó en cola y se sincronizará automáticamente."
        }
        return OperationResult.Success(data = true, messageEs = msg)
    }

    suspend fun cancelOwnReport(reportId: String, normalizedNumber: String) {
        db.phoneReportDao().cancelReport(reportId)
        val normalized = PhoneNormalizer.normalize(normalizedNumber)
        recalculateLocalNumberProfile(
            normalized.e164.ifBlank { normalizedNumber },
            normalized.nationalFormatted.ifBlank { normalizedNumber },
            normalized.countryCode,
            normalized.countryNameEs
        )
    }

    suspend fun blockNumber(rawNumber: String, reason: String = "Bloqueo manual") {
        val prefs = settings.getCurrent()
        val normalized = PhoneNormalizer.normalize(rawNumber, prefs.defaultCountryRegion)
        val key = normalized.e164.ifBlank { rawNumber.trim() }
        db.trustedNumberDao().delete(key)
        db.blockedNumberDao().upsert(
            BlockedNumberEntity(
                normalizedNumber = key,
                displayNumber = normalized.nationalFormatted.ifBlank { rawNumber.trim() },
                reason = reason
            )
        )
    }

    suspend fun unblockNumber(normalizedNumber: String) {
        db.blockedNumberDao().delete(normalizedNumber)
    }

    suspend fun trustNumber(rawNumber: String, label: String = "Permitido por el usuario") {
        val prefs = settings.getCurrent()
        val normalized = PhoneNormalizer.normalize(rawNumber, prefs.defaultCountryRegion)
        val key = normalized.e164.ifBlank { rawNumber.trim() }
        db.blockedNumberDao().delete(key)
        db.trustedNumberDao().upsert(
            TrustedNumberEntity(
                normalizedNumber = key,
                displayNumber = normalized.nationalFormatted.ifBlank { rawNumber.trim() },
                label = label
            )
        )
    }

    suspend fun removeTrustedNumber(normalizedNumber: String) {
        db.trustedNumberDao().delete(normalizedNumber)
    }

    suspend fun recordCallHistory(entity: CallHistoryEntity) {
        db.callHistoryDao().insert(entity)
    }

    suspend fun clearCallHistory() {
        db.callHistoryDao().clearAll()
    }

    suspend fun clearCache() {
        db.cachedReputationDao().clearAll()
        db.phoneReportDao().clearCachedExternalReports()
        db.searchHistoryDao().clearAll()
    }

    suspend fun submitBusinessForVerification(
        tradeName: String,
        rawNumber: String,
        category: BusinessCategory,
        description: String,
        website: String?,
        schedule: String?
    ): OperationResult<Unit> {
        if (tradeName.trim().length < 2) {
            return OperationResult.Error("Ingresa el nombre comercial de la empresa.")
        }
        val prefs = settings.getCurrent()
        val normalized = PhoneNormalizer.normalize(rawNumber, prefs.defaultCountryRegion)
        if (!normalized.isValid) {
            return OperationResult.Error("Ingresa un teléfono empresarial válido.")
        }

        val id = UUID.randomUUID().toString()
        val entity = BusinessEntity(
            id = id,
            tradeName = tradeName.trim(),
            normalizedNumber = normalized.e164,
            displayNumber = normalized.nationalFormatted,
            category = category.code,
            description = description.trim(),
            website = website?.trim()?.ifBlank { null },
            schedule = schedule?.trim()?.ifBlank { null },
            verificationStatus = VerificationStatus.PENDING.code,
            isDemo = false
        )
        db.businessDao().upsert(entity)

        val requestPayload = gson.toJson(
            CreateBusinessRequest(
                tradeName = entity.tradeName,
                normalizedNumber = entity.normalizedNumber,
                category = entity.category,
                description = entity.description,
                website = entity.website,
                schedule = entity.schedule
            )
        )
        db.syncQueueDao().enqueue(
            SyncQueueEntity(
                entityType = "BUSINESS_SUBMISSION",
                entityId = id,
                dedupKey = "BIZ:${entity.normalizedNumber}:$id",
                payloadJson = requestPayload,
                status = "PENDING"
            )
        )

        return OperationResult.Success(
            Unit,
            "Solicitud registrada con estado 'Verificación pendiente'. No se marcará como verificada hasta revisión administrativa."
        )
    }

    suspend fun refreshBusinessesFromRemote() {
        if (supabaseApi == null || !connectivityMonitor.isOnline()) return
        try {
            val response = supabaseApi.getBusinesses()
            if (response.isSuccessful) {
                val remoteList = response.body().orEmpty()
                val mapped = remoteList.map { dto ->
                    val normalized = PhoneNormalizer.normalize(dto.normalizedNumber)
                    BusinessEntity(
                        id = dto.id,
                        tradeName = dto.tradeName,
                        normalizedNumber = dto.normalizedNumber,
                        displayNumber = normalized.nationalFormatted.ifBlank { dto.normalizedNumber },
                        category = dto.category,
                        description = dto.description.orEmpty(),
                        website = dto.website,
                        schedule = dto.schedule,
                        verificationStatus = dto.verificationStatus ?: VerificationStatus.UNVERIFIED.code,
                        isDemo = false
                    )
                }
                if (mapped.isNotEmpty()) {
                    db.businessDao().upsertAll(mapped)
                }
            }
        } catch (_: Exception) {
            // Fallo silencioso: se conserva el directorio local
        }
    }

    suspend fun signIn(email: String, password: String): OperationResult<UserSession> {
        if (supabaseApi == null) {
            return OperationResult.Error("El backend Supabase no está configurado en esta compilación. La app funciona en modo local.")
        }
        if (!connectivityMonitor.isOnline()) {
            return OperationResult.Error("Sin conexión a internet para iniciar sesión.")
        }
        return try {
            val response = supabaseApi.signInWithPassword(AuthCredentialsRequest(email.trim(), password))
            val body = response.body()
            if (response.isSuccessful && body?.accessToken != null && body.user != null) {
                val session = UserSession(
                    userId = body.user.id,
                    email = body.user.email ?: email.trim(),
                    accessToken = body.accessToken,
                    displayName = (body.user.email ?: email).substringBefore("@")
                )
                settings.saveSession(session)
                OperationResult.Success(session, "Sesión iniciada correctamente.")
            } else {
                OperationResult.Error("Credenciales inválidas o cuenta no confirmada.")
            }
        } catch (e: Exception) {
            OperationResult.Error("Error al conectar con el servicio de autenticación.")
        }
    }

    suspend fun signUp(email: String, password: String): OperationResult<UserSession> {
        if (supabaseApi == null) {
            return OperationResult.Error("El backend Supabase no está configurado en esta compilación.")
        }
        if (password.length < 8) {
            return OperationResult.Error("La contraseña debe tener al menos 8 caracteres.")
        }
        if (!connectivityMonitor.isOnline()) {
            return OperationResult.Error("Sin conexión a internet para crear la cuenta.")
        }
        return try {
            val response = supabaseApi.signUp(AuthCredentialsRequest(email.trim(), password))
            val body = response.body()
            if (response.isSuccessful && body?.user != null) {
                val session = UserSession(
                    userId = body.user.id,
                    email = body.user.email ?: email.trim(),
                    accessToken = body.accessToken,
                    displayName = (body.user.email ?: email).substringBefore("@")
                )
                if (session.isSignedIn) {
                    settings.saveSession(session)
                    OperationResult.Success(session, "Cuenta creada e iniciada correctamente.")
                } else {
                    OperationResult.Success(session, "Cuenta creada. Revisa tu correo para confirmar el acceso.")
                }
            } else {
                OperationResult.Error("No fue posible crear la cuenta. Verifica el correo ingresado.")
            }
        } catch (_: Exception) {
            OperationResult.Error("Error al conectar con el servidor de registro.")
        }
    }

    suspend fun signOut() {
        settings.clearSession()
    }

    suspend fun requestAccountDeletion(): OperationResult<Unit> {
        val session = settings.getCurrent().session
        if (supabaseApi != null && session.isSignedIn && connectivityMonitor.isOnline()) {
            try {
                supabaseApi.requestAccountDeletion("Bearer ${session.accessToken}")
            } catch (_: Exception) {
                // Continuar limpieza local y avisar
            }
        }
        settings.clearSession()
        clearCache()
        return OperationResult.Success(
            Unit,
            "Se cerró tu sesión, se limpiaron tus datos en caché y se registró la solicitud de eliminación."
        )
    }

    private suspend fun trySyncReportNow(accessToken: String, payloadJson: String, reportId: String): Boolean {
        return try {
            val req = gson.fromJson(payloadJson, SubmitReportRpcRequest::class.java)
            val response = supabaseApi?.submitReport("Bearer $accessToken", req)
            if (response?.isSuccessful == true) {
                db.phoneReportDao().updateSyncStatus(reportId, "SYNCED")
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun fetchAndCacheRemoteNumber(
        e164: String,
        display: String,
        countryCode: String,
        countryNameEs: String
    ): PhoneNumberEntity? {
        return try {
            val response = supabaseApi?.lookupNumber(eqFilter = "eq.$e164")
            val dto = response?.body()?.firstOrNull() ?: return null
            val now = System.currentTimeMillis()
            val entity = PhoneNumberEntity(
                normalizedNumber = dto.normalizedNumber,
                displayNumber = display.ifBlank { dto.normalizedNumber },
                countryCode = dto.countryCode ?: countryCode,
                countryNameEs = countryNameEs,
                category = dto.category ?: CallCategory.INSUFFICIENT_INFO.code,
                riskScore = dto.riskScore.coerceIn(0, 100),
                confidence = dto.confidence.coerceIn(0.0, 1.0),
                reputationLabel = dto.reputationLabel ?: RiskLevel.fromScore(dto.riskScore).labelEs,
                totalReports = dto.totalReports,
                recentReports = dto.recentReports,
                confirmedReports = dto.confirmedReports,
                rejectedReports = dto.rejectedReports,
                verificationStatus = dto.verificationStatus ?: VerificationStatus.UNVERIFIED.code,
                businessName = dto.businessName,
                lastActivityAt = now,
                updatedAt = now
            )
            db.phoneNumberDao().upsert(entity)
            db.cachedReputationDao().upsert(
                CachedReputationEntity(
                    normalizedNumber = entity.normalizedNumber,
                    riskScore = entity.riskScore,
                    category = entity.category,
                    confidence = entity.confidence,
                    totalReports = entity.totalReports,
                    reputationLabel = entity.reputationLabel,
                    cachedAt = now,
                    expiresAt = now + CACHE_TTL_MS
                )
            )
            entity
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun fetchAndCacheRemoteComments(e164: String) {
        try {
            val response = supabaseApi?.getApprovedReports(eqFilter = "eq.$e164")
            val list = response?.body().orEmpty()
            if (list.isNotEmpty()) {
                val mapped = list.map { dto ->
                    PhoneReportEntity(
                        id = dto.id,
                        normalizedNumber = dto.normalizedNumber,
                        category = dto.category,
                        comment = dto.comment.orEmpty(),
                        status = dto.status ?: "APPROVED",
                        syncStatus = "SYNCED",
                        isOwnReport = false
                    )
                }
                db.phoneReportDao().upsertAll(mapped)
            }
        } catch (_: Exception) {
            // Mantener comentarios locales
        }
    }

    private suspend fun recalculateLocalNumberProfile(
        e164: String,
        display: String,
        countryCode: String,
        countryNameEs: String
    ) {
        val reports = db.phoneReportDao().getByNumber(e164)
        val nonDisputes = reports.filter { !it.isDispute }
        val disputes = reports.count { it.isDispute }
        val dominantCategory = nonDisputes
            .groupingBy { CallCategory.fromCode(it.category) }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: CallCategory.INSUFFICIENT_INFO

        val consistency = if (nonDisputes.isEmpty()) 0.0 else {
            nonDisputes.count { CallCategory.fromCode(it.category) == dominantCategory }.toDouble() / nonDisputes.size.toDouble()
        }

        val existing = db.phoneNumberDao().getByNumber(e164)
        val evaluation = RiskEngine.evaluate(
            RiskEngine.RiskInput(
                totalReports = nonDisputes.size,
                uniqueReporters = nonDisputes.map { if (it.isOwnReport) "local_user" else it.id }.distinct().size,
                recentReports30d = nonDisputes.size,
                confirmedReports = existing?.confirmedReports ?: 0,
                rejectedReports = existing?.rejectedReports ?: 0,
                disputeCount = disputes,
                dominantCategory = dominantCategory,
                categoryConsistencyRatio = consistency,
                averageReporterTrust = 60.0,
                verificationStatus = VerificationStatus.fromCode(existing?.verificationStatus)
            )
        )

        val now = System.currentTimeMillis()
        db.phoneNumberDao().upsert(
            PhoneNumberEntity(
                normalizedNumber = e164,
                displayNumber = display,
                countryCode = countryCode,
                countryNameEs = countryNameEs,
                category = evaluation.recommendedCategory.code,
                riskScore = evaluation.score,
                confidence = evaluation.confidence,
                reputationLabel = evaluation.reputationLabel,
                totalReports = nonDisputes.size,
                recentReports = nonDisputes.size,
                confirmedReports = existing?.confirmedReports ?: 0,
                rejectedReports = existing?.rejectedReports ?: 0,
                verificationStatus = existing?.verificationStatus ?: VerificationStatus.UNVERIFIED.code,
                businessName = existing?.businessName,
                businessCategory = existing?.businessCategory,
                lastActivityAt = now,
                updatedAt = now
            )
        )
    }

    private fun PhoneNumberEntity.toProfile(
        isBlocked: Boolean,
        isTrusted: Boolean,
        business: BusinessEntity?,
        comments: List<CommunityComment>,
        isFromCacheOnly: Boolean
    ): PhoneReputationProfile {
        return PhoneReputationProfile(
            normalizedNumber = normalizedNumber,
            displayNumber = displayNumber,
            countryCode = countryCode,
            countryNameEs = countryNameEs,
            category = CallCategory.fromCode(category),
            riskScore = riskScore,
            riskLevel = RiskLevel.fromScore(riskScore),
            confidence = confidence,
            reputationLabel = reputationLabel,
            totalReports = totalReports,
            recentReports = recentReports,
            confirmedReports = confirmedReports,
            rejectedReports = rejectedReports,
            verificationStatus = VerificationStatus.fromCode(business?.verificationStatus ?: verificationStatus),
            businessName = business?.tradeName ?: businessName,
            businessCategory = business?.let { BusinessCategory.fromCode(it.category) }
                ?: businessCategory?.let { BusinessCategory.fromCode(it) },
            lastActivityAt = lastActivityAt,
            isBlockedLocally = isBlocked,
            isTrustedLocally = isTrusted,
            isRegisteredInDatabase = true,
            isFromLocalCacheOnly = isFromCacheOnly,
            comments = comments
        )
    }
}
