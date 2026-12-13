package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeMode(val prefValue: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromPref(value: String?): AppThemeMode {
            return entries.firstOrNull { it.prefValue == value } ?: SYSTEM
        }
    }
}

val LocalAppDarkTheme = staticCompositionLocalOf { true }
val LocalScaffoldContentPadding = compositionLocalOf { PaddingValues(0.dp) }
val LocalAppHapticEnabled = compositionLocalOf { true }

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF3F5F4),
    onPrimary = Color(0xFF15181A),
    primaryContainer = Color(0xFF25322C),
    onPrimaryContainer = Color(0xFFC8D7CE),
    secondary = Color(0xFF25322C),
    onSecondary = Color(0xFFC8D7CE),
    secondaryContainer = Color(0xFF1B2228),
    onSecondaryContainer = Color(0xFFC2CBC5),
    tertiary = Color(0xFF10B981),
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color(0xFFA7F3D0),
    error = Color(0xFFEF4444),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = Color(0xFF0D1114),
    onBackground = Color(0xFFF5F7F6),
    surface = Color(0xFF151B20),
    onSurface = Color(0xFFF5F7F6),
    surfaceVariant = Color(0xFF1B2228),
    onSurfaceVariant = Color(0xFFC2CBC5),
    outline = Color(0xFF263038),
    outlineVariant = Color(0xFF263038)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1E1F21),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3EAE5),
    onPrimaryContainer = Color(0xFF3A463F),
    secondary = Color(0xFF3A463F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3EAE5),
    onSecondaryContainer = Color(0xFF181A1C),
    tertiary = Color(0xFF10B981),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF3F5F4),
    onBackground = Color(0xFF181A1C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF181A1C),
    surfaceVariant = Color(0xFFF6F8F7),
    onSurfaceVariant = Color(0xFF555E59),
    outline = Color(0xFFE4EAE6),
    outlineVariant = Color(0xFFEDF1EE)
)

@Composable
fun StrikePulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    liquidGlassConfig: LiquidGlassConfig = LiquidGlassConfig(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(
        LocalAppDarkTheme provides darkTheme,
        LocalLiquidGlassConfig provides liquidGlassConfig
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
