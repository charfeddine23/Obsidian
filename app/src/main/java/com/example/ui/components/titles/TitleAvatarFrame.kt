package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.profile.FrameLuxuryTier
import com.example.data.profile.FrameOrnamentStyle
import com.example.data.profile.TitleFrameCatalog
import com.example.data.profile.TitleFrameSpec
import com.example.data.profile.TitleItem
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.NeonRose
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val TWO_PI = (2.0 * PI).toFloat()

/**
 * Renders the dynamically scaled avatar frame for a given [TitleItem].
 * Luxury scales smoothly across 6 tiers:
 *   0 (NONE)          -> Minimal hairline ring
 *   1 (ORDINARY)      -> Clean metallic rim + subtle engraved ticks
 *   2 (REFINED)       -> Dual emerald/jade forged bezel + chevron prongs + sweep sheen
 *   3 (PRISM)         -> Faceted orbital prism + diamond nodes + orbiting energy sparks
 *   4 (IMPERIAL)      -> Sovereign gold crown crest + filigree arcs + rising embers
 *   5 (DEMONIC_WINGS) -> Articulated smoothly animated Devil/Demon Wings + curved horns + hellfire/abyssal embers
 *
 * Outer box preserves [size] bounds strictly while allowing unclipped vector wings to fan laterally.
 */
@Composable
fun TitleAvatarFrame(
    title: TitleItem,
    size: Dp,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    wingSpreadFactor: Float = 1.0f,
    holdProgress: Float = 0f,
    isHoldWarning: Boolean = false,
    tagPrefix: String = "avatar_frame",
    portraitContent: @Composable BoxScope.(portraitSize: Dp) -> Unit
) {
    val spec = remember(title.id) { TitleFrameCatalog.frameForTitle(title) }
    val primary = spec.primaryColor(isDarkTheme)
    val secondary = spec.secondaryColor(isDarkTheme)
    val accent = spec.accentColor(isDarkTheme)
    val ember = spec.emberColor(isDarkTheme)

    val portraitFraction = when (spec.tier) {
        FrameLuxuryTier.NONE -> 0.90f
        FrameLuxuryTier.ORDINARY -> 0.89f
        FrameLuxuryTier.REFINED -> 0.86f
        FrameLuxuryTier.PRISM -> 0.84f
        FrameLuxuryTier.IMPERIAL -> 0.80f
        FrameLuxuryTier.DEMONIC_WINGS, FrameLuxuryTier.MYTHIC_SPECIAL -> 0.75f
    }
    val portraitSize = size * portraitFraction

    val needsAnimation = spec.hasSweepGlow ||
        spec.hasOrbitingSparks ||
        spec.hasFloatingEmbers ||
        spec.hasAnimatedDemonicWings

    val orbitPhaseState: State<Float>?
    val wingPhaseState: State<Float>?
    val emberPhaseState: State<Float>?

    if (needsAnimation) {
        val infiniteTransition = rememberInfiniteTransition(label = "title_frame_${spec.titleId}")
        orbitPhaseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (spec.tier) {
                        FrameLuxuryTier.ORDINARY -> 7000
                        FrameLuxuryTier.REFINED -> 5200
                        FrameLuxuryTier.PRISM -> 3800
                        FrameLuxuryTier.IMPERIAL -> 3000
                        FrameLuxuryTier.DEMONIC_WINGS, FrameLuxuryTier.MYTHIC_SPECIAL -> 2600
                        FrameLuxuryTier.NONE -> 8000
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "frame_orbit_phase"
        )
        wingPhaseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (spec.style == FrameOrnamentStyle.HELLFIRE_DEMON_WINGS) 2400 else 2700,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "frame_wing_phase"
        )
        emberPhaseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "frame_ember_phase"
        )
    } else {
        orbitPhaseState = null
        wingPhaseState = null
        emberPhaseState = null
    }

    val backdropPath = remember { Path() }
    val veinPath = remember { Path() }
    val hornPath = remember { Path() }
    val crownPath = remember { Path() }

    val activeFrameTag = when {
        spec.style == FrameOrnamentStyle.CHOKED_COBRA -> "${tagPrefix}_choked_cobra_${spec.titleId}"
        spec.style == FrameOrnamentStyle.MAIDENS_TORMENTOR -> "${tagPrefix}_maidens_tormentor_${spec.titleId}"
        spec.style == FrameOrnamentStyle.ZONE_OVERLORD -> "${tagPrefix}_zone_overlord_${spec.titleId}"
        spec.style == FrameOrnamentStyle.MIDNIGHT_PHANTOM -> "${tagPrefix}_midnight_phantom_${spec.titleId}"
        spec.style == FrameOrnamentStyle.PHOENIX_REBORN -> "${tagPrefix}_phoenix_reborn_${spec.titleId}"
        spec.style == FrameOrnamentStyle.GLACIAL_SOVEREIGN -> "${tagPrefix}_glacial_sovereign_${spec.titleId}"
        spec.style == FrameOrnamentStyle.VARIETY_STRIKER -> "${tagPrefix}_variety_striker_${spec.titleId}"
        spec.style == FrameOrnamentStyle.FIRST_STRIKE_APEX -> "${tagPrefix}_first_strike_apex_${spec.titleId}"
        spec.hasAnimatedDemonicWings -> "${tagPrefix}_demonic_wings_${spec.titleId}"
        else -> "${tagPrefix}_tier_${spec.tier.tierIndex}"
    }

    Box(
        modifier = modifier
            .size(size)
            .testTag(activeFrameTag),
        contentAlignment = Alignment.Center
    ) {
        // Backdrop layer: Glow, Demonic Wings, Rings, Engraved Notches
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("${tagPrefix}_spec_${spec.titleId}")
        ) {
            if (this.size.minDimension < 4f) return@Canvas
            val orbitPhase = orbitPhaseState?.value ?: 0f
            val wingPhase = wingPhaseState?.value ?: 0f
            val emberPhase = emberPhaseState?.value ?: 0f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val portraitRadius = portraitSize.toPx() / 2f
            val ringRadius = (portraitRadius + 2.dp.toPx()).coerceAtMost(this.size.minDimension / 2f - 1.dp.toPx())
            if (ringRadius < 2f) return@Canvas

            // 1. Demonic Wings (behind portrait & ring) for Tier 5
            if (spec.hasAnimatedDemonicWings && wingSpreadFactor > 0.05f) {
                val primaryBeat = sin(wingPhase * TWO_PI)
                val tipBeat = sin(wingPhase * TWO_PI - 0.62f)
                val shimmer = 0.72f + 0.28f * sin(emberPhase * TWO_PI)

                drawDemonicWing(
                    side = -1f,
                    cx = cx,
                    cy = cy,
                    radius = ringRadius,
                    spreadFactor = wingSpreadFactor,
                    beat = primaryBeat,
                    tipBeat = tipBeat,
                    shimmer = shimmer,
                    spec = spec,
                    primary = primary,
                    secondary = secondary,
                    accent = accent,
                    ember = ember,
                    isDarkTheme = isDarkTheme,
                    membranePath = backdropPath,
                    veinPath = veinPath
                )
                drawDemonicWing(
                    side = 1f,
                    cx = cx,
                    cy = cy,
                    radius = ringRadius,
                    spreadFactor = wingSpreadFactor,
                    beat = primaryBeat,
                    tipBeat = tipBeat,
                    shimmer = shimmer,
                    spec = spec,
                    primary = primary,
                    secondary = secondary,
                    accent = accent,
                    ember = ember,
                    isDarkTheme = isDarkTheme,
                    membranePath = backdropPath,
                    veinPath = veinPath
                )
            } else if (spec.style == FrameOrnamentStyle.PHOENIX_REBORN && wingSpreadFactor > 0.05f) {
                drawPhoenixRebornBackdropWings(
                    cx = cx,
                    cy = cy,
                    radius = ringRadius,
                    spreadFactor = wingSpreadFactor,
                    wingPhase = wingPhase,
                    emberPhase = emberPhase,
                    primary = primary,
                    secondary = secondary,
                    accent = accent,
                    ember = ember,
                    wingPath = backdropPath
                )
            }

            // 2. Ambient Aura Glow
            if (spec.tier.tierIndex >= FrameLuxuryTier.REFINED.tierIndex) {
                val glowAlpha = when (spec.tier) {
                    FrameLuxuryTier.REFINED -> 0.14f
                    FrameLuxuryTier.PRISM -> 0.20f
                    FrameLuxuryTier.IMPERIAL -> 0.25f
                    FrameLuxuryTier.DEMONIC_WINGS, FrameLuxuryTier.MYTHIC_SPECIAL -> 0.34f + 0.08f * sin(emberPhase * TWO_PI)
                    else -> 0f
                }
                val glowRadius = ringRadius * (1.24f + 0.05f * sin(orbitPhase * TWO_PI))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = glowAlpha),
                            secondary.copy(alpha = glowAlpha * 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = glowRadius.coerceAtLeast(2f)
                    ),
                    radius = glowRadius,
                    center = Offset(cx, cy)
                )
            }

            // 3. Base Bevel Ring + Tier-Scaled Metallic/Cyber Frame
            val strokePx = spec.ringThicknessDp.dp.toPx().coerceAtMost(ringRadius * 0.28f)
            val baseGradient = if (spec.hasSweepGlow) {
                val shift = orbitPhase * 360f
                val angleRad = Math.toRadians(shift.toDouble())
                val dirX = cos(angleRad).toFloat() * ringRadius
                val dirY = sin(angleRad).toFloat() * ringRadius
                Brush.linearGradient(
                    colors = listOf(primary, accent, secondary, primary),
                    start = Offset(cx - dirX, cy - dirY),
                    end = Offset(cx + dirX, cy + dirY)
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(primary, secondary),
                    start = Offset(cx, cy - ringRadius),
                    end = Offset(cx, cy + ringRadius)
                )
            }

            drawCircle(
                brush = baseGradient,
                radius = ringRadius,
                center = Offset(cx, cy),
                style = Stroke(width = strokePx)
            )

            // Secondary outer delicate ring for Tier >= 2
            if (spec.tier.tierIndex >= FrameLuxuryTier.REFINED.tierIndex) {
                val outerR = (ringRadius + strokePx * 0.9f).coerceAtMost(this.size.minDimension / 2f + 4.dp.toPx())
                drawCircle(
                    color = accent.copy(
                        alpha = if (spec.tier == FrameLuxuryTier.DEMONIC_WINGS || spec.tier == FrameLuxuryTier.MYTHIC_SPECIAL) 0.55f else 0.38f
                    ),
                    radius = outerR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // 4. Unique Geometric Notches / Etched Runes per Title ID
            if (spec.notchCount > 0) {
                val tickRotationDeg = if (spec.tier.tierIndex >= FrameLuxuryTier.PRISM.tierIndex) {
                    orbitPhase * 360f * 0.25f
                } else {
                    (spec.titleId * 17f) % 360f
                }
                val tickInner = ringRadius + strokePx * 0.35f
                val tickOuter = ringRadius + strokePx * 1.45f
                val stepDeg = 360f / spec.notchCount.toFloat()
                for (i in 0 until spec.notchCount) {
                    val deg = tickRotationDeg + i * stepDeg - 90f
                    val rad = Math.toRadians(deg.toDouble())
                    val cosA = cos(rad).toFloat()
                    val sinA = sin(rad).toFloat()
                    drawLine(
                        color = if (i % 2 == 0) accent.copy(alpha = 0.85f) else primary.copy(alpha = 0.65f),
                        start = Offset(cx + tickInner * cosA, cy + tickInner * sinA),
                        end = Offset(cx + tickOuter * cosA, cy + tickOuter * sinA),
                        strokeWidth = if (spec.tier.tierIndex >= FrameLuxuryTier.IMPERIAL.tierIndex) 1.8.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Inner circular portrait slot (clipped strictly to circle)
        Box(
            modifier = Modifier
                .size(portraitSize)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            portraitContent(portraitSize)
        }

        // Foreground overlay: Gems, Crown / Demonic Horns, Orbiting Sparks, Embers, Hold Progress
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (this.size.minDimension < 4f) return@Canvas
            val orbitPhase = orbitPhaseState?.value ?: 0f
            val wingPhase = wingPhaseState?.value ?: 0f
            val emberPhase = emberPhaseState?.value ?: 0f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val portraitRadius = portraitSize.toPx() / 2f
            val ringRadius = (portraitRadius + 2.dp.toPx()).coerceAtMost(this.size.minDimension / 2f - 1.dp.toPx())
            if (ringRadius < 2f) return@Canvas

            // 1. Bespoke Mythic & Crown Foregrounds
            when (spec.style) {
                FrameOrnamentStyle.CHOKED_COBRA -> {
                    drawChokedCobraOverlay(
                        cx = cx,
                        cy = cy,
                        radius = ringRadius,
                        wingPhase = wingPhase,
                        emberPhase = emberPhase,
                        primary = primary,
                        secondary = secondary,
                        accent = accent,
                        ember = ember,
                        isDarkTheme = isDarkTheme,
                        workPath = hornPath,
                        coilPath = crownPath
                    )
                }

                FrameOrnamentStyle.MAIDENS_TORMENTOR -> {
                    drawMaidensTormentorOverlay(
                        cx = cx,
                        cy = cy,
                        radius = ringRadius,
                        wingPhase = wingPhase,
                        emberPhase = emberPhase,
                        primary = primary,
                        secondary = secondary,
                        accent = accent,
                        ember = ember,
                        isDarkTheme = isDarkTheme,
                        workPath = hornPath,
                        silhouettePath = crownPath
                    )
                }

                FrameOrnamentStyle.TRIPLE_STRIKE_SEAL -> {
                    drawTripleStrikeSealOverlay(
                        cx = cx,
                        cy = cy,
                        radius = ringRadius,
                        orbitPhase = orbitPhase,
                        pulse = 0.75f + 0.25f * sin(emberPhase * TWO_PI),
                        primary = primary,
                        secondary = secondary,
                        accent = accent,
                        workPath = crownPath
                    )
                }

                FrameOrnamentStyle.QUAD_STRIKE_AEGIS -> {
                    drawQuadStrikeCrownOverlay(
                        cx = cx,
                        cy = cy,
                        radius = ringRadius,
                        pulse = 0.75f + 0.25f * sin(emberPhase * TWO_PI),
                        primary = primary,
                        secondary = secondary,
                        accent = accent,
                        crownPath = crownPath
                    )
                }

                FrameOrnamentStyle.PENTA_STRIKE_CATACLYSM -> {
                    drawDemonicHornsCrown(
                        cx = cx,
                        cy = cy,
                        radius = ringRadius,
                        pulse = 0.75f + 0.25f * sin(emberPhase * TWO_PI),
                        primary = primary,
                        secondary = secondary,
                        accent = accent,
                        isDarkTheme = isDarkTheme,
                        hornPath = hornPath
                    )
                    drawPentaCrownCrestOverlay(
                        cx = cx,
                        cy = cy,
                        radius = ringRadius,
                        pulse = 0.75f + 0.25f * sin(emberPhase * TWO_PI),
                        primary = primary,
                        secondary = secondary,
                        accent = accent,
                        crownPath = crownPath
                    )
                }

                FrameOrnamentStyle.ZONE_OVERLORD -> {
                    drawZoneOverlordOverlay(
                        cx = cx,
                        cy = cy,
                        radius = ringRadius,
                        orbitPhase = orbitPhase,
                        pulse = 0.75f + 0.25f * sin(emberPhase * TWO_PI),
                        primary = primary,
                        secondary = secondary,
                        accent = accent,
                        workPath = crownPath
                    )
                }

                FrameOrnamentStyle.MIDNIGHT_PHANTOM -> {
                    drawMidnightPhantomOverlay(
                        cx = cx,
                        cy = cy,
                        radius = ringRadius,
                        orbitPhase = orbitPhase,
                        emberPhase = emberPhase,
                        primary = primary,
                        secondary = secondary,
                        accent = accent,
                        ember = ember,
                        workPath = hornPath,
                        crescentPath = crownPath
                    )
                }

                FrameOrnamentStyle.PHOENIX_REBORN -> {
                    drawPhoenixRebornCrestOverlay(
                        cx = cx,
                        cy = cy,
                        radius = ringRadius,
                        pulse = 0.75f + 0.25f * sin(emberPhase * TWO_PI),
                        primary = primary,
                        secondary = secondary,
                        accent = accent,
                        crestPath = crownPath
                    )
                }

                FrameOrnamentStyle.GLACIAL_SOVEREIGN -> {
                    drawGlacialSovereignOverlay(
                        cx = cx,
                        cy = cy,
                        radius = ringRadius,
                        orbitPhase = orbitPhase,
                        pulse = 0.75f + 0.25f * sin(emberPhase * TWO_PI),
                        primary = primary,
                        secondary = secondary,
                        accent = accent,
                        crystalPath = crownPath
                    )
                }

                FrameOrnamentStyle.VARIETY_STRIKER -> {
                    drawVarietyStrikerOverlay(
                        cx = cx,
                        cy = cy,
                        radius = ringRadius,
                        pulse = 0.75f + 0.25f * sin(emberPhase * TWO_PI),
                        primary = primary,
                        secondary = secondary,
                        accent = accent,
                        shieldPath = crownPath
                    )
                }

                FrameOrnamentStyle.FIRST_STRIKE_APEX -> {
                    drawFirstStrikeApexOverlay(
                        cx = cx,
                        cy = cy,
                        radius = ringRadius,
                        orbitPhase = orbitPhase,
                        pulse = 0.75f + 0.25f * sin(emberPhase * TWO_PI),
                        primary = primary,
                        secondary = secondary,
                        accent = accent,
                        workPath = crownPath
                    )
                }

                else -> {
                    if (spec.hasAnimatedDemonicWings) {
                        drawDemonicHornsCrown(
                            cx = cx,
                            cy = cy,
                            radius = ringRadius,
                            pulse = 0.75f + 0.25f * sin(emberPhase * TWO_PI),
                            primary = primary,
                            secondary = secondary,
                            accent = accent,
                            isDarkTheme = isDarkTheme,
                            hornPath = hornPath
                        )
                    } else if (spec.tier == FrameLuxuryTier.IMPERIAL) {
                        drawImperialCrownCrest(
                            cx = cx,
                            cy = cy,
                            radius = ringRadius,
                            withHorns = spec.hasCrownHorns,
                            primary = primary,
                            accent = accent,
                            crownPath = crownPath
                        )
                    }
                }
            }

            // 2. Faceted Diamond Gems at cardinal/radial nodes (Tier >= 2 with gems)
            if (spec.gemCount > 0 && !spec.hasAnimatedDemonicWings) {
                val gemR = ringRadius + 1.8.dp.toPx()
                val gemStep = 360f / spec.gemCount.toFloat()
                val gemSize = when (spec.tier) {
                    FrameLuxuryTier.REFINED -> 2.3.dp.toPx()
                    FrameLuxuryTier.PRISM -> 2.8.dp.toPx()
                    else -> 3.2.dp.toPx()
                }
                for (i in 0 until spec.gemCount) {
                    val deg = i * gemStep - 90f
                    val rad = Math.toRadians(deg.toDouble())
                    val gx = cx + gemR * cos(rad).toFloat()
                    val gy = cy + gemR * sin(rad).toFloat()
                    drawDiamondGem(Offset(gx, gy), gemSize, accent, primary, crownPath)
                }
            }

            // 3. Orbiting Energy Sparks (Tier >= 3 or high Tier 2)
            if (spec.hasOrbitingSparks) {
                val sparkCount = when (spec.tier) {
                    FrameLuxuryTier.DEMONIC_WINGS -> 3
                    FrameLuxuryTier.IMPERIAL -> 2
                    else -> 2
                }
                val orbitR = ringRadius + 3.2.dp.toPx()
                for (s in 0 until sparkCount) {
                    val angleDeg = (orbitPhase * 360f) + (s * (360f / sparkCount))
                    val rad = Math.toRadians(angleDeg.toDouble())
                    val sx = cx + orbitR * cos(rad).toFloat()
                    val sy = cy + orbitR * sin(rad).toFloat()
                    drawCircle(
                        color = accent.copy(alpha = 0.92f),
                        radius = 2.2.dp.toPx(),
                        center = Offset(sx, sy)
                    )
                    drawCircle(
                        color = primary.copy(alpha = 0.35f),
                        radius = 4.6.dp.toPx(),
                        center = Offset(sx, sy)
                    )
                }
            }

            // 4. Drifting Rising Embers for Imperial / Demonic Wings
            if (spec.hasFloatingEmbers && wingSpreadFactor >= 0.4f) {
                val emberCount = if (spec.hasAnimatedDemonicWings) 8 else 5
                for (e in 0 until emberCount) {
                    val seed = (e * 0.137f + spec.titleId * 0.051f) % 1f
                    val life = (emberPhase + seed) % 1f
                    val sideFactor = if (e % 2 == 0) -1f else 1f
                    val lateralSpread = ringRadius * (0.45f + (e % 3) * 0.32f) * wingSpreadFactor.coerceAtLeast(0.5f)
                    val sway = sin((life * 2f + e) * PI).toFloat() * 4.dp.toPx()
                    val ex = cx + sideFactor * lateralSpread + sway
                    val ey = cy + ringRadius * 0.55f - (life * ringRadius * 1.45f)
                    val alpha = sin(life * PI).toFloat().coerceIn(0f, 1f) * 0.9f
                    val radiusPx = (1.2f + (1f - life) * 1.6f).dp.toPx()
                    drawCircle(
                        color = ember.copy(alpha = alpha),
                        radius = radiusPx,
                        center = Offset(ex, ey)
                    )
                    drawCircle(
                        color = accent.copy(alpha = alpha * 0.8f),
                        radius = radiusPx * 0.45f,
                        center = Offset(ex, ey)
                    )
                }
            }

            // 5. Long-Press 5s Hold Reset Progress Arc
            if (holdProgress > 0.01f || isHoldWarning) {
                drawArc(
                    color = NeonRose,
                    startAngle = -90f,
                    sweepAngle = holdProgress.coerceIn(0.02f, 1f) * 360f,
                    useCenter = false,
                    topLeft = Offset(cx - ringRadius, cy - ringRadius),
                    size = androidx.compose.ui.geometry.Size(ringRadius * 2f, ringRadius * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

