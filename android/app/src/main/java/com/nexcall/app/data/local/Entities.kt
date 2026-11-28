package com.nexcall.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "phone_numbers",
    indices = [
        Index(value = ["normalizedNumber"], unique = true),
        Index(value = ["category"]),
        Index(value = ["riskScore"])
    ]
)
data class PhoneNumberEntity(
    @PrimaryKey val normalizedNumber: String,
    val displayNumber: String,
    val countryCode: String,
    val countryNameEs: String,
    val category: String,
    val riskScore: Int,
    val confidence: Double,
    val reputationLabel: String,
    val totalReports: Int,
    val recentReports: Int,
    val confirmedReports: Int,
    val rejectedReports: Int,
    val verificationStatus: String,
    val businessName: String? = null,
    val businessCategory: String? = null,
    val lastActivityAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "phone_reports",
    indices = [
        Index(value = ["normalizedNumber"]),
        Index(value = ["syncStatus"]),
        Index(value = ["createdAt"])
    ]
)
data class PhoneReportEntity(
    @PrimaryKey val id: String,
    val normalizedNumber: String,
    val category: String,
    val comment: String,
    val isDispute: Boolean = false,
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED, CANCELLED
    val syncStatus: String = "LOCAL_ONLY", // LOCAL_ONLY, QUEUED, SYNCED, FAILED
    val isOwnReport: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "call_history",
    indices = [
        Index(value = ["normalizedNumber"]),
        Index(value = ["timestamp"])
    ]
)
data class CallHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val normalizedNumber: String,
    val displayNumber: String,
    val category: String,
    val riskScore: Int,
    val reportCount: Int,
    val screeningAction: String,
    val reasonEs: String,
    val callerVerificationStatus: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "blocked_numbers",
    indices = [Index(value = ["normalizedNumber"], unique = true)]
)
data class BlockedNumberEntity(
    @PrimaryKey val normalizedNumber: String,
    val displayNumber: String,
    val reason: String,
    val createdAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false
)

@Entity(
    tableName = "trusted_numbers",
    indices = [Index(value = ["normalizedNumber"], unique = true)]
)
data class TrustedNumberEntity(
    @PrimaryKey val normalizedNumber: String,
    val displayNumber: String,
    val label: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "businesses",
    indices = [
        Index(value = ["normalizedNumber"]),
        Index(value = ["category"]),
        Index(value = ["verificationStatus"])
    ]
)
data class BusinessEntity(
    @PrimaryKey val id: String,
    val tradeName: String,
    val normalizedNumber: String,
    val displayNumber: String,
    val category: String,
    val description: String,
    val website: String? = null,
    val schedule: String? = null,
    val verificationStatus: String = "UNVERIFIED",
    val isDemo: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "search_history",
    indices = [Index(value = ["searchedAt"])]
)
data class SearchHistoryEntity(
    @PrimaryKey val normalizedNumber: String,
    val displayNumber: String,
    val category: String,
    val riskScore: Int,
    val searchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val key: String,
    val value: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "cached_reputation",
    indices = [Index(value = ["expiresAt"])]
)
data class CachedReputationEntity(
    @PrimaryKey val normalizedNumber: String,
    val riskScore: Int,
    val category: String,
    val confidence: Double,
    val totalReports: Int,
    val reputationLabel: String,
    val cachedAt: Long = System.currentTimeMillis(),
    val expiresAt: Long
)

@Entity(
    tableName = "sync_queue",
    indices = [
        Index(value = ["status"]),
        Index(value = ["dedupKey"], unique = true)
    ]
)
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String, // REPORT, DISPUTE, BLOCK, UNBLOCK, BUSINESS_SUBMISSION
    val entityId: String,
    val dedupKey: String,
    val payloadJson: String,
    val status: String = "PENDING", // PENDING, IN_PROGRESS, FAILED, DONE
    val retryCount: Int = 0,
    val lastError: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
