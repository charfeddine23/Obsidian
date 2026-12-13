package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ==========================================
// Editorial Studio - Obsidian Dark Palette
// ==========================================
val CosmicDarkBg = Color(0xFF0D1114)
val CosmicDarkSurface = Color(0xFF151B20)
val CosmicDarkSurfaceElevated = Color(0xFF1B2228)
val CosmicDarkSheet = Color(0xFF151B20)
val GlassDarkPanel = Color(0xFF151B20)
val GlassDarkBorder = Color(0xFF263038)
val GlassDarkHighlight = Color(0x14FFFFFF)

// ==========================================
// Editorial Studio - Ivory & Sage Light Palette
// ==========================================
val DayGlassBg = Color(0xFFF3F5F4)
val DayGlassSurface = Color(0xFFFFFFFF)
val DayGlassSurfaceElevated = Color(0xFFF6F8F7)
val DayGlassSheet = Color(0xFFFFFFFF)
val DayGlassPanel = Color(0xFFFFFFFF)
val DayGlassPanelSubtle = Color(0xFFE3EAE5)
val DayGlassBorder = Color(0xFFE4EAE6)
val DayGlassHighlight = Color(0xCCFFFFFF)

// Editorial Studio Typography Inks
val DayTextPrimary = Color(0xFF181A1C)
val DayTextSecondary = Color(0xFF555E59)
val DayTextTertiary = Color(0xFF7D8680)
val DayTextHandwritten = Color(0xFF3A463F)

// Editorial & Semantic Accents (readable in daylight & dark studio)
val DayCyan = Color(0xFF3A463F)               // Studio deep sage-slate primary accent
val DayCyanGlow = Color(0xFF4F5E55)
val DayCyanContainer = Color(0xFFE3EAE5)

val DayOrange = Color(0xFFD97706)             // Warm editorial amber highlight
val DayOrangeGlow = Color(0xFFF59E0B)
val DayOrangeContainer = Color(0x20D97706)

val DayPurple = Color(0xFF52525B)             // Refined editorial graphite-plum
val DayPurpleGlow = Color(0xFF71717A)
val DayPurpleContainer = Color(0x1A52525B)

val DayEmerald = Color(0xFF059669)            // Verified emerald seal
val DayEmeraldGlow = Color(0xFF10B981)
val DayEmeraldContainer = Color(0x1F10B981)

val DayRose = Color(0xFFDC2626)               // Editorial crimson for delete/alert
val DayRoseContainer = Color(0x1ADC2626)

// Navigation Bar Tokens (Harmonized with Studio Ivory / Obsidian + Sage Dock)
val DarkNavBg = Color(0xEE151B20)
val DarkNavBorder = Color(0xFF263038)
val LightNavBg = Color(0xF5FFFFFF)
val LightNavBorder = Color(0xFFE4EAE6)

// ==========================================
// Restrained Studio Accents (Dark Mode & Charts)
// ==========================================
val NeonCyan = Color(0xFFC8D7CE)              // Soft sage-mint highlight on dark studio cards
val NeonViolet = Color(0xFF94A3B8)            // Cool muted pewter slate
val NeonEmerald = Color(0xFF10B981)           // Signature emerald seal
val NeonAmber = Color(0xFFF59E0B)             // Warm amber alert
val NeonRose = Color(0xFFEF4444)              // Clean crimson alert
val NeonSky = Color(0xFFA3B8AD)               // Sage-mist silver
val NeonIndigo = Color(0xFF64748B)            // Studio steel

// ==========================================
// Editorial Studio Surface & Border Brushes
// ==========================================
val CosmicGlowBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF3A463F), Color(0xFF10B981))
)

val StrikeFireBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF1E1F21), Color(0xFF3A463F))
)

val BoostEmeraldBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF10B981), Color(0xFF3A463F))
)

val GlassBorderBrushDark = Brush.linearGradient(
    colors = listOf(
        Color(0xFF263038),
        Color(0xFF2F3C35),
        Color(0xFF263038)
    )
)

val GlassBorderBrushLight = Brush.linearGradient(
    colors = listOf(
        Color(0xFFE4EAE6),
        Color(0xFFD5DFD9),
        Color(0xFFE4EAE6)
    )
)

val GlassCardSurfaceLight = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFFFFFFF),
        Color(0xFFFFFFFF)
    )
)

val SpecularHighlightBrush = Brush.horizontalGradient(
    colors = listOf(
        Color(0x00FFFFFF),
        Color(0x55FFFFFF),
        Color(0x00FFFFFF)
    )
)
