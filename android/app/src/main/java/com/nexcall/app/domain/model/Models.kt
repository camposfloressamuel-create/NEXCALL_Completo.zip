package com.nexcall.app.domain.model

enum class CallCategory(
    val code: String,
    val labelEs: String,
    val isSuspiciousByDefault: Boolean,
    val isHighRiskByDefault: Boolean
) {
    KNOWN("KNOWN", "Número conocido", false, false),
    VERIFIED_BUSINESS("VERIFIED_BUSINESS", "Empresa verificada", false, false),
    CUSTOMER_SERVICE("CUSTOMER_SERVICE", "Servicio al cliente", false, false),
    TELEMARKETING("TELEMARKETING", "Telemarketing", true, false),
    ADVERTISING("ADVERTISING", "Publicidad", true, false),
    DEBT_COLLECTION("DEBT_COLLECTION", "Cobranza", true, false),
    SURVEY("SURVEY", "Encuesta", true, false),
    REPETITIVE_CALLS("REPETITIVE_CALLS", "Llamadas repetitivas", true, false),
    SPAM("SPAM", "Spam", true, false),
    POSSIBLE_SCAM("POSSIBLE_SCAM", "Posible estafa", true, true),
    IMPERSONATION("IMPERSONATION", "Suplantación", true, true),
    CONFIRMED_FRAUD("CONFIRMED_FRAUD", "Fraude confirmado por reportes confiables", true, true),
    UNKNOWN("UNKNOWN", "Número desconocido", false, false),
    INSUFFICIENT_INFO("INSUFFICIENT_INFO", "Número sin información suficiente", false, false),
    OTHER("OTHER", "Otro", false, false);

    companion object {
        fun fromCode(code: String?): CallCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: INSUFFICIENT_INFO

        val reportableCategories: List<CallCategory> = listOf(
            SPAM,
            TELEMARKETING,
            ADVERTISING,
            DEBT_COLLECTION,
            POSSIBLE_SCAM,
            IMPERSONATION,
            SURVEY,
            REPETITIVE_CALLS,
            VERIFIED_BUSINESS,
            CUSTOMER_SERVICE,
            OTHER
        )

        val blockableCategories: List<CallCategory> = listOf(
            CONFIRMED_FRAUD,
            POSSIBLE_SCAM,
            IMPERSONATION,
            SPAM,
            TELEMARKETING,
            ADVERTISING,
            DEBT_COLLECTION,
            SURVEY,
            REPETITIVE_CALLS
        )
    }
}

enum class RiskLevel(val labelEs: String, val minScore: Int, val maxScore: Int) {
    LOW("Riesgo bajo", 0, 19),
    MODERATE("Riesgo moderado", 20, 39),
    ELEVATED("Riesgo elevado", 40, 59),
    HIGH("Riesgo alto", 60, 79),
    VERY_HIGH("Riesgo muy alto", 80, 100);

    companion object {
        fun fromScore(score: Int): RiskLevel {
            val clamped = score.coerceIn(0, 100)
            return entries.first { clamped in it.minScore..it.maxScore }
        }
    }
}

enum class ProtectionMode(
    val level: Int,
    val titleEs: String,
    val descriptionEs: String
) {
    INFORMATIVE(
        1,
        "Modo 1: Informativo",
        "Solo identifica y registra las llamadas sin bloquearlas ni silenciarlas automáticamente."
    ),
    MODERATE(
        2,
        "Modo 2: Protección moderada",
        "Advierte sobre números sospechosos y silencia únicamente fraudes confirmados con alta confianza."
    ),
    ADVANCED(
        3,
        "Modo 3: Protección avanzada",
        "Bloquea fraudes confirmados, posibles estafas y spam con alta confianza; silencia llamadas sospechosas."
    ),
    CUSTOM(
        4,
        "Modo 4: Protección personalizada",
        "Tú decides qué categorías bloquear, el umbral mínimo de riesgo y las excepciones."
    );

    companion object {
        fun fromLevel(level: Int): ProtectionMode =
            entries.firstOrNull { it.level == level } ?: MODERATE
    }
}

enum class VerificationStatus(val code: String, val labelEs: String) {
    UNVERIFIED("UNVERIFIED", "No verificado"),
    PENDING("PENDING", "Verificación pendiente"),
    VERIFIED("VERIFIED", "Verificado"),
    DISPUTED("DISPUTED", "En revisión por disputa");

    companion object {
        fun fromCode(code: String?): VerificationStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: UNVERIFIED
    }
}

enum class ProtectionHealthStatus(val titleEs: String, val subtitleEs: String) {
    ACTIVE(
        "Protección activa",
        "Identificación y filtrado en tiempo real funcionando correctamente."
    ),
    PARTIAL(
        "Protección parcialmente configurada",
        "El servicio está habilitado, pero faltan ajustes recomendados o conexión para datos actualizados."
    ),
    INACTIVE(
        "Protección desactivada",
        "Activa NEXCALL como aplicación de identificación y filtrado de llamadas en Android."
    )
}

enum class ScreeningAction(val code: String, val labelEs: String) {
    ALLOWED("ALLOWED", "Permitida"),
    WARNED("WARNED", "Advertencia mostrada"),
    SILENCED("SILENCED", "Silenciada"),
    BLOCKED("BLOCKED", "Bloqueada")
}

enum class BusinessCategory(val code: String, val labelEs: String) {
    BANKS("BANKS", "Bancos"),
    COMMERCE("COMMERCE", "Comercios"),
    TELECOM("TELECOM", "Operadores de telecomunicaciones"),
    UTILITIES("UTILITIES", "Servicios públicos"),
    HEALTH("HEALTH", "Salud"),
    TRANSPORT("TRANSPORT", "Transporte"),
    DELIVERY("DELIVERY", "Entregas"),
    CUSTOMER_SUPPORT("CUSTOMER_SUPPORT", "Atención al cliente"),
    GOVERNMENT("GOVERNMENT", "Gobierno"),
    COMPANIES("COMPANIES", "Empresas"),
    OTHER("OTHER", "Otros servicios");

    companion object {
        fun fromCode(code: String?): BusinessCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: OTHER
    }
}

data class NormalizedPhone(
    val rawInput: String,
    val e164: String,
    val nationalFormatted: String,
    val countryCode: String,
    val countryNameEs: String,
    val isValid: Boolean
)

data class PhoneReputationProfile(
    val normalizedNumber: String,
    val displayNumber: String,
    val countryCode: String,
    val countryNameEs: String,
    val category: CallCategory,
    val riskScore: Int,
    val riskLevel: RiskLevel,
    val confidence: Double,
    val reputationLabel: String,
    val totalReports: Int,
    val recentReports: Int,
    val confirmedReports: Int,
    val rejectedReports: Int,
    val verificationStatus: VerificationStatus,
    val businessName: String? = null,
    val businessCategory: BusinessCategory? = null,
    val lastActivityAt: Long? = null,
    val isBlockedLocally: Boolean = false,
    val isTrustedLocally: Boolean = false,
    val isRegisteredInDatabase: Boolean = false,
    val isFromLocalCacheOnly: Boolean = false,
    val comments: List<CommunityComment> = emptyList()
)

data class CommunityComment(
    val id: String,
    val category: CallCategory,
    val comment: String,
    val createdAt: Long,
    val status: String,
    val isOwnReport: Boolean = false
)

data class ProtectionStateSnapshot(
    val health: ProtectionHealthStatus,
    val isCallScreeningRoleHeld: Boolean,
    val isNotificationsGranted: Boolean,
    val isContactsPermissionGranted: Boolean,
    val isOnline: Boolean,
    val isBackendConfigured: Boolean,
    val pendingSyncCount: Int,
    val lastSyncTimestamp: Long?
)

data class DashboardSummary(
    val identifiedCallsCount: Int = 0,
    val suspiciousCallsCount: Int = 0,
    val blockedCallsCount: Int = 0,
    val communityReportsCount: Int = 0
)

data class UserSession(
    val userId: String? = null,
    val email: String? = null,
    val accessToken: String? = null,
    val displayName: String? = null,
    val trustScore: Int = 50
) {
    val isSignedIn: Boolean get() = !userId.isNullOrBlank() && !accessToken.isNullOrBlank()
}
