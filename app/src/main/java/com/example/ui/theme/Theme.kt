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
    primary = Color(0xFFF5F4EF),
    onPrimary = Color(0xFF141719),
    primaryContainer = Color(0xFF1E2B25),
    onPrimaryContainer = Color(0xFFCEDCD4),
    secondary = Color(0xFF1E2B25),
    onSecondary = Color(0xFFCEDCD4),
    secondaryContainer = Color(0xFF192027),
    onSecondaryContainer = Color(0xFFC2CBC5),
    tertiary = Color(0xFF14B88A),
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color(0xFFA7F3D0),
    error = Color(0xFFF05252),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = Color(0xFF0A0D10),
    onBackground = Color(0xFFF6F5F1),
    surface = Color(0xFF13181D),
    onSurface = Color(0xFFF6F5F1),
    surfaceVariant = Color(0xFF192027),
    onSurfaceVariant = Color(0xFFC2CBC5),
    outline = Color(0xFF242D35),
    outlineVariant = Color(0xFF212A32)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF161819),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4ECE7),
    onPrimaryContainer = Color(0xFF314038),
    secondary = Color(0xFF314038),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4ECE7),
    onSecondaryContainer = Color(0xFF161819),
    tertiary = Color(0xFF0E9B75),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    error = Color(0xFFD63B3B),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF6F5F1),
    onBackground = Color(0xFF161819),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF161819),
    surfaceVariant = Color(0xFFF8F7F3),
    onSurfaceVariant = Color(0xFF535C56),
    outline = Color(0xFFE5E3DB),
    outlineVariant = Color(0xFFECEAE3)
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
