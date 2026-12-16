package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ==========================================
// Obsidian Luxe - Signature Dark Palette (Unified with Home)
// ==========================================
val CosmicDarkBg = Color(0xFF080B0E)
val CosmicDarkSurface = Color(0xFF0F151B)
val CosmicDarkSurfaceElevated = Color(0xFF172029)
val CosmicDarkSheet = Color(0xFF0E141A)
val GlassDarkPanel = Color(0xFF10171E)
val GlassDarkBorder = Color(0xFF1E2832)
val GlassDarkHighlight = Color(0x1EFFFFFF)

// ==========================================
// Obsidian Luxe - Mineral Alabaster Light Palette
// ==========================================
val DayGlassBg = Color(0xFFF5F7F8)
val DayGlassSurface = Color(0xFFFFFFFF)
val DayGlassSurfaceElevated = Color(0xFFF1F5F9)
val DayGlassSheet = Color(0xFFFFFFFF)
val DayGlassPanel = Color(0xFFFFFFFF)
val DayGlassPanelSubtle = Color(0xFFE6F4F1)
val DayGlassBorder = Color(0xFFE2E8F0)
val DayGlassHighlight = Color(0xE6FFFFFF)

// Editorial Typography Inks
val DayTextPrimary = Color(0xFF0F172A)
val DayTextSecondary = Color(0xFF475569)
val DayTextTertiary = Color(0xFF64748B)
val DayTextHandwritten = Color(0xFF0D9488)

// Unified Platinum-Teal, Jade & Champagne Gold Accents
val DayCyan = Color(0xFF0D9488)               // Refined architectural teal
val DayCyanGlow = Color(0xFF14B8A6)
val DayCyanContainer = Color(0xFFE6F4F1)

val DayOrange = Color(0xFFC68B2C)             // Burnished champagne gold highlight
val DayOrangeGlow = Color(0xFFE8B86B)
val DayOrangeContainer = Color(0x20C68B2C)

val DayPurple = Color(0xFF475569)             // Refined editorial graphite slate
val DayPurpleGlow = Color(0xFF64748B)
val DayPurpleContainer = Color(0x1A475569)

val DayEmerald = Color(0xFF0E9B75)            // Verified silk emerald seal
val DayEmeraldGlow = Color(0xFF14B88A)
val DayEmeraldContainer = Color(0x1F0E9B75)

val DayRose = Color(0xFFDC2626)               // Editorial crimson for delete/alert
val DayRoseContainer = Color(0x1ADC2626)

// Navigation Bar Tokens (Harmonized with Obsidian Luxe Dock)
val DarkNavBg = Color(0xEE11181F)
val DarkNavBorder = Color(0xFF1E2832)
val LightNavBg = Color(0xFAFFFFFF)
val LightNavBorder = Color(0xFFE2E8F0)

// ==========================================
// Unified Home Obsidian Accents (Dark Mode & Telemetry)
// ==========================================
val NeonCyan = Color(0xFF2DD4BF)              // Signature Home platinum-teal
val NeonViolet = Color(0xFF94A3B8)            // Cool architectural silver-slate
val NeonEmerald = Color(0xFF14B88A)           // Signature jade seal
val NeonAmber = Color(0xFFE8B86B)             // Burnished champagne gold
val NeonRose = Color(0xFFF05252)              // Clean crimson alert
val NeonSky = Color(0xFF22D3EE)               // Crisp cyan telemetry
val NeonIndigo = Color(0xFF64748B)            // Studio steel slate

// ==========================================
// Obsidian Studio Surface & Border Brushes
// ==========================================
val CosmicGlowBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF14B88A), Color(0xFF2DD4BF))
)

val StrikeFireBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF141B22), Color(0xFF0D1217))
)

val BoostEmeraldBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF14B88A), Color(0xFF0D9488))
)

val GlassBorderBrushDark = Brush.linearGradient(
    colors = listOf(
        Color(0xFF263340),
        Color(0xFF1E2832),
        Color(0xFF172029)
    )
)

val GlassBorderBrushLight = Brush.linearGradient(
    colors = listOf(
        Color(0xFFE2E8F0),
        Color(0xFFCBD5E1),
        Color(0xFFE2E8F0)
    )
)

val GlassCardSurfaceLight = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFFFFFFF),
        Color(0xFFFAFBFC)
    )
)

val SpecularHighlightBrush = Brush.horizontalGradient(
    colors = listOf(
        Color(0x00FFFFFF),
        Color(0x44FFFFFF),
        Color(0x00FFFFFF)
    )
)
