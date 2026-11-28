package com.nexcall.app.core.permissions

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.nexcall.app.core.network.ConnectivityMonitor
import com.nexcall.app.domain.model.ProtectionHealthStatus
import com.nexcall.app.domain.model.ProtectionStateSnapshot

/**
 * Verifica el estado REAL del rol CallScreeningService, permisos y conectividad.
 * Nunca reporta "Protección activa" si el rol oficial de Android no está concedido.
 */
class ProtectionStatusChecker(
    private val context: Context,
    private val connectivityMonitor: ConnectivityMonitor,
    private val isBackendConfigured: Boolean
) {

    fun isCallScreeningRoleHeld(): Boolean {
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return false
        return roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
            roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }

    fun createCallScreeningRoleIntent(): Intent? {
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return null
        return if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
            roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
        } else {
            null
        }
    }

    fun isNotificationsPermissionGranted(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isContactsPermissionGranted(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Consulta 100% local si un número existe en la agenda del usuario.
     * No almacena, no registra ni sube ningún contacto a servidores.
     */
    fun isNumberInLocalContacts(phoneNumber: String): Boolean {
        if (!isContactsPermissionGranted() || phoneNumber.isBlank()) return false
        return try {
            val lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            context.contentResolver.query(
                lookupUri,
                arrayOf(ContactsContract.PhoneLookup._ID),
                null,
                null,
                null
            )?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun buildSnapshot(
        pendingSyncCount: Int,
        lastSyncTimestamp: Long?
    ): ProtectionStateSnapshot {
        val roleHeld = isCallScreeningRoleHeld()
        val notificationsGranted = isNotificationsPermissionGranted()
        val contactsGranted = isContactsPermissionGranted()
        val online = connectivityMonitor.isOnline()

        val health = when {
            !roleHeld -> ProtectionHealthStatus.INACTIVE
            !notificationsGranted || (!online && isBackendConfigured) -> ProtectionHealthStatus.PARTIAL
            else -> ProtectionHealthStatus.ACTIVE
        }

        return ProtectionStateSnapshot(
            health = health,
            isCallScreeningRoleHeld = roleHeld,
            isNotificationsGranted = notificationsGranted,
            isContactsPermissionGranted = contactsGranted,
            isOnline = online,
            isBackendConfigured = isBackendConfigured,
            pendingSyncCount = pendingSyncCount,
            lastSyncTimestamp = lastSyncTimestamp
        )
    }
}
