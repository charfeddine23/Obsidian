package com.example.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayPurple
import com.example.ui.theme.LiquidGlassConfig
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet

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

private fun resolveCornerRadiiPx(
    shape: Shape,
    fallbackRadiusPx: Float,
    size: Size,
    layoutDirection: androidx.compose.ui.unit.LayoutDirection,
    density: androidx.compose.ui.unit.Density
): FloatArray {
    val maxR = (minOf(size.width, size.height) * 0.5f - 0.5f).coerceAtLeast(0f)
    if (shape === androidx.compose.foundation.shape.CircleShape) {
        return floatArrayOf(maxR, maxR, maxR, maxR)
    }
    if (shape is androidx.compose.foundation.shape.CornerBasedShape) {
        val tl = shape.topStart.toPx(size, density).coerceIn(0f, maxR)
        val tr = shape.topEnd.toPx(size, density).coerceIn(0f, maxR)
        val br = shape.bottomEnd.toPx(size, density).coerceIn(0f, maxR)
        val bl = shape.bottomStart.toPx(size, density).coerceIn(0f, maxR)
        return if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) {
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

/**
 * Draws a live AGSL optical backdrop refraction + blur lens (API 33+ RuntimeShader,
 * API 31–32 RenderEffect blur + lens zoom, and clean Surface ShaderBrush fallback on API <31 / Robolectric).
 * Only captures sibling [backdropLayer] slices into a local [lensBackdropLayer] so foreground icons
 * and text remain 100% razor-sharp with zero nested cross-node recording cycles.
 */
fun Modifier.liquidGlassBackdropRefraction(
    backdropLayer: GraphicsLayer?,
    backdropCoordsProvider: (() -> LayoutCoordinates?)? = null,
    backdropReadyProvider: (() -> Boolean)? = null,
    explicitOffsetInBackdropPx: Offset? = null,
    cornerRadiusDp: Dp? = null,
    shape: Shape? = null,
    config: LiquidGlassConfig? = null,
    accentColor: Color? = null,
    isDarkTheme: Boolean? = null,
    redrawTickProvider: (() -> Any?)? = null
): Modifier = composed {
    val activeConfig = (config ?: LocalLiquidGlassConfig.current).clamped()
    val dark = isDarkTheme ?: LocalAppDarkTheme.current
    val resolvedAccent = accentColor ?: if (dark) NeonCyan else DayCyan
    val resolvedSecondary = if (dark) NeonViolet else DayPurple
    val resolvedCornerDp = cornerRadiusDp ?: activeConfig.cornerRadiusDp.dp
    val resolvedShape = shape ?: RoundedCornerShape(resolvedCornerDp)
    val density = LocalDensity.current
    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    val cornerPx = with(density) { resolvedCornerDp.toPx() }
    val blurPx = with(density) { activeConfig.blurIntensityDp.dp.toPx() }.coerceIn(0f, 96f)
    val tintColor = if (dark) Color(0xFF0B162C) else Color(0xFFF6FAFF)

    var ownCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var ownSizePx by remember { mutableStateOf(IntSize.Zero) }
    val lensBackdropLayer = rememberGraphicsLayer()

    val agslBackdropRenderEffect = if (isAgslDeviceSupported() && ownSizePx.width >= 2 && ownSizePx.height >= 2) {
        remember(
            activeConfig,
            ownSizePx,
            resolvedShape,
            cornerPx,
            blurPx,
            dark,
            resolvedAccent,
            layoutDirection
        ) {
            runCatching {
                val wPx = ownSizePx.width.toFloat().coerceAtLeast(2f)
                val hPx = ownSizePx.height.toFloat().coerceAtLeast(2f)
                val radii = resolveCornerRadiiPx(
                    shape = resolvedShape,
                    fallbackRadiusPx = cornerPx,
                    size = Size(wPx, hPx),
                    layoutDirection = layoutDirection,
                    density = density
                )
                val shader = RuntimeShader(LIQUID_GLASS_REFRACTION_AGSL)
                createLiquidGlassBackdropRenderEffect(
                    shader = shader,
                    widthPx = wPx,
                    heightPx = hPx,
                    cornerRadiiPx = radii,
                    blurRadiusPx = blurPx,
                    config = activeConfig,
                    isDarkTheme = dark,
                    accentColor = resolvedAccent
                )
            }.getOrNull()
        }
    } else {
        null
    }

    val api31BlurRenderEffect = if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
        !isRobolectricTestRuntime() &&
        blurPx >= 0.8f
    ) {
        remember(blurPx) {
            runCatching {
                AndroidRenderEffect.createBlurEffect(
                    blurPx,
                    blurPx,
                    Shader.TileMode.CLAMP
                ).asComposeRenderEffect()
            }.getOrNull()
        }
    } else {
        null
    }

    val surfaceShader = if (isAgslDeviceSupported()) {
        remember { runCatching { RuntimeShader(LIQUID_GLASS_SURFACE_AGSL) }.getOrNull() }
    } else {
        null
    }

    val rawBorderAlpha = (0.28f + activeConfig.specularRim * 0.55f).coerceIn(0.22f, 0.90f)
    val glassBorderBrush = remember(
        dark,
        resolvedAccent,
        resolvedSecondary,
        activeConfig.dispersion,
        activeConfig.specularRim
    ) {
        if (activeConfig.dispersion > 0.02f) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = (0.42f + activeConfig.specularRim * 0.42f).coerceIn(0.25f, 0.90f)),
                    resolvedAccent.copy(alpha = rawBorderAlpha),
                    Color(0xFFEC4899).copy(alpha = (activeConfig.dispersion * 2.0f).coerceIn(0.12f, 0.58f)),
                    resolvedSecondary.copy(alpha = rawBorderAlpha * 0.85f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = (0.42f + activeConfig.specularRim * 0.42f).coerceIn(0.25f, 0.90f)),
                    resolvedAccent.copy(alpha = rawBorderAlpha),
                    resolvedSecondary.copy(alpha = rawBorderAlpha * 0.75f)
                )
            )
        }
    }

    this
        .onSizeChanged { ownSizePx = it }
        .onGloballyPositioned { ownCoords = it }
        .clip(resolvedShape)
        .drawWithContent {
            // Observe animation/scroll ticks when rendering live refracted backdrops
            redrawTickProvider?.invoke()
            val w = size.width
            val h = size.height
            val isRealBackdropDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isRobolectricTestRuntime()
            val backdropReady = isRealBackdropDevice &&
                backdropLayer != null &&
                (backdropReadyProvider?.invoke() != false) &&
                backdropLayer.size.width > 0 &&
                backdropLayer.size.height > 0
            val offsetInBackdrop = if (backdropReady) {
                explicitOffsetInBackdropPx ?: run {
                    val bCoords = backdropCoordsProvider?.invoke()
                    val oCoords = ownCoords
                    if (bCoords != null && oCoords != null && bCoords.isAttached && oCoords.isAttached) {
                        bCoords.localPositionOf(oCoords, Offset.Zero)
                    } else {
                        null
                    }
                }
            } else {
                null
            }

            if (w >= 2f && h >= 2f && backdropLayer != null && backdropReady && offsetInBackdrop != null) {
                val intW = w.toInt().coerceAtLeast(2)
                val intH = h.toInt().coerceAtLeast(2)
                if (agslBackdropRenderEffect != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    lensBackdropLayer.record(size = IntSize(intW, intH)) {
                        translate(left = -offsetInBackdrop.x, top = -offsetInBackdrop.y) {
                            drawLayer(backdropLayer)
                        }
                    }
                    lensBackdropLayer.renderEffect = agslBackdropRenderEffect
                    drawLayer(lensBackdropLayer)
                    drawContent()
                    return@drawWithContent
                } else {
                    val zoom = activeConfig.lensZoom.coerceIn(0.90f, 1.15f)
                    lensBackdropLayer.record(size = IntSize(intW, intH)) {
                        scale(scaleX = zoom, scaleY = zoom, pivot = Offset(w * 0.5f, h * 0.5f)) {
                            translate(left = -offsetInBackdrop.x, top = -offsetInBackdrop.y) {
                                drawLayer(backdropLayer)
                            }
                        }
                    }
                    lensBackdropLayer.renderEffect = api31BlurRenderEffect
                    drawLayer(lensBackdropLayer)
                    drawRect(color = tintColor.copy(alpha = activeConfig.tintScrim.coerceIn(0.04f, 0.72f)))
                    drawContent()
                    return@drawWithContent
                }
            }

            if (w >= 2f && h >= 2f) {
                val radii = resolveCornerRadiiPx(
                    shape = resolvedShape,
                    fallbackRadiusPx = cornerPx,
                    size = size,
                    layoutDirection = layoutDirection,
                    density = density
                )
                val effectiveBlurNorm = (activeConfig.blurIntensityDp / 32f).coerceIn(0f, 1f)
                val agslBrush = if (surfaceShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    runCatching {
                        surfaceShader.setFloatUniform("uSize", w, h)
                        surfaceShader.setFloatUniform("uCornerRadii", radii[0], radii[1], radii[2], radii[3])
                        surfaceShader.setFloatUniform("uRefraction", activeConfig.refraction)
                        surfaceShader.setFloatUniform("uSpecularRim", activeConfig.specularRim)
                        surfaceShader.setFloatUniform("uTintScrim", activeConfig.tintScrim)
                        surfaceShader.setFloatUniform("uAccentGlow", activeConfig.accentGlow)
                        surfaceShader.setFloatUniform("uEdgeFalloff", activeConfig.edgeFalloff)
                        surfaceShader.setFloatUniform("uLensZoom", activeConfig.lensZoom)
                        surfaceShader.setFloatUniform("uRefractionCurve", activeConfig.refractionCurve)
                        surfaceShader.setFloatUniform("uDispersion", activeConfig.dispersion)
                        surfaceShader.setFloatUniform("uBlurIntensity", effectiveBlurNorm)
                        surfaceShader.setFloatUniform("uTintColor", tintColor.red, tintColor.green, tintColor.blue, 1f)
                        surfaceShader.setFloatUniform("uAccentColor", resolvedAccent.red, resolvedAccent.green, resolvedAccent.blue, 1f)
                        surfaceShader.setFloatUniform("uSecondaryColor", resolvedSecondary.red, resolvedSecondary.green, resolvedSecondary.blue, 1f)
                        ShaderBrush(surfaceShader)
                    }.getOrNull()
                } else {
                    null
                }
                if (agslBrush != null) {
                    drawRect(brush = agslBrush)
                } else {
                    val fillAlpha = (activeConfig.tintScrim * 0.82f + effectiveBlurNorm * 0.10f + if (dark) 0.16f else 0.24f)
                        .coerceIn(0.10f, 0.78f)
                    val midAlpha = (fillAlpha * 0.42f + activeConfig.accentGlow * 0.14f).coerceIn(0.08f, 0.45f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                tintColor.copy(alpha = (fillAlpha + activeConfig.specularRim * 0.12f).coerceIn(0.12f, 0.85f)),
                                resolvedAccent.copy(alpha = midAlpha),
                                tintColor.copy(alpha = fillAlpha)
                            )
                        )
                    )
                }
            }
            drawContent()
        }
        .border(1.1.dp, glassBorderBrush, resolvedShape)
}

/**
 * Genuine Liquid Glass surface modifier used for all cards, panels, and buttons when
 * [LiquidGlassConfig.customGlassEnabled] is true (or [forceGlass] is true).
 * On API 33+, uses an AGSL [RuntimeShader] via [ShaderBrush] to compute per-corner SDF edge falloff,
 * chromatic prism rim dispersion, specular sheen, and lens dome depth in GPU at 60–90 FPS.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape? = null,
    accentColor: Color? = null,
    secondaryColor: Color? = null,
    isDarkTheme: Boolean? = null,
    isButton: Boolean = false,
    selected: Boolean = false,
    isInnerPanel: Boolean = false,
    configOverride: LiquidGlassConfig? = null,
    cornerRadiusOverrideDp: Dp? = null,
    isDarkened: Boolean = false,
    forceGlass: Boolean = false
): Modifier = composed {
    val activeConfig = (configOverride ?: LocalLiquidGlassConfig.current).clamped()
    if (!forceGlass && !activeConfig.customGlassEnabled) {
        return@composed this
    }

    val dark = isDarkTheme ?: LocalAppDarkTheme.current
    val effectiveDarkSurface = dark || isDarkened
    val resolvedAccent = accentColor ?: if (dark) NeonCyan else DayCyan
    val resolvedSecondary = secondaryColor ?: if (dark) NeonViolet else DayPurple
    val effectiveCornerDp = cornerRadiusOverrideDp ?: if (isButton) {
        (activeConfig.cornerRadiusDp * 0.72f).coerceIn(10f, 24f).dp
    } else {
        activeConfig.cornerRadiusDp.dp
    }
    val resolvedShape = shape ?: RoundedCornerShape(effectiveCornerDp)
    val density = LocalDensity.current
    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    val cornerPx = with(density) { effectiveCornerDp.toPx() }
    val tintColor = when {
        isDarkened -> Color(0xFF040914)
        dark -> Color(0xFF0B162C)
        else -> Color(0xFFF6FAFF)
    }

    val effectiveTintScrim = when {
        isDarkened && selected -> 0.80f
        isDarkened && isInnerPanel -> 0.68f
        isDarkened -> 0.74f
        selected -> (activeConfig.tintScrim + 0.14f).coerceIn(0.18f, 0.85f)
        isInnerPanel -> (activeConfig.tintScrim * 0.60f).coerceIn(0.06f, 0.48f)
        else -> activeConfig.tintScrim
    }
    val effectiveAccentGlow = when {
        selected -> (activeConfig.accentGlow + 0.32f).coerceIn(0.32f, 1.0f)
        isInnerPanel -> (activeConfig.accentGlow * 0.72f).coerceIn(0f, 1f)
        else -> activeConfig.accentGlow
    }
    val effectiveSpecularRim = when {
        selected -> (activeConfig.specularRim + 0.16f).coerceIn(0.28f, 1.0f)
        isInnerPanel -> (activeConfig.specularRim * 0.78f).coerceIn(0.05f, 1f)
        else -> activeConfig.specularRim
    }
    val effectiveBlurNorm = ((activeConfig.blurIntensityDp / 32f) * (if (isInnerPanel) 0.72f else 1f)).coerceIn(0f, 1f)

    val useAgslBrush = isAgslDeviceSupported() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val surfaceShader = if (useAgslBrush) {
        remember { runCatching { RuntimeShader(LIQUID_GLASS_SURFACE_AGSL) }.getOrNull() }
    } else {
        null
    }

    val rawBorderAlpha = (0.28f + effectiveSpecularRim * 0.55f).coerceIn(0.22f, 0.90f)
    val borderAlpha = when {
        selected -> (rawBorderAlpha + 0.25f).coerceIn(0.72f, 0.98f)
        isInnerPanel -> (rawBorderAlpha * 0.76f).coerceIn(0.16f, 0.72f)
        else -> rawBorderAlpha
    }
    val glassBorderBrush = remember(
        effectiveDarkSurface,
        isDarkened,
        resolvedAccent,
        resolvedSecondary,
        activeConfig.dispersion,
        effectiveSpecularRim,
        selected,
        isInnerPanel
    ) {
        when {
            selected -> Brush.linearGradient(
                colors = listOf(
                    resolvedAccent.copy(alpha = 0.95f),
                    Color.White.copy(alpha = if (effectiveDarkSurface) 0.72f else 0.92f),
                    resolvedAccent.copy(alpha = borderAlpha)
                )
            )
            activeConfig.dispersion > 0.02f -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = (0.42f + effectiveSpecularRim * 0.42f).coerceIn(0.25f, 0.90f)),
                    resolvedAccent.copy(alpha = borderAlpha),
                    Color(0xFFEC4899).copy(alpha = (activeConfig.dispersion * 2.0f).coerceIn(0.12f, 0.58f)),
                    resolvedSecondary.copy(alpha = borderAlpha * 0.85f)
                )
            )
            else -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = (0.42f + effectiveSpecularRim * 0.42f).coerceIn(0.25f, 0.90f)),
                    resolvedAccent.copy(alpha = borderAlpha),
                    resolvedSecondary.copy(alpha = borderAlpha * 0.75f)
                )
            )
        }
    }
    val strokeWidthDp = when {
        selected -> 1.4.dp
        isInnerPanel -> 0.85.dp
        isButton -> 1.dp
        else -> 1.1.dp
    }

    this
        .clip(resolvedShape)
        .drawWithCache {
            val w = size.width.coerceAtLeast(2f)
            val h = size.height.coerceAtLeast(2f)
            val radii = resolveCornerRadiiPx(
                shape = resolvedShape,
                fallbackRadiusPx = cornerPx,
                size = size,
                layoutDirection = layoutDirection,
                density = density
            )
            val agslBrush = if (surfaceShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runCatching {
                    surfaceShader.setFloatUniform("uSize", w, h)
                    surfaceShader.setFloatUniform("uCornerRadii", radii[0], radii[1], radii[2], radii[3])
                    surfaceShader.setFloatUniform("uRefraction", activeConfig.refraction)
                    surfaceShader.setFloatUniform("uSpecularRim", effectiveSpecularRim)
                    surfaceShader.setFloatUniform("uTintScrim", effectiveTintScrim)
                    surfaceShader.setFloatUniform("uAccentGlow", effectiveAccentGlow)
                    surfaceShader.setFloatUniform("uEdgeFalloff", activeConfig.edgeFalloff)
                    surfaceShader.setFloatUniform("uLensZoom", activeConfig.lensZoom)
                    surfaceShader.setFloatUniform("uRefractionCurve", activeConfig.refractionCurve)
                    surfaceShader.setFloatUniform("uDispersion", activeConfig.dispersion)
                    surfaceShader.setFloatUniform("uBlurIntensity", effectiveBlurNorm)
                    surfaceShader.setFloatUniform("uTintColor", tintColor.red, tintColor.green, tintColor.blue, 1f)
                    surfaceShader.setFloatUniform("uAccentColor", resolvedAccent.red, resolvedAccent.green, resolvedAccent.blue, 1f)
                    surfaceShader.setFloatUniform("uSecondaryColor", resolvedSecondary.red, resolvedSecondary.green, resolvedSecondary.blue, 1f)
                    ShaderBrush(surfaceShader)
                }.getOrNull()
            } else {
                null
            }

            val fallbackFillAlpha = if (isDarkened) {
                (effectiveTintScrim * 0.90f + effectiveBlurNorm * 0.08f).coerceIn(0.66f, 0.86f)
            } else {
                (
                    effectiveTintScrim * 0.82f +
                        effectiveBlurNorm * 0.10f +
                        (if (isInnerPanel) 0.08f else if (dark) 0.16f else 0.24f)
                    ).coerceIn(0.10f, 0.78f)
            }
            val midAccentAlpha = when {
                selected -> if (effectiveDarkSurface) 0.34f else 0.26f
                isInnerPanel -> (fallbackFillAlpha * 0.28f + effectiveAccentGlow * 0.08f).coerceIn(0.05f, 0.32f)
                else -> (fallbackFillAlpha * 0.42f + effectiveAccentGlow * 0.14f).coerceIn(0.08f, 0.45f)
            }
            val fallbackBrush = Brush.verticalGradient(
                colors = listOf(
                    tintColor.copy(alpha = (fallbackFillAlpha + effectiveSpecularRim * 0.12f).coerceIn(0.12f, 0.85f)),
                    resolvedAccent.copy(alpha = midAccentAlpha),
                    tintColor.copy(alpha = fallbackFillAlpha)
                )
            )
            val isCircular = resolvedShape === androidx.compose.foundation.shape.CircleShape ||
                (radii[0] >= minOf(w, h) * 0.48f && radii[1] >= minOf(w, h) * 0.48f)

            onDrawBehind {
                if (size.width < 2f || size.height < 2f) return@onDrawBehind
                if (agslBrush != null) {
                    drawRect(brush = agslBrush)
                } else {
                    drawRect(brush = fallbackBrush)
                    // Specular top caustic sheen (skipped on circular shapes where radial border already catches top light)
                    if (!isCircular) {
                        val rimAlpha = (0.16f + effectiveSpecularRim * 0.50f).coerceIn(0.08f, 0.75f)
                        val startX = radii[0].coerceAtMost(w * 0.25f)
                        val endX = (w - radii[1].coerceAtMost(w * 0.25f)).coerceAtLeast(startX)
                        if (endX - startX >= 4f) {
                            drawLine(
                                color = Color.White.copy(alpha = rimAlpha),
                                start = Offset(startX, 1.2.dp.toPx()),
                                end = Offset(endX, 1.2.dp.toPx()),
                                strokeWidth = 1.2.dp.toPx()
                            )
                        }
                    }
                }
            }
        }
        .border(strokeWidthDp, glassBorderBrush, resolvedShape)
}

