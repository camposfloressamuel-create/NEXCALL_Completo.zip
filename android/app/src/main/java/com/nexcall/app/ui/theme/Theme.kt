package com.nexcall.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Paleta NEXCALL: Grafito oscuro, superficies gris carbón, esmeralda de confianza, rojo suave y ámbar
val NexcallGraphite = Color(0xFF0D1117)
val NexcallSurface = Color(0xFF161B22)
val NexcallSurfaceVariant = Color(0xFF21262D)
val NexcallBorder = Color(0xFF30363D)
val NexcallEmerald = Color(0xFF10B981)
val NexcallEmeraldDark = Color(0xFF059669)
val NexcallSoftRed = Color(0xFFEF4444)
val NexcallAmber = Color(0xFFF59E0B)
val NexcallTextPrimary = Color(0xFFF0F6FC)
val NexcallTextSecondary = Color(0xFF8B949E)

val NexcallLightBg = Color(0xFFF6F8FA)
val NexcallLightSurface = Color(0xFFFFFFFF)
val NexcallLightSurfaceVariant = Color(0xFFEAECEF)
val NexcallLightTextPrimary = Color(0xFF1F2328)
val NexcallLightTextSecondary = Color(0xFF57606A)

private val DarkColors = darkColorScheme(
    primary = NexcallEmerald,
    onPrimary = Color(0xFF052E20),
    primaryContainer = Color(0xFF0B3B2B),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF082F49),
    background = NexcallGraphite,
    onBackground = NexcallTextPrimary,
    surface = NexcallSurface,
    onSurface = NexcallTextPrimary,
    surfaceVariant = NexcallSurfaceVariant,
    onSurfaceVariant = NexcallTextSecondary,
    outline = NexcallBorder,
    error = NexcallSoftRed,
    onError = Color.White,
    errorContainer = Color(0xFF451215),
    onErrorContainer = Color(0xFFFECACA)
)

private val LightColors = lightColorScheme(
    primary = NexcallEmeraldDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    background = NexcallLightBg,
    onBackground = NexcallLightTextPrimary,
    surface = NexcallLightSurface,
    onSurface = NexcallLightTextPrimary,
    surfaceVariant = NexcallLightSurfaceVariant,
    onSurfaceVariant = NexcallLightTextSecondary,
    outline = Color(0xFFD0D7DE),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val NexcallTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun NexcallTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = NexcallTypography,
        content = content
    )
}
