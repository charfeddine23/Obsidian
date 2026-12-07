package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf

object LiquidGlassConfigDefaults {
    const val CORNER_RADIUS_DP = 20f
    const val BLUR_INTENSITY_DP = 16f
    const val REFRACTION = 0.42f
    const val SPECULAR_RIM = 0.58f
    const val TINT_SCRIM = 0.22f
    const val ACCENT_GLOW = 0.45f

    // 4 real-time optical refraction controls (AGSL uniforms)
    const val EDGE_FALLOFF = 0.28f      // uEdgeFalloff: 10%..60% (0.10..0.60)
    const val LENS_ZOOM = 1.04f         // uLensZoom: 0.90x..1.15x
    const val REFRACTION_CURVE = 2.2f   // uRefractionCurve: 1.0..4.0
    const val DISPERSION = 0.08f        // uDispersion: 0%..30% (0.00..0.30)

    val CORNER_RADIUS_RANGE = 8f..40f
    val BLUR_INTENSITY_RANGE = 0f..32f
    val REFRACTION_RANGE = 0f..1f
    val SPECULAR_RIM_RANGE = 0f..1f
    val TINT_SCRIM_RANGE = 0.04f..0.65f
    val ACCENT_GLOW_RANGE = 0f..1f
    val EDGE_FALLOFF_RANGE = 0.10f..0.60f
    val LENS_ZOOM_RANGE = 0.90f..1.15f
    val REFRACTION_CURVE_RANGE = 1.0f..4.0f
    val DISPERSION_RANGE = 0f..0.30f
}

@Immutable
data class LiquidGlassConfig(
    val customGlassEnabled: Boolean = false,
    val cornerRadiusDp: Float = LiquidGlassConfigDefaults.CORNER_RADIUS_DP,
    val blurIntensityDp: Float = LiquidGlassConfigDefaults.BLUR_INTENSITY_DP,
    val refraction: Float = LiquidGlassConfigDefaults.REFRACTION,
    val specularRim: Float = LiquidGlassConfigDefaults.SPECULAR_RIM,
    val tintScrim: Float = LiquidGlassConfigDefaults.TINT_SCRIM,
    val accentGlow: Float = LiquidGlassConfigDefaults.ACCENT_GLOW,
    val edgeFalloff: Float = LiquidGlassConfigDefaults.EDGE_FALLOFF,
    val lensZoom: Float = LiquidGlassConfigDefaults.LENS_ZOOM,
    val refractionCurve: Float = LiquidGlassConfigDefaults.REFRACTION_CURVE,
    val dispersion: Float = LiquidGlassConfigDefaults.DISPERSION
) {
    fun clamped(): LiquidGlassConfig = copy(
        cornerRadiusDp = cornerRadiusDp.coerceIn(
            LiquidGlassConfigDefaults.CORNER_RADIUS_RANGE.start,
            LiquidGlassConfigDefaults.CORNER_RADIUS_RANGE.endInclusive
        ),
        blurIntensityDp = blurIntensityDp.coerceIn(
            LiquidGlassConfigDefaults.BLUR_INTENSITY_RANGE.start,
            LiquidGlassConfigDefaults.BLUR_INTENSITY_RANGE.endInclusive
        ),
        refraction = refraction.coerceIn(
            LiquidGlassConfigDefaults.REFRACTION_RANGE.start,
            LiquidGlassConfigDefaults.REFRACTION_RANGE.endInclusive
        ),
        specularRim = specularRim.coerceIn(
            LiquidGlassConfigDefaults.SPECULAR_RIM_RANGE.start,
            LiquidGlassConfigDefaults.SPECULAR_RIM_RANGE.endInclusive
        ),
        tintScrim = tintScrim.coerceIn(
            LiquidGlassConfigDefaults.TINT_SCRIM_RANGE.start,
            LiquidGlassConfigDefaults.TINT_SCRIM_RANGE.endInclusive
        ),
        accentGlow = accentGlow.coerceIn(
            LiquidGlassConfigDefaults.ACCENT_GLOW_RANGE.start,
            LiquidGlassConfigDefaults.ACCENT_GLOW_RANGE.endInclusive
        ),
        edgeFalloff = edgeFalloff.coerceIn(
            LiquidGlassConfigDefaults.EDGE_FALLOFF_RANGE.start,
            LiquidGlassConfigDefaults.EDGE_FALLOFF_RANGE.endInclusive
        ),
        lensZoom = lensZoom.coerceIn(
            LiquidGlassConfigDefaults.LENS_ZOOM_RANGE.start,
            LiquidGlassConfigDefaults.LENS_ZOOM_RANGE.endInclusive
        ),
        refractionCurve = refractionCurve.coerceIn(
            LiquidGlassConfigDefaults.REFRACTION_CURVE_RANGE.start,
            LiquidGlassConfigDefaults.REFRACTION_CURVE_RANGE.endInclusive
        ),
        dispersion = dispersion.coerceIn(
            LiquidGlassConfigDefaults.DISPERSION_RANGE.start,
            LiquidGlassConfigDefaults.DISPERSION_RANGE.endInclusive
        )
    )

    fun resetOpticsDefaults(): LiquidGlassConfig = LiquidGlassConfig(
        customGlassEnabled = customGlassEnabled
    )
}

val LocalLiquidGlassConfig = compositionLocalOf { LiquidGlassConfig() }
