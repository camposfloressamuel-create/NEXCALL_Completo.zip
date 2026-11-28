package com.nexcall.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexcall.app.ui.theme.NexcallEmerald
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onboardingCompleted: Boolean,
    onNavigateToOnboarding: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    LaunchedEffect(onboardingCompleted) {
        delay(700)
        if (onboardingCompleted) onNavigateToHome() else onNavigateToOnboarding()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(NexcallEmerald.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = "NEXCALL",
                    tint = NexcallEmerald,
                    modifier = Modifier.size(42.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "NEXCALL",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Identificador inteligente y protección contra spam",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private data class OnboardingStep(
    val icon: ImageVector,
    val title: String,
    val body: String,
    val bullets: List<String>
)

@Composable
fun OnboardingScreen(
    isCallScreeningRoleHeld: Boolean,
    onRequestCallScreeningRole: () -> Unit,
    onFinish: () -> Unit
) {
    val steps = remember {
        listOf(
            OnboardingStep(
                icon = Icons.Rounded.VerifiedUser,
                title = "Bienvenido a NEXCALL",
                body = "Identifica llamadas desconocidas, evita estafas telefónicas y consulta reportes comunitarios en Colombia y Latinoamérica.",
                bullets = listOf(
                    "Identificación oficial en tiempo real mediante Android CallScreeningService.",
                    "Motor de riesgo de 0 a 100 basado en evidencia comunitaria verificable.",
                    "Funciona incluso sin internet gracias a su caché y listas locales."
                )
            ),
            OnboardingStep(
                icon = Icons.Rounded.Lock,
                title = "Tu privacidad primero",
                body = "NEXCALL está diseñado bajo principios de minimización de datos y la Ley 1581 de 2012 de Colombia.",
                bullets = listOf(
                    "NO subimos tu agenda de contactos a servidores externos.",
                    "NO grabamos ni interceptamos el audio de tus llamadas.",
                    "No necesitas crear cuenta para usar las funciones locales."
                )
            ),
            OnboardingStep(
                icon = Icons.Rounded.PhoneInTalk,
                title = "Activa la identificación oficial",
                body = "Para evaluar llamadas entrantes, Android te pedirá seleccionar NEXCALL como aplicación de identificación y filtrado de llamadas.",
                bullets = listOf(
                    "Solo solicitamos los permisos cuando realmente los necesitas.",
                    "Puedes elegir entre 4 niveles de protección (Informativo a Personalizado).",
                    "Nunca bloquearemos una llamada solo por falta de conexión."
                )
            ),
            OnboardingStep(
                icon = Icons.Rounded.Search,
                title = "Buscador inverso y comunidad",
                body = "Busca cualquier número nacional (+57) o internacional, consulta el directorio empresarial y aporta reportes responsables.",
                bullets = listOf(
                    "Un solo reporte nunca acusa automáticamente a un número como fraude.",
                    "Comentarios moderados contra insultos, amenazas y datos personales.",
                    "Listo para empezar a proteger tu línea."
                )
            )
        )
    }

    var currentStep by remember { mutableIntStateOf(0) }
    val step = steps[currentStep]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Paso ${currentStep + 1} de ${steps.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onFinish) {
                    Text("Omitir")
                }
            }

            Spacer(Modifier.height(28.dp))

            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(NexcallEmerald.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(step.icon, contentDescription = null, tint = NexcallEmerald, modifier = Modifier.size(30.dp))
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = step.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = step.body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(20.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    step.bullets.forEach { bullet ->
                        Text(
                            text = "• $bullet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (currentStep == 2) {
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onRequestCallScreeningRole,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isCallScreeningRoleHeld
                ) {
                    Text(
                        if (isCallScreeningRoleHeld) {
                            "Servicio de identificación ya activado"
                        } else {
                            "Activar rol de identificación ahora"
                        }
                    )
                }
            }
        }

        Column(modifier = Modifier.padding(top = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentStep > 0) {
                    OutlinedButton(
                        onClick = { currentStep-- },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Anterior")
                    }
                }
                Button(
                    onClick = {
                        if (currentStep < steps.lastIndex) {
                            currentStep++
                        } else {
                            onFinish()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NexcallEmerald,
                        contentColor = Color(0xFF052E20)
                    )
                ) {
                    Text(
                        text = if (currentStep < steps.lastIndex) "Continuar" else "Comenzar",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
