package com.bytuna.sifrekasam.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object KasaColors {
    val ObsidianBg = Color(0xFF0B0F17)
    val ObsidianSurface = Color(0xFF131A26)
    val ObsidianElevated = Color(0xFF1C2536)
    val GoldPrimary = Color(0xFFE5B84B)
    val GoldSoft = Color(0xFF332914)
    val EmeraldOk = Color(0xFF22C55E)
    val CrimsonAlert = Color(0xFFEF4444)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextMuted = Color(0xFF94A3B8)
    val BorderSubtle = Color(0xFF263248)

    val LightBg = Color(0xFFF6F5F0)
    val LightSurface = Color(0xFFFFFFFF)
    val LightElevated = Color(0xFFEDEAE0)
    val LightGold = Color(0xFF9A6F0B)
    val LightText = Color(0xFF0F172A)
    val LightMuted = Color(0xFF64748B)
}

private val DarkColors = darkColorScheme(
    primary = KasaColors.GoldPrimary,
    onPrimary = Color(0xFF1A1300),
    primaryContainer = KasaColors.GoldSoft,
    onPrimaryContainer = KasaColors.GoldPrimary,
    background = KasaColors.ObsidianBg,
    onBackground = KasaColors.TextPrimary,
    surface = KasaColors.ObsidianSurface,
    onSurface = KasaColors.TextPrimary,
    surfaceVariant = KasaColors.ObsidianElevated,
    onSurfaceVariant = KasaColors.TextMuted,
    outline = KasaColors.BorderSubtle,
    error = KasaColors.CrimsonAlert
)

private val LightColors = lightColorScheme(
    primary = KasaColors.LightGold,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF7EACC),
    onPrimaryContainer = Color(0xFF3D2A00),
    background = KasaColors.LightBg,
    onBackground = KasaColors.LightText,
    surface = KasaColors.LightSurface,
    onSurface = KasaColors.LightText,
    surfaceVariant = KasaColors.LightElevated,
    onSurfaceVariant = KasaColors.LightMuted,
    outline = Color(0xFFD6D1C4),
    error = KasaColors.CrimsonAlert
)

@Composable
fun SifreKasamTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
