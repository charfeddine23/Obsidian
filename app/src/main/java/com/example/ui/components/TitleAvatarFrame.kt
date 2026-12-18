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
import androidx.compose.runtime.getValue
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

    val orbitPhase: Float
    val wingPhase: Float
    val emberPhase: Float

    if (needsAnimation) {
        val infiniteTransition = rememberInfiniteTransition(label = "title_frame_${spec.titleId}")
        val orbitAnim by infiniteTransition.animateFloat(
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
        val wingAnim by infiniteTransition.animateFloat(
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
        val emberAnim by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "frame_ember_phase"
        )
        orbitPhase = orbitAnim
        wingPhase = wingAnim
        emberPhase = emberAnim
    } else {
        orbitPhase = 0f
        wingPhase = 0f
        emberPhase = 0f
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

/**
 * Draws one articulated Demon/Bat wing extending smoothly from [side] (-1 = left, +1 = right).
 */
private fun DrawScope.drawDemonicWing(
    side: Float,
    cx: Float,
    cy: Float,
    radius: Float,
    spreadFactor: Float,
    beat: Float,
    tipBeat: Float,
    shimmer: Float,
    spec: TitleFrameSpec,
    primary: Color,
    secondary: Color,
    accent: Color,
    ember: Color,
    isDarkTheme: Boolean,
    membranePath: Path,
    veinPath: Path
) {
    val scale = spreadFactor.coerceIn(0.25f, 1.15f)
    val wingReach = radius * (0.65f + 0.95f * scale)
    val beatLift = radius * 0.14f * beat * scale
    val tipWhip = radius * 0.18f * tipBeat * scale

    // Key anatomical landmarks
    val shoulder = Offset(cx + side * radius * 0.62f, cy - radius * 0.08f)
    val rootBottom = Offset(cx + side * radius * 0.48f, cy + radius * 0.56f)

    val elbow = Offset(
        cx + side * (radius * 0.92f + wingReach * 0.28f),
        cy - radius * 0.48f - beatLift * 0.45f
    )
    val thumbClaw = Offset(
        elbow.x + side * radius * 0.12f * scale,
        elbow.y - radius * 0.26f - beatLift * 0.25f
    )
    val tipPrimary = Offset(
        cx + side * (radius * 0.95f + wingReach * 0.92f),
        cy - radius * 0.64f - tipWhip
    )
    val tipMidOuter = Offset(
        cx + side * (radius * 0.90f + wingReach * 0.72f),
        cy + radius * 0.06f - tipWhip * 0.65f
    )
    val tipMidInner = Offset(
        cx + side * (radius * 0.80f + wingReach * 0.46f),
        cy + radius * 0.42f - beatLift * 0.35f
    )
    val tipInner = Offset(
        cx + side * (radius * 0.66f + wingReach * 0.20f),
        cy + radius * 0.62f - beatLift * 0.2f
    )

    // Ambient luminous glow behind the wing
    val wingCenter = Offset((shoulder.x + tipPrimary.x) * 0.5f, (shoulder.y + tipMidInner.y) * 0.5f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                primary.copy(alpha = 0.28f * shimmer),
                ember.copy(alpha = 0.14f * shimmer),
                Color.Transparent
            ),
            center = wingCenter,
            radius = wingReach.coerceAtLeast(4f)
        ),
        radius = wingReach,
        center = wingCenter
    )

    // Translucent scalloped membrane polygon
    membranePath.reset()
    membranePath.moveTo(shoulder.x, shoulder.y)
    membranePath.quadraticTo(
        (shoulder.x + elbow.x) * 0.5f,
        elbow.y - radius * 0.08f,
        elbow.x,
        elbow.y
    )
    membranePath.quadraticTo(
        (elbow.x + tipPrimary.x) * 0.5f,
        tipPrimary.y - radius * 0.14f,
        tipPrimary.x,
        tipPrimary.y
    )
    // Scallop 1: Primary tip -> MidOuter
    membranePath.quadraticTo(
        (tipPrimary.x + tipMidOuter.x) * 0.5f - side * radius * 0.18f * scale,
        (tipPrimary.y + tipMidOuter.y) * 0.5f + radius * 0.05f,
        tipMidOuter.x,
        tipMidOuter.y
    )
    // Scallop 2: MidOuter -> MidInner
    membranePath.quadraticTo(
        (tipMidOuter.x + tipMidInner.x) * 0.5f - side * radius * 0.14f * scale,
        (tipMidOuter.y + tipMidInner.y) * 0.5f - radius * 0.04f,
        tipMidInner.x,
        tipMidInner.y
    )
    // Scallop 3: MidInner -> Inner talon
    membranePath.quadraticTo(
        (tipMidInner.x + tipInner.x) * 0.5f - side * radius * 0.08f * scale,
        (tipMidInner.y + tipInner.y) * 0.5f - radius * 0.06f,
        tipInner.x,
        tipInner.y
    )
    // Scallop 4: Inner talon -> Root bottom
    membranePath.quadraticTo(
        (tipInner.x + rootBottom.x) * 0.5f,
        (tipInner.y + rootBottom.y) * 0.5f - radius * 0.06f,
        rootBottom.x,
        rootBottom.y
    )
    membranePath.close()

    val darkObsidian = if (isDarkTheme) Color(0xFF140716) else Color(0xFF281023)
    val membraneBrush = Brush.linearGradient(
        colors = listOf(
            darkObsidian.copy(alpha = 0.88f),
            primary.copy(alpha = 0.62f * shimmer),
            secondary.copy(alpha = 0.48f * shimmer)
        ),
        start = shoulder,
        end = tipPrimary
    )
    drawPath(path = membranePath, brush = membraneBrush, style = Fill)

    // Luminous rim along membrane border
    drawPath(
        path = membranePath,
        brush = Brush.linearGradient(
            colors = listOf(accent.copy(alpha = 0.85f), primary.copy(alpha = 0.7f)),
            start = elbow,
            end = tipMidInner
        ),
        style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Glowing arcane veins radiating inside the wing cells
    veinPath.reset()
    val midSpars = listOf(tipMidOuter, tipMidInner, tipInner)
    midSpars.forEach { targetTip ->
        val ctrl = Offset((elbow.x + targetTip.x) * 0.52f + side * 4f, (elbow.y + targetTip.y) * 0.48f)
        veinPath.moveTo(elbow.x, elbow.y)
        veinPath.quadraticTo(ctrl.x, ctrl.y, targetTip.x, targetTip.y)
    }
    val sparDarkWidth = (2.8f * scale.coerceAtLeast(0.65f)).dp.toPx()
    val sparGlowWidth = (1.1f * scale.coerceAtLeast(0.65f)).dp.toPx()

    // Articulated dark obsidian wing-ribs + luminous molten core highlight
    drawPath(
        path = veinPath,
        color = darkObsidian.copy(alpha = 0.92f),
        style = Stroke(width = sparDarkWidth * 0.75f, cap = StrokeCap.Round)
    )
    drawPath(
        path = veinPath,
        brush = Brush.linearGradient(
            colors = listOf(accent.copy(alpha = 0.88f * shimmer), ember.copy(alpha = 0.65f)),
            start = elbow,
            end = tipMidOuter
        ),
        style = Stroke(width = sparGlowWidth * 0.85f, cap = StrokeCap.Round)
    )

    // Extra glowing magma cross-vein for Hellfire Apex (#100)
    if (spec.style == FrameOrnamentStyle.HELLFIRE_DEMON_WINGS) {
        veinPath.reset()
        val mid1 = Offset((elbow.x + tipPrimary.x) * 0.55f, (elbow.y + tipPrimary.y) * 0.55f)
        val mid2 = Offset((elbow.x + tipMidOuter.x) * 0.60f, (elbow.y + tipMidOuter.y) * 0.60f)
        val mid3 = Offset((elbow.x + tipMidInner.x) * 0.65f, (elbow.y + tipMidInner.y) * 0.65f)
        veinPath.moveTo(mid1.x, mid1.y)
        veinPath.quadraticTo((mid1.x + mid2.x) * 0.5f, (mid1.y + mid2.y) * 0.5f, mid2.x, mid2.y)
        veinPath.quadraticTo((mid2.x + mid3.x) * 0.5f, (mid2.y + mid3.y) * 0.5f, mid3.x, mid3.y)
        drawPath(
            path = veinPath,
            color = accent.copy(alpha = 0.58f * shimmer),
            style = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Primary leading obsidian wing arm + curved claw thumb spur
    veinPath.reset()
    veinPath.moveTo(shoulder.x, shoulder.y)
    veinPath.quadraticTo((shoulder.x + elbow.x) * 0.5f, elbow.y - radius * 0.08f, elbow.x, elbow.y)
    veinPath.quadraticTo((elbow.x + tipPrimary.x) * 0.5f, tipPrimary.y - radius * 0.14f, tipPrimary.x, tipPrimary.y)
    // Upper thumb claw spur
    veinPath.moveTo(elbow.x, elbow.y)
    veinPath.quadraticTo(
        elbow.x + side * radius * 0.02f,
        elbow.y - radius * 0.16f,
        thumbClaw.x,
        thumbClaw.y
    )

    drawPath(
        path = veinPath,
        color = darkObsidian,
        style = Stroke(width = sparDarkWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = veinPath,
        brush = Brush.linearGradient(
            colors = listOf(primary, accent, secondary),
            start = shoulder,
            end = tipPrimary
        ),
        style = Stroke(width = sparGlowWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * Draws twin curved demonic horns + radiant obsidian core gem crowning the top of the frame.
 */
private fun DrawScope.drawDemonicHornsCrown(
    cx: Float,
    cy: Float,
    radius: Float,
    pulse: Float,
    primary: Color,
    secondary: Color,
    accent: Color,
    isDarkTheme: Boolean,
    hornPath: Path
) {
    val hornBaseY = cy - radius * 0.84f
    val hornTipY = cy - radius * 1.32f
    val obsidian = if (isDarkTheme) Color(0xFF140814) else Color(0xFF271122)

    for (side in listOf(-1f, 1f)) {
        hornPath.reset()
        val outerBaseX = cx + side * radius * 0.44f
        val innerBaseX = cx + side * radius * 0.25f
        val midCurveX = cx + side * radius * 0.62f
        val tipX = cx + side * radius * 0.30f

        hornPath.moveTo(outerBaseX, hornBaseY)
        hornPath.cubicTo(
            midCurveX, hornBaseY - radius * 0.14f,
            midCurveX * 0.98f + cx * 0.02f, hornTipY + radius * 0.14f,
            tipX, hornTipY
        )
        hornPath.quadraticTo(
            cx + side * radius * 0.40f, hornTipY + radius * 0.22f,
            innerBaseX, hornBaseY - radius * 0.05f
        )
        hornPath.close()

        drawPath(
            path = hornPath,
            brush = Brush.linearGradient(
                colors = listOf(obsidian, primary, accent.copy(alpha = pulse)),
                start = Offset(innerBaseX, hornBaseY),
                end = Offset(tipX, hornTipY)
            ),
            style = Fill
        )
        drawPath(
            path = hornPath,
            color = accent.copy(alpha = 0.85f * pulse),
            style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round)
        )
    }

    // Center hovering sovereign sigil diamond between the horns
    drawDiamondGem(
        center = Offset(cx, cy - radius * 1.04f),
        radius = (radius * 0.13f).coerceAtLeast(3.dp.toPx()),
        inner = accent,
        outer = secondary,
        path = hornPath
    )
}

/**
 * Draws a sculpted Imperial Sovereign Crown crest for Tier 4 Legendary titles.
 */
private fun DrawScope.drawImperialCrownCrest(
    cx: Float,
    cy: Float,
    radius: Float,
    withHorns: Boolean,
    primary: Color,
    accent: Color,
    crownPath: Path
) {
    val baseY = cy - radius * 0.95f
    val peakY = cy - radius * (if (withHorns) 1.28f else 1.20f)
    val sidePeakY = cy - radius * 1.12f

    crownPath.reset()
    crownPath.moveTo(cx - radius * 0.28f, baseY + radius * 0.04f)
    crownPath.lineTo(cx - radius * 0.34f, sidePeakY)
    crownPath.lineTo(cx - radius * 0.14f, baseY - radius * 0.06f)
    crownPath.lineTo(cx, peakY)
    crownPath.lineTo(cx + radius * 0.14f, baseY - radius * 0.06f)
    crownPath.lineTo(cx + radius * 0.34f, sidePeakY)
    crownPath.lineTo(cx + radius * 0.28f, baseY + radius * 0.04f)
    crownPath.close()

    drawPath(
        path = crownPath,
        brush = Brush.verticalGradient(colors = listOf(accent, primary)),
        style = Fill
    )
    drawPath(
        path = crownPath,
        color = accent,
        style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawDiamondGem(
    center: Offset,
    radius: Float,
    inner: Color,
    outer: Color,
    path: Path
) {
    path.reset()
    path.moveTo(center.x, center.y - radius * 1.25f)
    path.lineTo(center.x + radius, center.y)
    path.lineTo(center.x, center.y + radius * 1.25f)
    path.lineTo(center.x - radius, center.y)
    path.close()

    drawPath(
        path = path,
        brush = Brush.radialGradient(colors = listOf(inner, outer), center = center, radius = radius * 1.4f),
        style = Fill
    )
}

/**
 * Compact standalone preview badge rendering a title's dedicated Avatar Frame in lists & cards.
 */
@Composable
fun TitleFramePreviewBadge(
    title: TitleItem,
    isUnlocked: Boolean,
    size: Dp = 44.dp,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    modifier: Modifier = Modifier
) {
    val spec = remember(title.id) { TitleFrameCatalog.frameForTitle(title) }
    val primary = spec.primaryColor(isDarkTheme)
    val palette = com.example.ui.theme.rememberEditorialProfilePalette(isDarkTheme)

    TitleAvatarFrame(
        title = title,
        size = size,
        isDarkTheme = isDarkTheme,
        wingSpreadFactor = if (spec.hasAnimatedDemonicWings || spec.style == FrameOrnamentStyle.PHOENIX_REBORN) 0.42f else 1f,
        tagPrefix = "preview_frame",
        modifier = modifier.testTag("title_frame_preview_${title.id}")
    ) { portraitSize ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isUnlocked) palette.sagePillBg else palette.softSurface)
                .border(0.6.dp, palette.cardBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            val iconVector = when {
                !isUnlocked -> Icons.Default.Lock
                spec.hasAnimatedDemonicWings -> Icons.Default.Whatshot
                spec.tier == FrameLuxuryTier.IMPERIAL -> Icons.Default.AutoAwesome
                else -> Icons.Default.MilitaryTech
            }
            Icon(
                imageVector = iconVector,
                contentDescription = spec.getLocalizedFrameName("en"),
                tint = if (isUnlocked) primary else palette.inkMuted,
                modifier = Modifier.size(portraitSize * 0.48f)
            )
        }
    }
}

/**
 * Draws 3 floating triquetra spear prongs + radiant imperial seal for 3 same-person strikes (#101).
 */
private fun DrawScope.drawTripleStrikeSealOverlay(
    cx: Float,
    cy: Float,
    radius: Float,
    orbitPhase: Float,
    pulse: Float,
    primary: Color,
    secondary: Color,
    accent: Color,
    workPath: Path
) {
    // Upper tri-point sovereign crest
    drawImperialCrownCrest(
        cx = cx,
        cy = cy,
        radius = radius,
        withHorns = true,
        primary = secondary,
        accent = accent,
        crownPath = workPath
    )

    val spearR = radius + 4.dp.toPx()
    val rotOffset = orbitPhase * 360f * 0.25f
    for (i in 0 until 3) {
        val deg = -90f + i * 120f + rotOffset
        val rad = Math.toRadians(deg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val perpX = -sinA
        val perpY = cosA
        val baseDist = spearR - 1.5.dp.toPx()
        val tipDist = spearR + 6.5.dp.toPx() * (0.92f + 0.08f * pulse)
        val halfW = 3.2.dp.toPx()

        workPath.reset()
        workPath.moveTo(cx + tipDist * cosA, cy + tipDist * sinA)
        workPath.lineTo(cx + baseDist * cosA + perpX * halfW, cy + baseDist * sinA + perpY * halfW)
        workPath.lineTo(cx + (baseDist - 2.dp.toPx()) * cosA, cy + (baseDist - 2.dp.toPx()) * sinA)
        workPath.lineTo(cx + baseDist * cosA - perpX * halfW, cy + baseDist * sinA - perpY * halfW)
        workPath.close()

        drawPath(
            path = workPath,
            brush = Brush.linearGradient(
                colors = listOf(accent, secondary, primary),
                start = Offset(cx + baseDist * cosA, cy + baseDist * sinA),
                end = Offset(cx + tipDist * cosA, cy + tipDist * sinA)
            ),
            style = Fill
        )
    }
}

/**
 * Draws a 4-spire Royal Aegis Crown crest for 4 same-person strikes (#104).
 */
private fun DrawScope.drawQuadStrikeCrownOverlay(
    cx: Float,
    cy: Float,
    radius: Float,
    pulse: Float,
    primary: Color,
    secondary: Color,
    accent: Color,
    crownPath: Path
) {
    val baseY = cy - radius * 0.94f
    val outerPeakY = cy - radius * 1.24f
    val innerPeakY = cy - radius * (1.36f + 0.04f * pulse)

    crownPath.reset()
    crownPath.moveTo(cx - radius * 0.42f, baseY + radius * 0.04f)
    crownPath.lineTo(cx - radius * 0.48f, outerPeakY)
    crownPath.lineTo(cx - radius * 0.24f, baseY - radius * 0.08f)
    crownPath.lineTo(cx - radius * 0.14f, innerPeakY)
    crownPath.lineTo(cx, baseY - radius * 0.14f)
    crownPath.lineTo(cx + radius * 0.14f, innerPeakY)
    crownPath.lineTo(cx + radius * 0.24f, baseY - radius * 0.08f)
    crownPath.lineTo(cx + radius * 0.48f, outerPeakY)
    crownPath.lineTo(cx + radius * 0.42f, baseY + radius * 0.04f)
    crownPath.close()

    drawPath(
        path = crownPath,
        brush = Brush.verticalGradient(colors = listOf(accent, secondary, primary)),
        style = Fill
    )
    drawPath(
        path = crownPath,
        color = accent.copy(alpha = 0.9f),
        style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
    )

    // Two flanking ruby-gold diamond stars
    for (side in listOf(-1f, 1f)) {
        drawDiamondGem(
            center = Offset(cx + side * radius * 0.14f, innerPeakY - 2.dp.toPx()),
            radius = 2.4.dp.toPx(),
            inner = accent,
            outer = secondary,
            path = crownPath
        )
    }
}

/**
 * Draws the 5-Spire Penta Cataclysm Sovereign Crown & 5 orbiting star prisms (#105).
 */
private fun DrawScope.drawPentaCrownCrestOverlay(
    cx: Float,
    cy: Float,
    radius: Float,
    pulse: Float,
    primary: Color,
    secondary: Color,
    accent: Color,
    crownPath: Path
) {
    val baseY = cy - radius * 0.94f
    val centerPeakY = cy - radius * (1.42f + 0.05f * pulse)
    val midPeakY = cy - radius * 1.28f
    val sidePeakY = cy - radius * 1.18f

    crownPath.reset()
    crownPath.moveTo(cx - radius * 0.46f, baseY + radius * 0.05f)
    crownPath.lineTo(cx - radius * 0.54f, sidePeakY)
    crownPath.lineTo(cx - radius * 0.34f, baseY - radius * 0.06f)
    crownPath.lineTo(cx - radius * 0.24f, midPeakY)
    crownPath.lineTo(cx - radius * 0.11f, baseY - radius * 0.10f)
    crownPath.lineTo(cx, centerPeakY)
    crownPath.lineTo(cx + radius * 0.11f, baseY - radius * 0.10f)
    crownPath.lineTo(cx + radius * 0.24f, midPeakY)
    crownPath.lineTo(cx + radius * 0.34f, baseY - radius * 0.06f)
    crownPath.lineTo(cx + radius * 0.54f, sidePeakY)
    crownPath.lineTo(cx + radius * 0.46f, baseY + radius * 0.05f)
    crownPath.close()

    drawPath(
        path = crownPath,
        brush = Brush.verticalGradient(colors = listOf(accent, primary, secondary)),
        style = Fill
    )
    drawPath(
        path = crownPath,
        color = accent,
        style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
    )

    // Five star-gems along the crown apexes
    val gemOffsets = listOf(
        Offset(cx, centerPeakY - 2.dp.toPx()),
        Offset(cx - radius * 0.24f, midPeakY),
        Offset(cx + radius * 0.24f, midPeakY),
        Offset(cx - radius * 0.54f, sidePeakY),
        Offset(cx + radius * 0.54f, sidePeakY)
    )
    gemOffsets.forEachIndexed { idx, pt ->
        drawDiamondGem(
            center = pt,
            radius = if (idx == 0) 3.0.dp.toPx() else 2.1.dp.toPx(),
            inner = accent,
            outer = secondary,
            path = crownPath
        )
    }
}

/**
 * Draws the Choked Cobra Coil Frame (#102):
 * An obsidian-emerald King Cobra wrapping around the ring, with flared hood,
 * glowing venom slit eyes, animated forked tongue, and luminous cyan-violet
 * constriction bands choking its throat.
 */
private fun DrawScope.drawChokedCobraOverlay(
    cx: Float,
    cy: Float,
    radius: Float,
    wingPhase: Float,
    emberPhase: Float,
    primary: Color,
    secondary: Color,
    accent: Color,
    ember: Color,
    isDarkTheme: Boolean,
    workPath: Path,
    coilPath: Path
) {
    val sway = sin(wingPhase * TWO_PI) * 2.5.dp.toPx()
    val pulse = 0.72f + 0.28f * sin(emberPhase * TWO_PI)
    val darkScale = if (isDarkTheme) Color(0xFF041D15) else Color(0xFF064E3B)

    // 1. Coiled serpent body wrapping lower 250° of the ring
    val coilRadius = radius + 2.8.dp.toPx()
    coilPath.reset()
    val startDeg = 138f
    val endDeg = 415f
    val steps = 40
    for (s in 0..steps) {
        val frac = s / steps.toFloat()
        val deg = startDeg + (endDeg - startDeg) * frac
        val rad = Math.toRadians(deg.toDouble())
        val wave = sin(frac * 6f * PI).toFloat() * 2.4.dp.toPx()
        val r = coilRadius + wave
        val px = cx + r * cos(rad).toFloat()
        val py = cy + r * sin(rad).toFloat()
        if (s == 0) coilPath.moveTo(px, py) else coilPath.lineTo(px, py)
    }

    drawPath(
        path = coilPath,
        color = darkScale,
        style = Stroke(width = 6.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = coilPath,
        brush = Brush.sweepGradient(
            colors = listOf(primary, secondary, darkScale, primary),
            center = Offset(cx, cy)
        ),
        style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Iridescent dorsal spine highlight
    drawPath(
        path = coilPath,
        color = accent.copy(alpha = 0.68f * pulse),
        style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
    )

    // 2. Hooded Cobra rising gracefully above the upper-right crest & arching toward center-top
    val neckBase = Offset(cx + radius * 0.56f, cy - radius * 0.72f)
    val chokePoint = Offset(cx + radius * 0.36f, cy - radius * 0.96f)
    val headCenter = Offset(cx + radius * 0.08f + sway * 0.4f, cy - radius * 1.18f)

    // Flared Cobra Hood silhouette
    workPath.reset()
    workPath.moveTo(neckBase.x, neckBase.y)
    workPath.cubicTo(
        cx + radius * 0.80f, cy - radius * 0.98f,
        cx + radius * 0.52f, cy - radius * 1.36f,
        headCenter.x, headCenter.y - radius * 0.14f
    )
    workPath.cubicTo(
        cx - radius * 0.24f, cy - radius * 1.24f,
        cx - radius * 0.08f, cy - radius * 0.96f,
        chokePoint.x - radius * 0.12f, chokePoint.y + radius * 0.08f
    )
    workPath.close()

    drawPath(
        path = workPath,
        brush = Brush.linearGradient(
            colors = listOf(darkScale, primary, secondary),
            start = neckBase,
            end = headCenter
        ),
        style = Fill
    )
    drawPath(
        path = workPath,
        color = accent.copy(alpha = 0.88f * pulse),
        style = Stroke(width = 1.1.dp.toPx(), join = StrokeJoin.Round)
    )

    // 3. Constriction / Choke Rings ("المختنقة") clamping tightly around the cobra's throat!
    val band1Start = Offset(chokePoint.x - radius * 0.18f, chokePoint.y - radius * 0.04f)
    val band1End = Offset(chokePoint.x + radius * 0.20f, chokePoint.y + radius * 0.10f)
    val band2Start = Offset(neckBase.x - radius * 0.16f, neckBase.y - radius * 0.06f)
    val band2End = Offset(neckBase.x + radius * 0.18f, neckBase.y + radius * 0.08f)

    listOf(band1Start to band1End, band2Start to band2End).forEach { (bStart, bEnd) ->
        drawLine(
            color = ember.copy(alpha = 0.55f * pulse),
            start = bStart,
            end = bEnd,
            strokeWidth = 4.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = secondary,
            start = bStart,
            end = bEnd,
            strokeWidth = 2.1.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // 4. Glowing Venom Eyes & Animated Forked Tongue
    val leftEye = Offset(headCenter.x - radius * 0.07f, headCenter.y - radius * 0.03f)
    val rightEye = Offset(headCenter.x + radius * 0.06f, headCenter.y - radius * 0.02f)
    drawCircle(color = secondary, radius = 1.8.dp.toPx(), center = leftEye)
    drawCircle(color = secondary, radius = 1.8.dp.toPx(), center = rightEye)

    val tongueExtend = 1f + 0.35f * sin(wingPhase * TWO_PI)
    val tongueStart = Offset(headCenter.x - radius * 0.12f, headCenter.y + radius * 0.04f)
    val tongueMid = Offset(tongueStart.x - radius * 0.14f * tongueExtend, tongueStart.y + radius * 0.05f)
    workPath.reset()
    workPath.moveTo(tongueStart.x, tongueStart.y)
    workPath.lineTo(tongueMid.x, tongueMid.y)
    workPath.lineTo(tongueMid.x - 3.dp.toPx(), tongueMid.y - 2.2.dp.toPx())
    workPath.moveTo(tongueMid.x, tongueMid.y)
    workPath.lineTo(tongueMid.x - 3.dp.toPx(), tongueMid.y + 2.2.dp.toPx())
    drawPath(
        path = workPath,
        color = Color(0xFFFB7185),
        style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
    )
}

/**
 * Draws the Maidens' Tormentor Frame (#103 — «معذب الفتيات»):
 * Sculpted luxury silhouette of an enchanting Empress rising gracefully above the frame,
 * extending both graceful arms above the user's head while cascading rose-gold stardust
 * and crimson-blush gems.
 */
private fun DrawScope.drawMaidensTormentorOverlay(
    cx: Float,
    cy: Float,
    radius: Float,
    wingPhase: Float,
    emberPhase: Float,
    primary: Color,
    secondary: Color,
    accent: Color,
    ember: Color,
    isDarkTheme: Boolean,
    workPath: Path,
    silhouettePath: Path
) {
    val breathLift = sin(wingPhase * TWO_PI) * 2.2.dp.toPx()
    val pulse = 0.76f + 0.24f * sin(emberPhase * TWO_PI)
    val velvetDark = if (isDarkTheme) Color(0xFF280B1B) else Color(0xFF4C0519)

    // 1. Halo Veil / Flowing Hair Waves behind the Empress crest
    val headCenter = Offset(cx, cy - radius * 1.18f - breathLift * 0.35f)
    val headR = (radius * 0.135f).coerceAtLeast(3.2.dp.toPx())

    silhouettePath.reset()
    silhouettePath.moveTo(cx - radius * 0.42f, cy - radius * 0.88f)
    silhouettePath.cubicTo(
        cx - radius * 0.46f, cy - radius * 1.24f,
        cx - radius * 0.16f, headCenter.y - headR * 1.7f,
        cx, headCenter.y - headR * 1.45f
    )
    silhouettePath.cubicTo(
        cx + radius * 0.16f, headCenter.y - headR * 1.7f,
        cx + radius * 0.46f, cy - radius * 1.24f,
        cx + radius * 0.42f, cy - radius * 0.88f
    )
    silhouettePath.quadraticTo(cx, cy - radius * 0.96f, cx - radius * 0.42f, cy - radius * 0.88f)
    silhouettePath.close()

    drawPath(
        path = silhouettePath,
        brush = Brush.verticalGradient(
            colors = listOf(primary.copy(alpha = 0.42f * pulse), velvetDark.copy(alpha = 0.88f))
        ),
        style = Fill
    )
    drawPath(
        path = silhouettePath,
        color = accent.copy(alpha = 0.72f * pulse),
        style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round)
    )

    // 2. Graceful Upper Torso & Shoulders rising from top collar of the frame
    val shoulderY = cy - radius * 0.98f
    workPath.reset()
    workPath.moveTo(cx - radius * 0.22f, cy - radius * 0.90f)
    workPath.quadraticTo(cx - radius * 0.18f, shoulderY, cx - radius * 0.06f, shoulderY - headR * 0.35f)
    workPath.lineTo(cx + radius * 0.06f, shoulderY - headR * 0.35f)
    workPath.quadraticTo(cx + radius * 0.18f, shoulderY, cx + radius * 0.22f, cy - radius * 0.90f)
    workPath.close()

    drawPath(
        path = workPath,
        brush = Brush.verticalGradient(colors = listOf(primary, velvetDark)),
        style = Fill
    )

    // 3. Head + Delicate Tiara Crown above her silhouette
    drawCircle(
        brush = Brush.radialGradient(colors = listOf(accent, primary), center = headCenter, radius = headR * 1.2f),
        radius = headR,
        center = headCenter
    )
    // Crown jewel above head
    drawDiamondGem(
        center = Offset(headCenter.x, headCenter.y - headR * 1.35f),
        radius = (headR * 0.48f).coerceAtLeast(2.dp.toPx()),
        inner = accent,
        outer = secondary,
        path = workPath
    )

    // 4. Twin Graceful Outstretched Arms & Hands arched elegantly over the user's head!
    for (side in listOf(-1f, 1f)) {
        val shoulder = Offset(cx + side * radius * 0.16f, shoulderY)
        val elbow = Offset(cx + side * radius * 0.56f, cy - radius * 1.16f - breathLift * 0.5f)
        val wrist = Offset(cx + side * radius * 0.92f, cy - radius * 0.86f - breathLift)
        val fingerTipTop = Offset(wrist.x + side * radius * 0.14f, wrist.y - radius * 0.04f - breathLift * 0.4f)
        val fingerTipLow = Offset(wrist.x + side * radius * 0.11f, wrist.y + radius * 0.11f - breathLift * 0.3f)

        // Silk ribbon flowing beneath each extended arm
        workPath.reset()
        workPath.moveTo(shoulder.x, shoulder.y + 1.5.dp.toPx())
        workPath.cubicTo(
            elbow.x, elbow.y + radius * 0.22f,
            wrist.x - side * radius * 0.12f, wrist.y + radius * 0.25f,
            wrist.x + side * radius * 0.04f, wrist.y + radius * 0.34f
        )
        drawPath(
            path = workPath,
            brush = Brush.linearGradient(
                colors = listOf(ember.copy(alpha = 0.62f), secondary.copy(alpha = 0.28f)),
                start = shoulder,
                end = wrist
            ),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )

        // Sculpted outstretched arm arc
        workPath.reset()
        workPath.moveTo(shoulder.x, shoulder.y)
        workPath.quadraticTo(elbow.x, elbow.y, wrist.x, wrist.y)
        workPath.lineTo(fingerTipTop.x, fingerTipTop.y)
        workPath.moveTo(wrist.x, wrist.y)
        workPath.lineTo(fingerTipLow.x, fingerTipLow.y)

        drawPath(
            path = workPath,
            color = velvetDark.copy(alpha = 0.9f),
            style = Stroke(width = 3.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = workPath,
            brush = Brush.linearGradient(
                colors = listOf(primary, secondary, accent),
                start = shoulder,
                end = fingerTipTop
            ),
            style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Shimmering blush-gold star diamond suspended from each graceful hand
        drawDiamondGem(
            center = Offset(fingerTipTop.x, fingerTipTop.y + radius * 0.14f),
            radius = 2.6.dp.toPx(),
            inner = accent,
            outer = secondary,
            path = workPath
        )
    }
}

/**
 * Luxurious, animated dynamic Striker Name banner displayed prominently ABOVE
 * multi-strike titles (3, 4, and 5 strikes from the same person in one day).
 */
@Composable
fun DynamicStrikerNameCrest(
    strikerName: String,
    title: TitleItem,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    compact: Boolean = false,
    testTag: String = "dynamic_striker_name_crest",
    modifier: Modifier = Modifier
) {
    val cleanName = strikerName.trim()
    if (cleanName.isBlank()) return

    val spec = remember(title.id) { TitleFrameCatalog.frameForTitle(title) }
    val primary = spec.primaryColor(isDarkTheme)
    val secondary = spec.secondaryColor(isDarkTheme)
    val accent = spec.accentColor(isDarkTheme)

    val transition = rememberInfiniteTransition(label = "striker_crest_${title.id}")
    val shimmerPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "striker_crest_shimmer"
    )

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            primary.copy(alpha = 0.85f),
            accent.copy(alpha = 0.95f),
            secondary.copy(alpha = 0.85f),
            primary.copy(alpha = 0.85f)
        ),
        start = Offset(shimmerPhase * 180f, 0f),
        end = Offset(shimmerPhase * 180f + 160f, 44f)
    )
    val bgColor = if (isDarkTheme) {
        Color(0xFF1A0F1A).copy(alpha = 0.92f)
    } else {
        primary.copy(alpha = 0.09f)
    }
    val textColor = if (isDarkTheme) accent else primary

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.2.dp, borderBrush, RoundedCornerShape(50))
            .padding(
                horizontal = if (compact) 8.dp else 11.dp,
                vertical = if (compact) 3.dp else 4.dp
            )
            .testTag(testTag)
    ) {
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = secondary,
            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
        )
        Text(
            text = cleanName,
            fontSize = if (compact) 10.5.sp else 12.5.sp,
            fontFamily = com.example.ui.theme.PlayfairDisplay,
            fontWeight = FontWeight.ExtraBold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = secondary,
            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
        )
    }
}
