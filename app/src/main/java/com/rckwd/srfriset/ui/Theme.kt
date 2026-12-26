package com.rckwd.srfriset.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.rckwd.srfriset.data.ThemeMode

private val EmeraldPrimary = Color(0xFF10B981)
private val EmeraldDark = Color(0xFF059669)
private val SkySecondary = Color(0xFF38BDF8)

@Composable
fun RisetStudioTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colors = if (useDark) {
        darkColorScheme(
            primary = EmeraldPrimary,
            onPrimary = Color(0xFF052E1C),
            primaryContainer = Color(0xFF064E3B),
            onPrimaryContainer = Color(0xFFA7F3D0),
            secondary = SkySecondary,
            background = Color(0xFF0B1120),
            onBackground = Color(0xFFE2E8F0),
            surface = Color(0xFF131C31),
            onSurface = Color(0xFFE2E8F0),
            surfaceVariant = Color(0xFF1E293B),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF334155),
            error = Color(0xFFF87171)
        )
    } else {
        lightColorScheme(
            primary = EmeraldDark,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD1FAE5),
            onPrimaryContainer = Color(0xFF064E3B),
            secondary = Color(0xFF0284C7),
            background = Color(0xFFF1F5F9),
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE2E8F0),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1),
            error = Color(0xFFDC2626)
        )
    }

    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}
