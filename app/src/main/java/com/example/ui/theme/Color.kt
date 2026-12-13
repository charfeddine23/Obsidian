package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ==========================================
// Atelier Luxe - Velvet Obsidian Dark Palette
// ==========================================
val CosmicDarkBg = Color(0xFF0A0D10)
val CosmicDarkSurface = Color(0xFF13181D)
val CosmicDarkSurfaceElevated = Color(0xFF192027)
val CosmicDarkSheet = Color(0xFF13181D)
val GlassDarkPanel = Color(0xFF13181D)
val GlassDarkBorder = Color(0xFF242D35)
val GlassDarkHighlight = Color(0x1CFFFFFF)

// ==========================================
// Atelier Luxe - Silk Alabaster & Sage Light Palette
// ==========================================
val DayGlassBg = Color(0xFFF6F5F1)
val DayGlassSurface = Color(0xFFFFFFFF)
val DayGlassSurfaceElevated = Color(0xFFF8F7F3)
val DayGlassSheet = Color(0xFFFFFFFF)
val DayGlassPanel = Color(0xFFFFFFFF)
val DayGlassPanelSubtle = Color(0xFFE4ECE7)
val DayGlassBorder = Color(0xFFE5E3DB)
val DayGlassHighlight = Color(0xE6FFFFFF)

// Atelier Luxe Typography Inks
val DayTextPrimary = Color(0xFF161819)
val DayTextSecondary = Color(0xFF535C56)
val DayTextTertiary = Color(0xFF7D857F)
val DayTextHandwritten = Color(0xFF314038)

// Editorial & Semantic Accents (readable in daylight & dark studio)
val DayCyan = Color(0xFF314038)               // Studio deep sage-slate primary accent
val DayCyanGlow = Color(0xFF475A50)
val DayCyanContainer = Color(0xFFE4ECE7)

val DayOrange = Color(0xFFC68B2C)             // Burnished champagne gold highlight
val DayOrangeGlow = Color(0xFFE8B86B)
val DayOrangeContainer = Color(0x20C68B2C)

val DayPurple = Color(0xFF4B4958)             // Refined editorial graphite-plum
val DayPurpleGlow = Color(0xFF6B687C)
val DayPurpleContainer = Color(0x1A4B4958)

val DayEmerald = Color(0xFF0E9B75)            // Verified silk emerald seal
val DayEmeraldGlow = Color(0xFF14B88A)
val DayEmeraldContainer = Color(0x1F0E9B75)

val DayRose = Color(0xFFD63B3B)               // Editorial crimson for delete/alert
val DayRoseContainer = Color(0x1AD63B3B)

// Navigation Bar Tokens (Harmonized with Silk Alabaster / Velvet Obsidian + Sage Dock)
val DarkNavBg = Color(0xF213181D)
val DarkNavBorder = Color(0xFF242D35)
val LightNavBg = Color(0xF8FFFFFF)
val LightNavBorder = Color(0xFFE5E3DB)

// ==========================================
// Restrained Luxe Accents (Dark Mode & Charts)
// ==========================================
val NeonCyan = Color(0xFFCEDCD4)              // Soft sage-mint highlight on dark studio cards
val NeonViolet = Color(0xFF94A3B8)            // Cool muted pewter slate
val NeonEmerald = Color(0xFF14B88A)           // Signature jade seal
val NeonAmber = Color(0xFFE8B86B)             // Burnished champagne gold
val NeonRose = Color(0xFFF05252)              // Clean crimson alert
val NeonSky = Color(0xFFA8BEB2)               // Sage-mist silver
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
