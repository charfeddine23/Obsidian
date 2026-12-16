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
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF061315),
    primaryContainer = Color(0xFF132228),
    onPrimaryContainer = Color(0xFF5EEAD4),
    secondary = Color(0xFF14B88A),
    onSecondary = Color(0xFF041C16),
    secondaryContainer = Color(0xFF172029),
    onSecondaryContainer = Color(0xFF94A3B8),
    tertiary = Color(0xFFE8B86B),
    onTertiary = Color(0xFF1F1606),
    tertiaryContainer = Color(0xFF282012),
    onTertiaryContainer = Color(0xFFF6D9A2),
    error = Color(0xFFF05252),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = Color(0xFF080B0E),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0F151B),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF172029),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF1E2832),
    outlineVariant = Color(0xFF172029)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0F172A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6F4F1),
    onPrimaryContainer = Color(0xFF0D9488),
    secondary = Color(0xFF0D9488),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF1F5F9),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFF0E9B75),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF5F7F8),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFE2E8F0),
    outlineVariant = Color(0xFFEDF2F7)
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
