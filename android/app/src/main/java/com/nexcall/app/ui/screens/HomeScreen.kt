package com.nexcall.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexcall.app.domain.model.DashboardSummary
import com.nexcall.app.domain.model.ProtectionHealthStatus
import com.nexcall.app.domain.model.ProtectionMode
import com.nexcall.app.domain.model.ProtectionStateSnapshot
import com.nexcall.app.ui.components.MetricCell
import com.nexcall.app.ui.components.NexcallBrandHeader
import com.nexcall.app.ui.components.ProtectionStatusBanner
import com.nexcall.app.ui.components.SectionHeader
import com.nexcall.app.ui.components.formatTimestamp
import com.nexcall.app.ui.theme.NexcallAmber
import com.nexcall.app.ui.theme.NexcallEmerald
import com.nexcall.app.ui.theme.NexcallSoftRed

@Composable
fun HomeScreen(
    protectionState: ProtectionStateSnapshot,
    summary: DashboardSummary,
    protectionMode: ProtectionMode,
    isSyncing: Boolean,
    onRequestCallScreeningRole: () -> Unit,
    onRequestNotifications: () -> Unit,
    onManualSync: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBlocked: () -> Unit,
    onOpenDirectory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        NexcallBrandHeader()

        // Indicador real de estado de protección
        val bannerAction = when (protectionState.health) {
            ProtectionHealthStatus.INACTIVE -> "Activar identificación de llamadas"
            ProtectionHealthStatus.PARTIAL -> if (!protectionState.isNotificationsGranted) {
                "Permitir notificaciones de alerta"
            } else {
                "Revisar sincronización"
            }
            ProtectionHealthStatus.ACTIVE -> null
        }

        ProtectionStatusBanner(
            status = protectionState.health,
            actionLabel = bannerAction,
            onActionClick = {
                when {
                    !protectionState.isCallScreeningRoleHeld -> onRequestCallScreeningRole()
                    !protectionState.isNotificationsGranted -> onRequestNotifications()
                    else -> onManualSync()
                }
            }
        )

        // Acceso rápido al buscador inverso
        Surface(
            onClick = onOpenSearch,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = NexcallEmerald,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Buscar número (+57, nacional o internacional)...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Estado real del servicio y sincronización
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusLine(
                    label = "Servicio de identificación",
                    value = if (protectionState.isCallScreeningRoleHeld) "Habilitado (${protectionMode.titleEs})" else "Inactivo en Android"
                )
                StatusLine(
                    label = "Modo de datos",
                    value = when {
                        !protectionState.isBackendConfigured -> "Modo local (sin backend configurado)"
                        protectionState.isOnline -> "Conectado a comunidad NEXCALL"
                        else -> "Sin internet (usando caché local)"
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sincronización: ${if (isSyncing) "En curso..." else formatTimestamp(protectionState.lastSyncTimestamp)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (protectionState.pendingSyncCount > 0) {
                            Text(
                                text = "${protectionState.pendingSyncCount} elemento(s) en cola local",
                                style = MaterialTheme.typography.labelMedium,
                                color = NexcallAmber
                            )
                        }
                    }
                    Surface(
                        onClick = onManualSync,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sincronizar", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Resumen real de actividad (basado exclusivamente en datos registrados en Room)
        SectionHeader(
            title = "Resumen de actividad",
            subtitle = "Datos reales registrados localmente por NEXCALL"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCell(
                label = "Identificadas",
                value = summary.identifiedCallsCount.toString(),
                accent = NexcallEmerald,
                modifier = Modifier.weight(1f)
            )
            MetricCell(
                label = "Sospechosas",
                value = summary.suspiciousCallsCount.toString(),
                accent = NexcallAmber,
                modifier = Modifier.weight(1f)
            )
            MetricCell(
                label = "Reportes",
                value = summary.communityReportsCount.toString(),
                accent = NexcallSoftRed,
                modifier = Modifier.weight(1f)
            )
        }

        // Accesos directos limpios
        SectionHeader(title = "Accesos rápidos")

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickShortcutTile(
                    icon = Icons.Rounded.History,
                    title = "Historial",
                    subtitle = "Llamadas evaluadas",
                    onClick = onOpenHistory,
                    modifier = Modifier.weight(1f)
                )
                QuickShortcutTile(
                    icon = Icons.Rounded.Block,
                    title = "Bloqueados",
                    subtitle = "Lista local activa",
                    onClick = onOpenBlocked,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickShortcutTile(
                    icon = Icons.Rounded.Business,
                    title = "Directorio",
                    subtitle = "Empresas y líneas",
                    onClick = onOpenDirectory,
                    modifier = Modifier.weight(1f)
                )
                QuickShortcutTile(
                    icon = Icons.Rounded.Settings,
                    title = "Configuración",
                    subtitle = "Privacidad y tema",
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StatusLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun QuickShortcutTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = NexcallEmerald, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
