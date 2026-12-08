package com.uniattend.nfc.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NavyPrimary = Color(0xFF0F4C81)
val NavyDark = Color(0xFF0A3459)
val TealSecondary = Color(0xFF0D9488)
val SkyContainer = Color(0xFFE3F0FB)
val SuccessGreen = Color(0xFF1B8A5A)
val WarningAmber = Color(0xFFD97706)
val DangerRed = Color(0xFFDC2626)
val SurfaceBg = Color(0xFFF4F7FB)
val CardWhite = Color(0xFFFFFFFF)
val SlateBorder = Color(0xFFE2E8F0)
val TextMuted = Color(0xFF64748B)

private val UniLightColors = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = SkyContainer,
    onPrimaryContainer = NavyDark,
    secondary = TealSecondary,
    onSecondary = Color.White,
    background = SurfaceBg,
    onBackground = Color(0xFF0F172A),
    surface = CardWhite,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEAF0F7),
    onSurfaceVariant = Color(0xFF334155),
    error = DangerRed,
    outline = SlateBorder
)

@Composable
fun UniAttendTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UniLightColors,
        content = content
    )
}
