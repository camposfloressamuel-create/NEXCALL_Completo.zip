package com.nexcall.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nexcall.app.data.local.BlockedNumberEntity
import com.nexcall.app.data.local.CallHistoryEntity
import com.nexcall.app.data.local.TrustedNumberEntity
import com.nexcall.app.data.preferences.NexcallPreferences
import com.nexcall.app.domain.model.CallCategory
import com.nexcall.app.domain.model.ProtectionMode
import com.nexcall.app.domain.model.RiskLevel
import com.nexcall.app.domain.model.ScreeningAction
import com.nexcall.app.ui.components.RiskBadge
import com.nexcall.app.ui.components.SectionHeader
import com.nexcall.app.ui.components.formatTimestamp
import com.nexcall.app.ui.theme.NexcallEmerald
import com.nexcall.app.ui.theme.NexcallSoftRed
import kotlin.math.roundToInt

@Composable
fun ActivityHistoryScreen(
    history: List<CallHistoryEntity>,
    onLookup: (String) -> Unit,
    onReport: (String) -> Unit,
    onBlock: (String) -> Unit,
    onTrust: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = "Historial de llamadas",
                subtitle = "Solo llamadas evaluadas por NEXCALL (sin leer tu registro privado).",
                modifier = Modifier.weight(1f)
            )
            if (history.isNotEmpty()) {
                TextButton(onClick = onClearHistory) {
                    Text("Limpiar", color = NexcallSoftRed)
                }
            }
        }

        if (history.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Aún no hay llamadas evaluadas", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Cuando recibas una llamada con NEXCALL activado como identificador, aparecerá aquí con su clasificación y acción aplicada.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            history.forEach { item ->
                val cat = CallCategory.fromCode(item.category)
                val actionLabel = ScreeningAction.entries.firstOrNull { it.code == item.screeningAction }?.labelEs
                    ?: item.screeningAction

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(item.displayNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${formatTimestamp(item.timestamp)} · $actionLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            RiskBadge(score = item.riskScore, level = RiskLevel.fromScore(item.riskScore))
                        }

                        Text(
                            text = "${cat.labelEs} · ${item.reportCount} reporte(s) · ${item.callerVerificationStatus}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onLookup(item.normalizedNumber) }) {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Buscar")
                            }
                            TextButton(onClick = { onReport(item.normalizedNumber) }) {
                                Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reportar")
                            }
                            TextButton(onClick = { onBlock(item.normalizedNumber) }) {
                                Icon(Icons.Rounded.Block, contentDescription = null, tint = NexcallSoftRed, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Bloquear", color = NexcallSoftRed)
                            }
                            TextButton(onClick = { onTrust(item.normalizedNumber) }) {
                                Text("Permitir")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProtectionScreen(
    prefs: NexcallPreferences,
    isContactsPermissionGranted: Boolean,
    blockedCount: Int,
    trustedCount: Int,
    onSelectMode: (ProtectionMode) -> Unit,
    onToggleAllowContacts: (Boolean) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onToggleBlockHighConfidence: (Boolean) -> Unit,
    onToggleSilenceSuspicious: (Boolean) -> Unit,
    onThresholdChange: (Int) -> Unit,
    onToggleCategory: (CallCategory) -> Unit,
    onOpenBlockedList: () -> Unit,
    onOpenTrustedList: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeader(
            title = "Nivel de protección",
            subtitle = "Controla cómo actúa NEXCALL ante llamadas sospechosas."
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ProtectionMode.entries.forEach { mode ->
                val selected = prefs.protectionMode == mode
                Surface(
                    onClick = { onSelectMode(mode) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) NexcallEmerald.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) NexcallEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        RadioButton(selected = selected, onClick = { onSelectMode(mode) })
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(mode.titleEs, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = mode.descriptionEs,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Reglas rápidas y excepciones
        SectionHeader(title = "Reglas de filtrado")

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ToggleRow(
                    title = "Permitir contactos locales",
                    subtitle = if (isContactsPermissionGranted) {
                        "Verifica localmente en tu agenda sin subir ningún contacto."
                    } else {
                        "Requiere permiso opcional de contactos (100% local)."
                    },
                    checked = prefs.allowLocalContacts && isContactsPermissionGranted,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable && !isContactsPermissionGranted) {
                            onRequestContactsPermission()
                        }
                        onToggleAllowContacts(wantEnable)
                    }
                )
                ToggleRow(
                    title = "Bloquear spam con alta confianza",
                    subtitle = "Solo cuando existan múltiples reportes confiables.",
                    checked = prefs.blockHighConfidenceSpam,
                    onCheckedChange = onToggleBlockHighConfidence
                )
                ToggleRow(
                    title = "Silenciar llamadas sospechosas",
                    subtitle = "Evita que el teléfono suene ante números de riesgo elevado.",
                    checked = prefs.silenceSuspiciousCalls,
                    onCheckedChange = onToggleSilenceSuspicious
                )
            }
        }

        if (prefs.protectionMode == ProtectionMode.CUSTOM) {
            SectionHeader(
                title = "Reglas personalizadas",
                subtitle = "Umbral mínimo de riesgo: ${prefs.customRiskThreshold}/100"
            )
            Slider(
                value = prefs.customRiskThreshold.toFloat(),
                onValueChange = { onThresholdChange(it.roundToInt()) },
                valueRange = 20f..95f
            )
            Text("Categorías a filtrar:", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CallCategory.blockableCategories.forEach { category ->
                    FilterChip(
                        selected = category in prefs.customBlockedCategories,
                        onClick = { onToggleCategory(category) },
                        label = { Text(category.labelEs) }
                    )
                }
            }
        }

        // Acceso a listas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onOpenBlockedList,
                modifier = Modifier.weight(1f)
            ) {
                Text("Bloqueados ($blockedCount)")
            }
            OutlinedButton(
                onClick = onOpenTrustedList,
                modifier = Modifier.weight(1f)
            ) {
                Text("Permitidos ($trustedCount)")
            }
        }
    }
}

@Composable
fun BlockedNumbersScreen(
    blocked: List<BlockedNumberEntity>,
    onBack: () -> Unit,
    onAddBlocked: (String, String) -> Unit,
    onRemoveBlocked: (String) -> Unit
) {
    var inputNumber by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("Bloqueo manual") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
            }
            Text("Lista de bloqueados", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }

        OutlinedTextField(
            value = inputNumber,
            onValueChange = { inputNumber = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Bloquear número") },
            placeholder = { Text("+57 300 000 0000") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )

        OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Motivo (opcional)") },
            singleLine = true
        )

        Button(
            onClick = {
                if (inputNumber.isNotBlank()) {
                    onAddBlocked(inputNumber, reason.ifBlank { "Bloqueo manual" })
                    inputNumber = ""
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NexcallSoftRed, contentColor = Color.White)
        ) {
            Text("Agregar a bloqueados")
        }

        if (blocked.isEmpty()) {
            Text(
                text = "No tienes números bloqueados manualmente.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            blocked.forEach { item ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.displayNumber, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${item.reason} · ${formatTimestamp(item.createdAt)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onRemoveBlocked(item.normalizedNumber) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Desbloquear", tint = NexcallSoftRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrustedNumbersScreen(
    trusted: List<TrustedNumberEntity>,
    onBack: () -> Unit,
    onAddTrusted: (String, String) -> Unit,
    onRemoveTrusted: (String) -> Unit
) {
    var inputNumber by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("Número de confianza") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
            }
            Text("Lista de permitidos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }

        OutlinedTextField(
            value = inputNumber,
            onValueChange = { inputNumber = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Número a permitir siempre") },
            placeholder = { Text("+57 300 000 0000") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )

        OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Etiqueta") },
            singleLine = true
        )

        Button(
            onClick = {
                if (inputNumber.isNotBlank()) {
                    onAddTrusted(inputNumber, label.ifBlank { "Permitido" })
                    inputNumber = ""
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NexcallEmerald, contentColor = Color(0xFF052E20))
        ) {
            Text("Agregar a permitidos", fontWeight = FontWeight.SemiBold)
        }

        if (trusted.isEmpty()) {
            Text(
                text = "Aún no has agregado excepciones permitidas.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            trusted.forEach { item ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.displayNumber, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onRemoveTrusted(item.normalizedNumber) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Quitar", tint = NexcallSoftRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
