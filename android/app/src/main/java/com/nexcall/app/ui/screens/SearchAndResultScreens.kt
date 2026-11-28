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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nexcall.app.data.local.SearchHistoryEntity
import com.nexcall.app.domain.model.CallCategory
import com.nexcall.app.domain.model.PhoneReputationProfile
import com.nexcall.app.domain.model.VerificationStatus
import com.nexcall.app.ui.components.RiskBadge
import com.nexcall.app.ui.components.SectionHeader
import com.nexcall.app.ui.components.SubtleDivider
import com.nexcall.app.ui.components.formatTimestamp
import com.nexcall.app.ui.theme.NexcallAmber
import com.nexcall.app.ui.theme.NexcallEmerald
import com.nexcall.app.ui.theme.NexcallSoftRed
import com.nexcall.app.ui.viewmodel.LookupUiState

@Composable
fun SearchScreen(
    lookupState: LookupUiState,
    recentSearches: List<SearchHistoryEntity>,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onOpenDirectory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeader(
            title = "Buscador inverso",
            subtitle = "Consulta números de Colombia (+57), nacionales o internacionales."
        )

        OutlinedTextField(
            value = lookupState.query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Número telefónico") },
            placeholder = { Text("Ej: 300 123 4567 o +57 601 234 5678") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(
                onSearch = { onSearch(lookupState.query) }
            ),
            trailingIcon = {
                IconButton(onClick = { onSearch(lookupState.query) }) {
                    Icon(Icons.Rounded.Search, contentDescription = "Buscar")
                }
            }
        )

        Button(
            onClick = { onSearch(lookupState.query) },
            modifier = Modifier.fillMaxWidth(),
            enabled = lookupState.query.isNotBlank() && !lookupState.isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = NexcallEmerald,
                contentColor = Color(0xFF052E20)
            )
        ) {
            if (lookupState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Consultando...")
            } else {
                Text("Buscar reputación", fontWeight = FontWeight.SemiBold)
            }
        }

        if (!lookupState.errorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = NexcallSoftRed.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, NexcallSoftRed.copy(alpha = 0.4f))
            ) {
                Text(
                    text = lookupState.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NexcallSoftRed,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        OutlinedButton(
            onClick = onOpenDirectory,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Explorar directorio empresarial")
        }

        if (recentSearches.isNotEmpty()) {
            SectionHeader(title = "Búsquedas recientes")
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Column {
                    recentSearches.forEachIndexed { idx, item ->
                        Surface(
                            onClick = { onSearch(item.normalizedNumber) },
                            color = Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(item.displayNumber, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = CallCategory.fromCode(item.category).labelEs,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Riesgo ${item.riskScore}/100",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (idx < recentSearches.lastIndex) SubtleDivider()
                    }
                }
            }
        }
    }
}

@Composable
fun ResultScreen(
    profile: PhoneReputationProfile?,
    onBack: () -> Unit,
    onReport: (String, Boolean) -> Unit,
    onBlockToggle: (PhoneReputationProfile) -> Unit,
    onTrustToggle: (PhoneReputationProfile) -> Unit,
    onCancelOwnReport: (String, String) -> Unit
) {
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
            Text(
                text = "Resultado de consulta",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (profile == null) {
            Text(
                text = "Realiza una búsqueda desde el buscador inverso para ver los detalles de un número.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }

        // Encabezado del número
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = profile.displayNumber,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${profile.normalizedNumber} · ${profile.countryNameEs}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!profile.isRegisteredInDatabase) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "Número no registrado en NEXCALL",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Text(
                        text = "No existen reportes suficientes para clasificar este número. La ausencia de reportes no garantiza que sea seguro.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    RiskBadge(score = profile.riskScore, level = profile.riskLevel)
                    Text(
                        text = profile.category.labelEs,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = profile.reputationLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!profile.businessName.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = if (profile.verificationStatus == VerificationStatus.VERIFIED) NexcallEmerald else NexcallAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${profile.businessName} (${profile.verificationStatus.labelEs})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (profile.isFromLocalCacheOnly) {
                    Text(
                        text = "Consulta resuelta con datos locales / caché sin conexión al servidor central.",
                        style = MaterialTheme.typography.labelMedium,
                        color = NexcallAmber
                    )
                }
            }
        }

        // Métricas verificables
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DetailRow("Reportes totales", profile.totalReports.toString())
                DetailRow("Reportes recientes", profile.recentReports.toString())
                DetailRow("Estado de verificación", profile.verificationStatus.labelEs)
                DetailRow("Nivel de confianza estimado", "${(profile.confidence * 100).toInt()}%")
                DetailRow("Última actividad", formatTimestamp(profile.lastActivityAt))
                Text(
                    text = "Nota: la puntuación refleja evidencia comunitaria estimada y puede cambiar con el tiempo; no constituye certeza absoluta.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        // Acciones reales: Reportar, Bloquear/Desbloquear, Permitir, Disputar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onReport(profile.normalizedNumber, false) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NexcallEmerald,
                    contentColor = Color(0xFF052E20)
                )
            ) {
                Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reportar", fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = { onBlockToggle(profile) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (profile.isBlockedLocally) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                    contentDescription = null,
                    tint = if (profile.isBlockedLocally) NexcallEmerald else NexcallSoftRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (profile.isBlockedLocally) "Desbloquear" else "Bloquear")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { onTrustToggle(profile) },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (profile.isTrustedLocally) "Quitar de permitidos" else "Permitir siempre")
            }
            TextButton(
                onClick = { onReport(profile.normalizedNumber, true) },
                modifier = Modifier.weight(1f)
            ) {
                Text("Informar error")
            }
        }

        // Comentarios comunitarios moderados
        SectionHeader(
            title = "Comentarios comunitarios (${profile.comments.size})",
            subtitle = "Moderados para proteger la privacidad y evitar abusos"
        )

        if (profile.comments.isEmpty()) {
            Text(
                text = "Aún no hay comentarios comunitarios visibles para este número.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                profile.comments.forEach { comment ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = comment.category.labelEs,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = NexcallEmerald
                                )
                                Text(
                                    text = formatTimestamp(comment.createdAt),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (comment.comment.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(comment.comment, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (comment.isOwnReport) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { onCancelOwnReport(comment.id, profile.normalizedNumber) }) {
                                        Text("Cancelar mi reporte", color = NexcallSoftRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
