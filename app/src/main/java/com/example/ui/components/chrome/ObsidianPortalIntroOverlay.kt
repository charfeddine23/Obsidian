package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.util.HapticHelper
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot

/**
 * Expanding Liquid-Glass Portal intro overlay:
 * 1. The Obsidian emblem ring enters with a smooth spring-like settle and luminous specular arcs.
 * 2. A refined circular portal aperture punches open right through the ring core using an offscreen
 *    compositing layer and BlendMode.Clear, revealing the live screen directly underneath with zero cut.
 * 3. Tapping anywhere fast-forwards the portal open immediately.
 */
@Composable
fun ObsidianPortalIntroOverlay(
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean = true,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val skipDesc = stringResource(R.string.intro_portal_skip_cd)
    val appTitle = stringResource(R.string.app_name).uppercase()

    // Animation timeline drivers (0f..1f)
    val emblemReveal = remember { Animatable(0f) }
    val arcSweep = remember { Animatable(0f) }
    val titleReveal = remember { Animatable(0f) }
    val portalExpand = remember { Animatable(0f) }
    var isSkipping by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme
    val backdropBase = colorScheme.background
    val accentCyan = colorScheme.primary
    val goldBright = colorScheme.tertiary
    val goldSoft = if (isDarkTheme) goldBright else Color(0xFFC9A54D)
    val rimLight = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)

    fun finishPortal(fast: Boolean) {
        if (isSkipping && fast) return
        isSkipping = true
        scope.launch {
            val portalEase = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
            portalExpand.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (fast) 320 else 640,
                    easing = portalEase
                )
            )
            onFinished()
        }
    }

    LaunchedEffect(Unit) {
        val entranceEase = CubicBezierEasing(0.18f, 0.9f, 0.24f, 1.0f)
        coroutineScope {
            launch {
                emblemReveal.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = entranceEase)
                )
            }
            launch {
                delay(120L)
                arcSweep.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(240L)
                titleReveal.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = entranceEase)
                )
            }
        }
        if (!isSkipping) {
            delay(180L)
            if (isHapticEnabled) {
                runCatching { HapticHelper.triggerActionHaptic(context, true) }
            }
            finishPortal(fast = false)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("obsidian_portal_intro_overlay")
            .semantics { contentDescription = skipDesc }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = { finishPortal(fast = true) }
            ),
        contentAlignment = Alignment.Center
    ) {
        // 1. Solid backdrop with circular offscreen aperture expanding from the emblem center
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        ) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)
            val maxRadius = hypot(w, h) * 0.62f
            val p = portalExpand.value.coerceIn(0f, 1f)
            val fadeOut = (1f - ((p - 0.72f).coerceAtLeast(0f) / 0.28f)).coerceIn(0f, 1f)
            val startHoleRadius = 18.dp.toPx()
            val holeRadius = if (p <= 0f) 0f else startHoleRadius + (maxRadius - startHoleRadius) * p

            // Base obsidian/day gradient veil
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        backdropBase.copy(alpha = 0.96f * fadeOut),
                        backdropBase.copy(alpha = fadeOut)
                    ),
                    center = center,
                    radius = maxRadius
                )
            )

            // Ambient subtle luminous aura before portal bursts open
            val auraAlpha = (emblemReveal.value * (1f - p * 1.15f)).coerceIn(0f, 1f)
            if (auraAlpha > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            goldSoft.copy(alpha = (if (isDarkTheme) 0.16f else 0.12f) * auraAlpha),
                            accentCyan.copy(alpha = (if (isDarkTheme) 0.10f else 0.07f) * auraAlpha),
                            Color.Transparent
                        ),
                        center = center,
                        radius = 190.dp.toPx()
                    ),
                    radius = 190.dp.toPx(),
                    center = center
                )
            }

            // Punch transparent circular portal opening through the center
            if (holeRadius > 0.5f) {
                drawCircle(
                    color = Color.Transparent,
                    radius = holeRadius,
                    center = center,
                    blendMode = BlendMode.Clear
                )
            }
        }

        // 2. Specular metallic gold & liquid-glass rings hugging the expanding portal edge
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)
            val maxRadius = hypot(w, h) * 0.62f
            val e = emblemReveal.value.coerceIn(0f, 1f)
            val s = arcSweep.value.coerceIn(0f, 1f)
            val p = portalExpand.value.coerceIn(0f, 1f)

            val ringAlpha = (e * (1f - (p - 0.55f).coerceAtLeast(0f) / 0.45f)).coerceIn(0f, 1f)
            if (ringAlpha <= 0.01f) return@Canvas

            val restingRadius = 56.dp.toPx() * (0.78f + 0.22f * e)
            val portalRadius = restingRadius + (maxRadius - restingRadius) * p

            // Sweeping primary gold ring arc
            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to Color.Transparent,
                    0.22f to goldSoft.copy(alpha = 0.85f * ringAlpha),
                    0.5f to rimLight.copy(alpha = 0.65f * ringAlpha),
                    0.78f to accentCyan.copy(alpha = 0.58f * ringAlpha),
                    1.0f to Color.Transparent,
                    center = center
                ),
                startAngle = -90f + (s * 110f) + (p * 120f),
                sweepAngle = (280f * s + 80f * p).coerceAtMost(360f),
                useCenter = false,
                topLeft = Offset(center.x - portalRadius, center.y - portalRadius),
                size = androidx.compose.ui.geometry.Size(portalRadius * 2f, portalRadius * 2f),
                style = Stroke(
                    width = (2.2.dp.toPx() + (1.8.dp.toPx() * (1f - p))).coerceAtLeast(1.dp.toPx()),
                    cap = StrokeCap.Round
                )
            )

            // Secondary crisp outer ripple expanding slightly ahead during portal burst
            if (p > 0.02f) {
                val haloRadius = portalRadius + 18.dp.toPx() * (0.4f + p)
                val haloAlpha = (1f - p).coerceIn(0f, 1f) * 0.45f
                drawCircle(
                    color = accentCyan.copy(alpha = haloAlpha),
                    radius = haloRadius,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
        }

        // 3. Center Obsidian Emblem + Wordmark (fades and lifts subtly as portal opens)
        val p = portalExpand.value.coerceIn(0f, 1f)
        val contentAlpha = (1f - (p / 0.42f)).coerceIn(0f, 1f)
        if (contentAlpha > 0.01f) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.graphicsLayer {
                    val scale = (0.72f + 0.28f * emblemReveal.value) + (0.26f * p)
                    scaleX = scale
                    scaleY = scale
                    alpha = emblemReveal.value * contentAlpha
                }
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = appTitle,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(132.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = appTitle,
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    letterSpacing = 4.sp,
                    color = colorScheme.onBackground,
                    modifier = Modifier.graphicsLayer {
                        val t = titleReveal.value.coerceIn(0f, 1f)
                        alpha = t * contentAlpha
                        translationY = (1f - t) * 14.dp.toPx()
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.intro_portal_tagline),
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer {
                        val t = titleReveal.value.coerceIn(0f, 1f)
                        alpha = t * 0.78f * contentAlpha
                    }
                )
            }
        }
    }
}
