package com.example.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.theme.LiquidGlassConfig

/**
 * AGSL RuntimeShader for live optical backdrop refraction (Android 13+ / API 33+).
 * Uniforms driven in real time by [LiquidGlassConfig]:
 * - uCornerRadii, uEdgeFalloff: per-corner rounded-rectangle SDF (supports CircleShape & asymmetric drawers)
 * - uRefraction, uRefractionCurve, uLensZoom: center lens magnification + radial/normal edge warp
 * - uDispersion: RGB channel separation along edge normal for realistic chromatic dispersion
 * - uTintScrim, uAccentGlow, uSpecularRim: translucent tinting, perimeter glow, specular rim
 */
const val LIQUID_GLASS_REFRACTION_AGSL = """
uniform shader uBackground;
uniform float2 uSize;
uniform float4 uCornerRadii;
uniform float uRefraction;
uniform float uSpecularRim;
uniform float uTintScrim;
uniform float uAccentGlow;
uniform float uEdgeFalloff;
uniform float uLensZoom;
uniform float uRefractionCurve;
uniform float uDispersion;
uniform float4 uTintColor;
uniform float4 uAccentColor;

float cornerRadiusForPoint(float2 p, float4 radii) {
    float rightSide = step(0.0, p.x);
    float bottomSide = step(0.0, p.y);
    float topR = mix(radii.x, radii.y, rightSide);
    float botR = mix(radii.w, radii.z, rightSide);
    return mix(topR, botR, bottomSide);
}

float sdRoundedBox4(float2 p, float2 halfExtents, float4 radii) {
    float cr = cornerRadiusForPoint(p, radii);
    float2 q = abs(p) - halfExtents + float2(cr);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - cr;
}

half4 main(float2 fragCoord) {
    float2 safeSize = max(uSize, float2(2.0));
    float2 center = safeSize * 0.5;
    float minDim = min(safeSize.x, safeSize.y);
    float maxR = max(minDim * 0.5 - 0.5, 0.0);
    float4 radii = clamp(uCornerRadii, float4(0.0), float4(maxR));
    float2 halfExtents = center - float2(0.5);
    float2 p = fragCoord - center;

    float sd = sdRoundedBox4(p, halfExtents, radii);
    float insideMask = 1.0 - smoothstep(-0.85, 0.85, sd);
    if (insideMask <= 0.001) {
        return half4(0.0);
    }

    // 1. Smooth per-corner SDF / edge proximity mask
    float falloffDist = max(minDim * 0.5 * clamp(uEdgeFalloff, 0.10, 0.60), 2.0);
    float inwardDist = max(-sd, 0.0);
    float edgeFactor = smoothstep(0.0, 1.0, clamp(1.0 - (inwardDist / falloffDist), 0.0, 1.0));

    // Smooth outward SDF normal
    float2 grad = float2(
        sdRoundedBox4(p + float2(1.0, 0.0), halfExtents, radii) - sdRoundedBox4(p - float2(1.0, 0.0), halfExtents, radii),
        sdRoundedBox4(p + float2(0.0, 1.0), halfExtents, radii) - sdRoundedBox4(p - float2(0.0, 1.0), halfExtents, radii)
    );
    float lenGrad = length(grad);
    float2 edgeNormal = (lenGrad > 0.0001) ? (grad / lenGrad) : float2(0.0, -1.0);
    float lenP = length(p);
    float2 radialDir = (lenP > 0.0001) ? (p / lenP) : float2(0.0, -1.0);
    float2 mixedDir = mix(edgeNormal, radialDir, 0.30);
    float lenMix = length(mixedDir);
    float2 warpDir = (lenMix > 0.0001) ? (mixedDir / lenMix) : edgeNormal;

    // 2. Exponential refraction curve & center lens magnification
    float curve = clamp(uRefractionCurve, 1.0, 4.0);
    float curvedEdge = (edgeFactor > 0.0001) ? pow(edgeFactor, curve) : 0.0;
    float zoom = clamp(uLensZoom, 0.90, 1.15);
    float2 zoomedCoord = center + p / zoom;
    float warpPx = clamp(uRefraction, 0.0, 1.0) * minDim * 0.22 * curvedEdge;
    float2 refractedCoord = zoomedCoord - warpDir * warpPx;

    // 3. Separate R, G, B sampling along edge normal for chromatic dispersion
    float dispPx = clamp(uDispersion, 0.0, 0.30) * minDim * 0.15 * (0.25 * edgeFactor + 0.75 * curvedEdge);
    float2 maxCoord = safeSize - float2(1.0);
    float2 coordR = clamp(refractedCoord + edgeNormal * dispPx, float2(0.0), maxCoord);
    float2 coordG = clamp(refractedCoord, float2(0.0), maxCoord);
    float2 coordB = clamp(refractedCoord - edgeNormal * dispPx, float2(0.0), maxCoord);

    half4 sampleR = uBackground.eval(coordR);
    half4 sampleG = uBackground.eval(coordG);
    half4 sampleB = uBackground.eval(coordB);
    half rCh = sampleR.r + half(uTintColor.r) * (half(1.0) - clamp(sampleR.a, half(0.0), half(1.0)));
    half gCh = sampleG.g + half(uTintColor.g) * (half(1.0) - clamp(sampleG.a, half(0.0), half(1.0)));
    half bCh = sampleB.b + half(uTintColor.b) * (half(1.0) - clamp(sampleB.a, half(0.0), half(1.0)));
    half3 refractedRgb = half3(rCh, gCh, bCh);

    // 4. Translucent glass tint scrim, perimeter accent glow & directional specular rim
    half3 tintedRgb = mix(refractedRgb, half3(uTintColor.rgb), half(clamp(uTintScrim, 0.0, 0.85)));

    float glowBand = 0.22 + 0.78 * edgeFactor;
    half3 glowRgb = half3(uAccentColor.rgb) * half(clamp(uAccentGlow, 0.0, 1.0) * 0.30 * glowBand);

    float rimMask = smoothstep(3.0, 0.0, abs(sd));
    float lightDir = clamp(dot(edgeNormal, normalize(float2(-0.55, -1.0))) * 0.5 + 0.5, 0.25, 1.0);
    float topArcBoost = smoothstep(0.65, 0.0, abs(sd - (-1.2))) * clamp((-edgeNormal.y) * 0.7 + 0.3, 0.0, 1.0);
    half3 specularRgb = half3(1.0) * half(clamp(uSpecularRim, 0.0, 1.0) * (rimMask * 0.44 * lightDir + topArcBoost * 0.28));

    half3 finalRgb = clamp(tintedRgb + glowRgb + specularRgb, half3(0.0), half3(1.0));
    return half4(finalRgb * half(insideMask), half(insideMask));
}
"""

/**
 * Standalone AGSL optical glass surface shader (ShaderBrush) used by buttons & containers
 * app-wide when Custom Liquid Glass Mode is active, keeping foreground text 100% crisp.
 */
const val LIQUID_GLASS_SURFACE_AGSL = """
uniform float2 uSize;
uniform float4 uCornerRadii;
uniform float uRefraction;
uniform float uSpecularRim;
uniform float uTintScrim;
uniform float uAccentGlow;
uniform float uEdgeFalloff;
uniform float uLensZoom;
uniform float uRefractionCurve;
uniform float uDispersion;
uniform float uBlurIntensity;
uniform float4 uTintColor;
uniform float4 uAccentColor;
uniform float4 uSecondaryColor;

float cornerRadiusForPoint(float2 p, float4 radii) {
    float rightSide = step(0.0, p.x);
    float bottomSide = step(0.0, p.y);
    float topR = mix(radii.x, radii.y, rightSide);
    float botR = mix(radii.w, radii.z, rightSide);
    return mix(topR, botR, bottomSide);
}

float sdRoundedBox4(float2 p, float2 halfExtents, float4 radii) {
    float cr = cornerRadiusForPoint(p, radii);
    float2 q = abs(p) - halfExtents + float2(cr);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - cr;
}

half4 main(float2 fragCoord) {
    float2 safeSize = max(uSize, float2(2.0));
    float2 center = safeSize * 0.5;
    float minDim = min(safeSize.x, safeSize.y);
    float maxR = max(minDim * 0.5 - 0.5, 0.0);
    float4 radii = clamp(uCornerRadii, float4(0.0), float4(maxR));
    float2 halfExtents = center - float2(0.5);
    float2 p = fragCoord - center;

    float sd = sdRoundedBox4(p, halfExtents, radii);
    float insideMask = 1.0 - smoothstep(-0.75, 0.75, sd);
    if (insideMask <= 0.001) {
        return half4(0.0);
    }

    float falloffDist = max(minDim * 0.5 * clamp(uEdgeFalloff, 0.10, 0.60), 2.0);
    float inwardDist = max(-sd, 0.0);
    float edgeFactor = smoothstep(0.0, 1.0, clamp(1.0 - (inwardDist / falloffDist), 0.0, 1.0));
    float curve = clamp(uRefractionCurve, 1.0, 4.0);
    float curvedEdge = (edgeFactor > 0.0001) ? pow(edgeFactor, curve) : 0.0;

    float2 grad = float2(
        sdRoundedBox4(p + float2(1.0, 0.0), halfExtents, radii) - sdRoundedBox4(p - float2(1.0, 0.0), halfExtents, radii),
        sdRoundedBox4(p + float2(0.0, 1.0), halfExtents, radii) - sdRoundedBox4(p - float2(0.0, 1.0), halfExtents, radii)
    );
    float lenGrad = length(grad);
    float2 edgeNormal = (lenGrad > 0.0001) ? (grad / lenGrad) : float2(0.0, -1.0);

    // Optical depth & lens dome shading driven by uLensZoom, uRefraction, and uBlurIntensity
    float blurNorm = clamp(uBlurIntensity, 0.0, 1.0);
    float radialNorm = clamp(length(p) / max(length(center), 1.0), 0.0, 1.0);
    float lensHighlight = clamp((uLensZoom - 0.90) * 1.4, 0.0, 0.45) * (1.0 - radialNorm * (0.75 - blurNorm * 0.25));
    float topSheen = clamp((-p.y / max(safeSize.y, 1.0)) + 0.5, 0.0, 1.0);

    half3 frostTint = mix(half3(uTintColor.rgb), half3(0.92, 0.96, 1.0), half(blurNorm * 0.14));
    half3 baseRgb = mix(frostTint, half3(uAccentColor.rgb), half(0.16 * topSheen + 0.20 * curvedEdge * uRefraction + blurNorm * 0.06));
    baseRgb = mix(baseRgb, half3(uSecondaryColor.rgb), half(0.18 * (1.0 - topSheen) * uAccentGlow));

    // Chromatic edge prism dispersion along perimeter
    float dispStrength = clamp(uDispersion, 0.0, 0.30) * 3.0 * curvedEdge;
    float prismPhase = dot(edgeNormal, float2(0.7, -0.7));
    half3 prismRgb = half3(
        max(0.0, prismPhase),
        0.35 * (1.0 - abs(prismPhase)),
        max(0.0, -prismPhase)
    ) * half(dispStrength * 0.52);

    // Soft anisotropic caustic glow inside the crisp Compose outline
    float rimWidth = 2.8 + blurNorm * 1.6;
    float rimMask = smoothstep(rimWidth, 0.0, abs(sd));
    float lightDot = clamp(dot(edgeNormal, normalize(float2(-0.55, -1.0))) * 0.5 + 0.5, 0.25, 1.0);
    half3 specRgb = half3(1.0) * half(clamp(uSpecularRim, 0.0, 1.0) * (rimMask * 0.34 * lightDot + lensHighlight * 0.22));

    float baseAlpha = clamp(uTintScrim * 0.85 + 0.12 + blurNorm * 0.10 + curvedEdge * uRefraction * 0.20 + rimMask * uSpecularRim * 0.20 + uAccentGlow * 0.10, 0.10, 0.86);
    half3 finalRgb = clamp(baseRgb + prismRgb + specRgb, half3(0.0), half3(1.0));
    return half4(finalRgb * half(baseAlpha * insideMask), half(baseAlpha * insideMask));
}
"""

internal fun isRobolectricTestRuntime(): Boolean {
    return Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
        Build.HARDWARE.contains("robolectric", ignoreCase = true)
}

internal fun isAgslDeviceSupported(): Boolean {
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !isRobolectricTestRuntime()
}

internal fun resolveCornerRadiiPx(
    shape: Shape,
    fallbackRadiusPx: Float,
    size: Size,
    layoutDirection: LayoutDirection,
    density: Density
): FloatArray {
    val maxR = (minOf(size.width, size.height) * 0.5f - 0.5f).coerceAtLeast(0f)
    if (shape === CircleShape) {
        return floatArrayOf(maxR, maxR, maxR, maxR)
    }
    if (shape is CornerBasedShape) {
        val tl = shape.topStart.toPx(size, density).coerceIn(0f, maxR)
        val tr = shape.topEnd.toPx(size, density).coerceIn(0f, maxR)
        val br = shape.bottomEnd.toPx(size, density).coerceIn(0f, maxR)
        val bl = shape.bottomStart.toPx(size, density).coerceIn(0f, maxR)
        return if (layoutDirection == LayoutDirection.Rtl) {
            floatArrayOf(tr, tl, bl, br)
        } else {
            floatArrayOf(tl, tr, br, bl)
        }
    }
    val safeFallback = fallbackRadiusPx.coerceIn(0f, maxR)
    return floatArrayOf(safeFallback, safeFallback, safeFallback, safeFallback)
}

/**
 * Holds a live captured backdrop [GraphicsLayer] and its root [LayoutCoordinates]
 * so floating chrome (TopBar, BottomBar, SettingsDrawer) can refract real scrolling content
 * using the AGSL [RuntimeShader] when Custom Liquid Glass Mode is active.
 */
data class AppBackdropCapture(
    val layer: GraphicsLayer,
    val getRootCoordinates: () -> LayoutCoordinates?,
    val isReady: () -> Boolean = { true }
)

val LocalAppBackdropCapture = compositionLocalOf<AppBackdropCapture?> { null }

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun configureLiquidGlassBackdropShader(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    config: LiquidGlassConfig,
    isDarkTheme: Boolean,
    accentColor: Color
) {
    val safe = cornerRadiusPx.coerceAtLeast(0f)
    configureLiquidGlassBackdropShader(
        shader = shader,
        widthPx = widthPx,
        heightPx = heightPx,
        cornerRadiiPx = floatArrayOf(safe, safe, safe, safe),
        config = config,
        isDarkTheme = isDarkTheme,
        accentColor = accentColor
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun configureLiquidGlassBackdropShader(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    cornerRadiiPx: FloatArray,
    config: LiquidGlassConfig,
    isDarkTheme: Boolean,
    accentColor: Color
) {
    val safe = config.clamped()
    val tint = if (isDarkTheme) Color(0xFF0A162B) else Color(0xFFF6FAFF)
    val tl = cornerRadiiPx.getOrElse(0) { 0f }.coerceAtLeast(0f)
    val tr = cornerRadiiPx.getOrElse(1) { tl }.coerceAtLeast(0f)
    val br = cornerRadiiPx.getOrElse(2) { tl }.coerceAtLeast(0f)
    val bl = cornerRadiiPx.getOrElse(3) { tl }.coerceAtLeast(0f)
    shader.setFloatUniform("uSize", widthPx.coerceAtLeast(2f), heightPx.coerceAtLeast(2f))
    shader.setFloatUniform("uCornerRadii", tl, tr, br, bl)
    shader.setFloatUniform("uRefraction", safe.refraction)
    shader.setFloatUniform("uSpecularRim", safe.specularRim)
    shader.setFloatUniform("uTintScrim", safe.tintScrim)
    shader.setFloatUniform("uAccentGlow", safe.accentGlow)
    shader.setFloatUniform("uEdgeFalloff", safe.edgeFalloff)
    shader.setFloatUniform("uLensZoom", safe.lensZoom)
    shader.setFloatUniform("uRefractionCurve", safe.refractionCurve)
    shader.setFloatUniform("uDispersion", safe.dispersion)
    shader.setFloatUniform("uTintColor", tint.red, tint.green, tint.blue, 1f)
    shader.setFloatUniform("uAccentColor", accentColor.red, accentColor.green, accentColor.blue, 1f)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun createLiquidGlassBackdropRenderEffect(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    blurRadiusPx: Float,
    config: LiquidGlassConfig,
    isDarkTheme: Boolean,
    accentColor: Color
): ComposeRenderEffect {
    val safe = cornerRadiusPx.coerceAtLeast(0f)
    return createLiquidGlassBackdropRenderEffect(
        shader = shader,
        widthPx = widthPx,
        heightPx = heightPx,
        cornerRadiiPx = floatArrayOf(safe, safe, safe, safe),
        blurRadiusPx = blurRadiusPx,
        config = config,
        isDarkTheme = isDarkTheme,
        accentColor = accentColor
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun createLiquidGlassBackdropRenderEffect(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    cornerRadiiPx: FloatArray,
    blurRadiusPx: Float,
    config: LiquidGlassConfig,
    isDarkTheme: Boolean,
    accentColor: Color
): ComposeRenderEffect {
    configureLiquidGlassBackdropShader(
        shader = shader,
        widthPx = widthPx,
        heightPx = heightPx,
        cornerRadiiPx = cornerRadiiPx,
        config = config,
        isDarkTheme = isDarkTheme,
        accentColor = accentColor
    )
    val agslEffect = AndroidRenderEffect.createRuntimeShaderEffect(shader, "uBackground")
    val safeBlur = blurRadiusPx.coerceIn(0f, 96f)
    val finalEffect = if (safeBlur >= 0.8f) {
        val blurEffect = AndroidRenderEffect.createBlurEffect(
            safeBlur,
            safeBlur,
            Shader.TileMode.CLAMP
        )
        AndroidRenderEffect.createChainEffect(agslEffect, blurEffect)
    } else {
        agslEffect
    }
    return finalEffect.asComposeRenderEffect()
}
