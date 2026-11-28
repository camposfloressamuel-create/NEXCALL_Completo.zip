package com.nexcall.app.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.nexcall.app.MainActivity
import com.nexcall.app.R

class NexcallNotifier(private val context: Context) {

    companion object {
        const val CHANNEL_CALL_ALERTS = "nexcall_call_alerts"
        const val CHANNEL_COMMUNITY = "nexcall_community"
        const val CHANNEL_SYNC = "nexcall_sync"
    }

    fun ensureChannels() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val alerts = NotificationChannel(
            CHANNEL_CALL_ALERTS,
            "Alertas de llamadas",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos discretos cuando NEXCALL identifica o bloquea una llamada sospechosa."
        }
        val community = NotificationChannel(
            CHANNEL_COMMUNITY,
            "Reportes comunitarios",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Confirmaciones de reportes enviados o revisados."
        }
        val sync = NotificationChannel(
            CHANNEL_SYNC,
            "Sincronización y protección",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Estado de sincronización diferida y avisos de configuración."
        }
        manager.createNotificationChannels(listOf(alerts, community, sync))
    }

    fun notifyCallEvent(
        title: String,
        body: String,
        enabled: Boolean
    ) {
        if (!enabled || !canPostNotifications()) return
        ensureChannels()
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_CALL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % 100000).toInt(), notification)
    }

    fun notifyReportSubmitted(numberDisplay: String, queuedOffline: Boolean, enabled: Boolean) {
        if (!enabled || !canPostNotifications()) return
        ensureChannels()
        val body = if (queuedOffline) {
            "Tu reporte para $numberDisplay se guardó localmente y se sincronizará al recuperar conexión."
        } else {
            "Tu reporte para $numberDisplay fue registrado en la comunidad NEXCALL."
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_COMMUNITY)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Reporte registrado")
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(2001, notification)
    }

    private fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
