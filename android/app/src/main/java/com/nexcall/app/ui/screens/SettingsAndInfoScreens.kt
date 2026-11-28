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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.nexcall.app.BuildConfig
import com.nexcall.app.data.local.PhoneReportEntity
import com.nexcall.app.data.preferences.NexcallPreferences
import com.nexcall.app.domain.model.ProtectionStateSnapshot
import com.nexcall.app.ui.components.SectionHeader
import com.nexcall.app.ui.components.SubtleDivider
import com.nexcall.app.ui.components.formatTimestamp
import com.nexcall.app.ui.theme.NexcallEmerald
import com.nexcall.app.ui.theme.NexcallSoftRed

@Composable
fun SettingsScreen(
    prefs: NexcallPreferences,
    protectionState: ProtectionStateSnapshot,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleRemoteLookupCalls: (Boolean) -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onRequestCallScreeningRole: () -> Unit,
    onRequestNotificationsPermission: () -> Unit,
    onClearCache: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeader(
            title = "Ajustes",
            subtitle = "Apariencia, permisos, sincronización y privacidad."
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ToggleRow(
                    title = "Modo oscuro",
                    subtitle = "Fondo grafito predeterminado; desactívalo para modo claro.",
                    checked = prefs.darkTheme,
                    onCheckedChange = onToggleDarkTheme
                )
                SubtleDivider()
                ToggleRow(
                    title = "Notificaciones de NEXCALL",
                    subtitle = "Alertas discretas de llamadas bloqueadas o reportes.",
                    checked = prefs.notificationsEnabled,
                    onCheckedChange = { want ->
                        if (want && !protectionState.isNotificationsGranted) {
                            onRequestNotificationsPermission()
                        }
                        onToggleNotifications(want)
                    }
                )
                SubtleDivider()
                ToggleRow(
                    title = "Consulta remota en llamadas entrantes",
                    subtitle = "Complementa la caché local cuando hay internet disponible.",
                    checked = prefs.remoteLookupDuringCalls,
                    onCheckedChange = onToggleRemoteLookupCalls
                )
                SubtleDivider()
                ToggleRow(
                    title = "Sincronización automática (WorkManager)",
                    subtitle = "Envía reportes pendientes respetando batería y red.",
                    checked = prefs.autoSyncEnabled,
                    onCheckedChange = onToggleAutoSync
                )
            }
        }

        SectionHeader(title = "Permisos y sistema")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Idioma y región base: Español (Colombia, +57)",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Rol CallScreeningService: ${if (protectionState.isCallScreeningRoleHeld) "Activo" else "No asignado"}",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (!protectionState.isCallScreeningRoleHeld) {
                    OutlinedButton(onClick = onRequestCallScreeningRole) {
                        Text("Configurar rol en Android")
                    }
                }
            }
        }

        SectionHeader(title = "Cuenta, privacidad y soporte")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        ) {
            Column {
                SettingsNavRow(
                    title = "Perfil de usuario y cuenta",
                    subtitle = if (prefs.session.isSignedIn) prefs.session.email ?: "Sesión activa" else "Opcional (modo local activo)",
                    onClick = onOpenAccount
                )
                SubtleDivider()
                SettingsNavRow(
                    title = "Privacidad y Ley 1581 de 2012",
                    subtitle = "Tratamiento de datos, derechos y eliminación",
                    onClick = onOpenPrivacy
                )
                SubtleDivider()
                SettingsNavRow(
                    title = "Ayuda y solución de problemas",
                    subtitle = "Cómo activar protección y límites de Android",
                    onClick = onOpenHelp
                )
                SubtleDivider()
                SettingsNavRow(
                    title = "Acerca de NEXCALL",
                    subtitle = "Versión ${BuildConfig.VERSION_NAME}",
                    onClick = onOpenAbout
                )
            }
        }

        SectionHeader(title = "Mantenimiento local")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onClearCache, modifier = Modifier.weight(1f)) {
                Text("Limpiar caché")
            }
            OutlinedButton(onClick = onClearHistory, modifier = Modifier.weight(1f)) {
                Text("Borrar historial", color = NexcallSoftRed)
            }
        }
    }
}

@Composable
private fun SettingsNavRow(title: String, subtitle: String, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun UserProfileScreen(
    prefs: NexcallPreferences,
    ownReports: List<PhoneReportEntity>,
    isBackendConfigured: Boolean,
    onBack: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegisterMode by remember { mutableStateOf(false) }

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
            Text("Perfil de usuario", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }

        if (!isBackendConfigured) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = "Modo local activo: esta compilación no tiene configuradas credenciales de Supabase. Todas las funciones locales funcionan sin cuenta.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        if (prefs.session.isSignedIn) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, NexcallEmerald.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(prefs.session.displayName ?: "Usuario NEXCALL", style = MaterialTheme.typography.titleLarge)
                    Text(prefs.session.email.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Reputación de contribuyente: ${prefs.session.trustScore}/100", style = MaterialTheme.typography.labelMedium, color = NexcallEmerald)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onSignOut, modifier = Modifier.weight(1f)) {
                            Text("Cerrar sesión")
                        }
                        TextButton(onClick = onDeleteAccount, modifier = Modifier.weight(1f)) {
                            Text("Eliminar cuenta", color = NexcallSoftRed)
                        }
                    }
                }
            }
        } else {
            SectionHeader(
                title = if (isRegisterMode) "Crear cuenta opcional" else "Iniciar sesión opcional",
                subtitle = "No necesitas cuenta para funciones locales. Úsala solo para sincronizar reportes comunitarios."
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Correo electrónico") },
                singleLine = true
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Contraseña (mínimo 8 caracteres)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )
            Button(
                onClick = {
                    if (isRegisterMode) onSignUp(email, password) else onSignIn(email, password)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = email.isNotBlank() && password.length >= 6 && isBackendConfigured,
                colors = ButtonDefaults.buttonColors(containerColor = NexcallEmerald, contentColor = Color(0xFF052E20))
            ) {
                Text(if (isRegisterMode) "Registrarse" else "Entrar", fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = { isRegisterMode = !isRegisterMode }) {
                Text(if (isRegisterMode) "Ya tengo cuenta, iniciar sesión" else "Crear una cuenta nueva")
            }
        }

        SectionHeader(title = "Mis contribuciones (${ownReports.size})")
        if (ownReports.isEmpty()) {
            Text(
                text = "Aún no has enviado reportes desde este dispositivo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            ownReports.forEach { report ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${report.normalizedNumber} · ${report.category}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Estado: ${report.status} · Sincronización: ${report.syncStatus} · ${formatTimestamp(report.createdAt)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacyScreen(
    onBack: () -> Unit,
    onRequestDataDeletion: () -> Unit
) {
    InfoScaffoldScreen(
        title = "Privacidad y datos",
        onBack = onBack
    ) {
        Text(
            text = "Compromiso de privacidad NEXCALL (Ley 1581 de 2012 - Colombia)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "NEXCALL aplica principios de minimización de datos, finalidad explícita y control del titular. Esta aplicación no se presenta como jurídicamente certificada, pero implementa medidas técnicas alineadas con la protección de datos personales:",
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "• No subimos ni sincronizamos tu agenda de contactos con servidores externos.\n" +
                "• No accedemos al registro histórico completo de llamadas del teléfono.\n" +
                "• No grabamos audio ni interceptamos llamadas.\n" +
                "• Puedes operar completamente en modo local sin crear una cuenta.\n" +
                "• Los comentarios comunitarios son moderados para evitar publicación de datos personales (cédulas, direcciones, correos).\n" +
                "• Puedes ejercer tus derechos de rectificación, actualización, disputa de clasificación y supresión de datos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(
            onClick = onRequestDataDeletion,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Solicitar eliminación de cuenta y limpiar datos locales", color = NexcallSoftRed)
        }
    }
}

@Composable
fun HelpScreen(onBack: () -> Unit) {
    InfoScaffoldScreen(title = "Ayuda", onBack = onBack) {
        Text("¿Cómo activar la protección en Android?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            text = "1. En la pantalla de Inicio, toca 'Activar identificación de llamadas'.\n" +
                "2. Android abrirá el selector oficial de aplicación de identificación de llamadas y spam.\n" +
                "3. Selecciona NEXCALL y confirma.\n" +
                "4. Opcionalmente, concede permiso de notificaciones para recibir alertas discretas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text("Limitaciones reales de Android", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            text = "• Android 10+ permite identificar, silenciar o rechazar llamadas entrantes mediante CallScreeningService, pero el sistema no permite que una app de terceros modifique la pantalla nativa del marcador sin reemplazar la app de teléfono.\n" +
                "• Algunos fabricantes aplican ahorro agresivo de batería; excluye NEXCALL de la optimización de batería si notas demoras en alertas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    InfoScaffoldScreen(title = "Acerca de NEXCALL", onBack = onBack) {
        Text("NEXCALL v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            text = "Identificador inteligente de llamadas, protección contra spam telefónico, buscador inverso y directorio comunitario diseñado para Colombia y Latinoamérica.",
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "Paquete: ${BuildConfig.APPLICATION_ID}\n" +
                "Compatibilidad mínima: Android 10 (API 29)\n" +
                "Arquitectura: Kotlin · Jetpack Compose · Material 3 · Room · DataStore · WorkManager · CallScreeningService · Supabase",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InfoScaffoldScreen(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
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
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
        content()
    }
}
