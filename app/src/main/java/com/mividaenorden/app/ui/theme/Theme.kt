package com.mividaenorden.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class AppPalette(
    val bg: Color = Color(0xFF0B0A0F),
    val dot: Color = Color(0xFF171522),
    val card: Color = Color(0xFF15141C),
    val cardElevated: Color = Color(0xFF1D1B27),
    val border: Color = Color(0xFF252332),
    val textPrimary: Color = Color(0xFFF5F4F8),
    val textSecondary: Color = Color(0xFF8C8A98),
    val accent: Color = Color(0xFF7C3AED),
    val accentBright: Color = Color(0xFF8B5CF6),
    val accentSoft: Color = Color(0xFF24193E),
    val accentBorder: Color = Color(0xFF4C2889),
    val green: Color = Color(0xFF22C55E),
    val amber: Color = Color(0xFFF59E0B),
    val blue: Color = Color(0xFF3B82F6)
)

fun paletteForAccent(key: String): AppPalette {
    return when (key) {
        "crimson_black" -> AppPalette(
            bg = Color(0xFF050507),
            dot = Color(0xFF1A0D12),
            card = Color(0xFF110F14),
            cardElevated = Color(0xFF1A151C),
            border = Color(0xFF2D1921),
            textPrimary = Color(0xFFFAF7F8),
            textSecondary = Color(0xFFA09197),
            accent = Color(0xFFEF233C),
            accentBright = Color(0xFFFF3D54),
            accentSoft = Color(0xFF2E0B14),
            accentBorder = Color(0xFF8C1427)
        )
        "blue" -> AppPalette(
            accent = Color(0xFF2563EB),
            accentBright = Color(0xFF3B82F6),
            accentSoft = Color(0xFF162442),
            accentBorder = Color(0xFF1D4ED8)
        )
        "emerald" -> AppPalette(
            accent = Color(0xFF10B981),
            accentBright = Color(0xFF34D399),
            accentSoft = Color(0xFF132D26),
            accentBorder = Color(0xFF059669)
        )
        "rose" -> AppPalette(
            accent = Color(0xFFE11D48),
            accentBright = Color(0xFFF43F5E),
            accentSoft = Color(0xFF361623),
            accentBorder = Color(0xFFBE123C)
        )
        "amber" -> AppPalette(
            accent = Color(0xFFD97706),
            accentBright = Color(0xFFF59E0B),
            accentSoft = Color(0xFF342412),
            accentBorder = Color(0xFFB45309)
        )
        else -> AppPalette() // Morado clásico
    }
}

val LocalAppPalette = staticCompositionLocalOf { AppPalette() }

@Composable
fun MiVidaEnOrdenTheme(
    accentColorKey: String = "purple",
    content: @Composable () -> Unit
) {
    val palette = paletteForAccent(accentColorKey)
    val colorScheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = Color.White,
        secondary = palette.accentBright,
        background = palette.bg,
        surface = palette.card,
        surfaceVariant = palette.cardElevated,
        onBackground = palette.textPrimary,
        onSurface = palette.textPrimary,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.border
    )

    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
