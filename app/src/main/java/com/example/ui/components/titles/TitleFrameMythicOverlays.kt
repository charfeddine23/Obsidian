package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val MYTHIC_TWO_PI = (2.0 * PI).toFloat()

private fun DrawScope.drawStarSpark(
    center: Offset,
    radius: Float,
    color: Color,
    path: Path
) {
    val inner = radius * 0.34f
    path.reset()
    path.moveTo(center.x, center.y - radius)
    path.lineTo(center.x + inner, center.y - inner)
    path.lineTo(center.x + radius, center.y)
    path.lineTo(center.x + inner, center.y + inner)
    path.lineTo(center.x, center.y + radius)
    path.lineTo(center.x - inner, center.y + inner)
    path.lineTo(center.x - radius, center.y)
    path.lineTo(center.x - inner, center.y - inner)
    path.close()
    drawPath(path = path, color = color, style = Fill)
}

private fun DrawScope.drawDiamondFacet(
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
        brush = Brush.radialGradient(
            colors = listOf(inner, outer),
            center = center,
            radius = (radius * 1.4f).coerceAtLeast(1f)
        ),
        style = Fill
    )
}

/**
 * 1. Zone Overlord (#106):
 * Concentric orbital radar track, sweeping coordinate scan arc,
 * 4 emerald-gold compass cardinal blades, and top sovereign north star.
 */
internal fun DrawScope.drawZoneOverlordOverlay(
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
    val radarR = radius + 4.4.dp.toPx()
    drawCircle(
        color = primary.copy(alpha = 0.42f),
        radius = radarR,
        center = Offset(cx, cy),
        style = Stroke(width = 1.dp.toPx())
    )

    // Sweeping radar beam arc
    val sweepStart = orbitPhase * 360f - 90f
    drawArc(
        brush = Brush.sweepGradient(
            colors = listOf(
                Color.Transparent,
                primary.copy(alpha = 0.15f),
                secondary.copy(alpha = 0.72f * pulse),
                accent
            ),
            center = Offset(cx, cy)
        ),
        startAngle = sweepStart,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = Offset(cx - radarR, cy - radarR),
        size = Size(radarR * 2f, radarR * 2f),
        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
    )

    // 4 Cardinal compass needles (N, E, S, W)
    val cardinals = listOf(-90f, 0f, 90f, 180f)
    cardinals.forEachIndexed { idx, deg ->
        val rad = Math.toRadians(deg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val perpX = -sinA
        val perpY = cosA
        val isNorth = idx == 0
        val baseDist = radius - 0.5.dp.toPx()
        val tipDist = radius + (if (isNorth) 9.5.dp.toPx() else 6.8.dp.toPx()) * (0.94f + 0.06f * pulse)
        val halfW = if (isNorth) 3.6.dp.toPx() else 2.5.dp.toPx()

        workPath.reset()
        workPath.moveTo(cx + tipDist * cosA, cy + tipDist * sinA)
        workPath.lineTo(cx + baseDist * cosA + perpX * halfW, cy + baseDist * sinA + perpY * halfW)
        workPath.lineTo(cx + (baseDist - 2.dp.toPx()) * cosA, cy + (baseDist - 2.dp.toPx()) * sinA)
        workPath.lineTo(cx + baseDist * cosA - perpX * halfW, cy + baseDist * sinA - perpY * halfW)
        workPath.close()

        drawPath(
            path = workPath,
            brush = Brush.linearGradient(
                colors = if (isNorth) listOf(accent, secondary, primary) else listOf(primary, secondary),
                start = Offset(cx + baseDist * cosA, cy + baseDist * sinA),
                end = Offset(cx + tipDist * cosA, cy + tipDist * sinA)
            ),
            style = Fill
        )
    }

    drawStarSpark(
        center = Offset(cx, cy - radius - 10.5.dp.toPx()),
        radius = 4.2.dp.toPx() * (0.92f + 0.08f * pulse),
        color = accent,
        path = workPath
    )
}

/**
 * 2. Midnight Phantom (#107):
 * Velvet midnight-indigo aura + silver crescent moon perched gracefully above
 * the left-top rim + drifting twinkling astral stars.
 */
internal fun DrawScope.drawMidnightPhantomOverlay(
    cx: Float,
    cy: Float,
    radius: Float,
    orbitPhase: Float,
    emberPhase: Float,
    primary: Color,
    secondary: Color,
    accent: Color,
    ember: Color,
    workPath: Path,
    crescentPath: Path
) {
    val pulse = 0.72f + 0.28f * sin(emberPhase * MYTHIC_TWO_PI)
    val moonCenter = Offset(cx - radius * 0.42f, cy - radius * 0.98f)
    val moonR = (radius * 0.23f).coerceAtLeast(5.dp.toPx())

    // Crescent silhouette built smoothly with twin arcs
    crescentPath.reset()
    val steps = 28
    for (i in 0..steps) {
        val frac = i / steps.toFloat()
        val ang = (-130f + frac * 260f) * PI.toFloat() / 180f
        val px = moonCenter.x + moonR * cos(ang)
        val py = moonCenter.y + moonR * sin(ang)
        if (i == 0) crescentPath.moveTo(px, py) else crescentPath.lineTo(px, py)
    }
    val innerOffset = Offset(moonCenter.x + moonR * 0.42f, moonCenter.y - moonR * 0.14f)
    val innerR = moonR * 0.78f
    for (i in steps downTo 0) {
        val frac = i / steps.toFloat()
        val ang = (-118f + frac * 236f) * PI.toFloat() / 180f
        val px = innerOffset.x + innerR * cos(ang)
        val py = innerOffset.y + innerR * sin(ang)
        crescentPath.lineTo(px, py)
    }
    crescentPath.close()

    drawPath(
        path = crescentPath,
        brush = Brush.linearGradient(
            colors = listOf(accent, secondary, primary),
            start = Offset(moonCenter.x - moonR, moonCenter.y - moonR),
            end = Offset(moonCenter.x + moonR, moonCenter.y + moonR)
        ),
        style = Fill
    )
    drawPath(
        path = crescentPath,
        color = accent.copy(alpha = 0.9f * pulse),
        style = Stroke(width = 0.8.dp.toPx(), join = StrokeJoin.Round)
    )

    // Twinkling midnight stars circling the upper & lower arcs
    val starAngles = listOf(-48f, -15f, 38f, 132f, 172f)
    starAngles.forEachIndexed { idx, baseDeg ->
        val deg = baseDeg + sin((orbitPhase + idx * 0.2f) * MYTHIC_TWO_PI) * 5f
        val rad = Math.toRadians(deg.toDouble())
        val dist = radius + (4.5f + (idx % 2) * 2.5f).dp.toPx()
        val starPt = Offset(cx + dist * cos(rad).toFloat(), cy + dist * sin(rad).toFloat())
        val twinkle = 0.55f + 0.45f * sin((emberPhase * MYTHIC_TWO_PI) + idx * 1.3f)
        drawStarSpark(
            center = starPt,
            radius = (if (idx == 0) 4.2f else 3.0f).dp.toPx() * twinkle,
            color = if (idx % 2 == 0) accent.copy(alpha = twinkle) else ember.copy(alpha = twinkle),
            path = workPath
        )
    }
}

/**
 * 3. Phoenix Reborn (#108):
 * Backdrop layered molten-gold/crimson Phoenix Fire Wings fanning out behind the portrait,
 * plus foreground radiant Phoenix Crown Crest above the bezel.
 */
internal fun DrawScope.drawPhoenixRebornBackdropWings(
    cx: Float,
    cy: Float,
    radius: Float,
    spreadFactor: Float,
    wingPhase: Float,
    emberPhase: Float,
    primary: Color,
    secondary: Color,
    accent: Color,
    ember: Color,
    wingPath: Path
) {
    if (spreadFactor <= 0.05f) return
    val scale = spreadFactor.coerceIn(0.28f, 1.15f)
    val beat = sin(wingPhase * MYTHIC_TWO_PI) * radius * 0.13f * scale
    val shimmer = 0.76f + 0.24f * sin(emberPhase * MYTHIC_TWO_PI)
    val wingReach = radius * (0.70f + 0.92f * scale)

    for (side in listOf(-1f, 1f)) {
        val shoulder = Offset(cx + side * radius * 0.64f, cy - radius * 0.06f)
        // 3 cascading phoenix pinion feathers per wing
        val featherSpecs = listOf(
            Triple(1.00f, -0.78f, 0.26f),
            Triple(0.84f, -0.26f, 0.22f),
            Triple(0.62f, 0.22f, 0.18f)
        )
        featherSpecs.forEachIndexed { idx, (reachMult, yMult, widthMult) ->
            val tip = Offset(
                cx + side * (radius * 0.88f + wingReach * reachMult),
                cy + radius * yMult - beat * (1f - idx * 0.22f)
            )
            val ctrlTop = Offset(
                (shoulder.x + tip.x) * 0.52f,
                tip.y - radius * widthMult - beat * 0.35f
            )
            val ctrlBottom = Offset(
                (shoulder.x + tip.x) * 0.46f,
                tip.y + radius * (widthMult * 0.95f)
            )
            wingPath.reset()
            wingPath.moveTo(shoulder.x, shoulder.y + idx * 2.dp.toPx())
            wingPath.quadraticTo(ctrlTop.x, ctrlTop.y, tip.x, tip.y)
            wingPath.quadraticTo(ctrlBottom.x, ctrlBottom.y, shoulder.x, shoulder.y + (idx + 1) * 3.dp.toPx())
            wingPath.close()

            drawPath(
                path = wingPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        secondary.copy(alpha = 0.85f * shimmer),
                        ember.copy(alpha = 0.78f * shimmer),
                        primary.copy(alpha = 0.92f * shimmer),
                        accent.copy(alpha = 0.95f)
                    ),
                    start = shoulder,
                    end = tip
                ),
                style = Fill
            )
            drawPath(
                path = wingPath,
                color = accent.copy(alpha = 0.72f * shimmer),
                style = Stroke(width = 0.85.dp.toPx(), join = StrokeJoin.Round)
            )
        }
    }
}

internal fun DrawScope.drawPhoenixRebornCrestOverlay(
    cx: Float,
    cy: Float,
    radius: Float,
    pulse: Float,
    primary: Color,
    secondary: Color,
    accent: Color,
    crestPath: Path
) {
    val baseY = cy - radius * 0.92f
    val centerTipY = cy - radius * (1.42f + 0.05f * pulse)
    val wingTipY = cy - radius * 1.24f

    crestPath.reset()
    crestPath.moveTo(cx, baseY - radius * 0.06f)
    crestPath.quadraticTo(cx - radius * 0.24f, baseY - radius * 0.26f, cx - radius * 0.40f, wingTipY)
    crestPath.quadraticTo(cx - radius * 0.16f, baseY - radius * 0.14f, cx, centerTipY)
    crestPath.quadraticTo(cx + radius * 0.16f, baseY - radius * 0.14f, cx + radius * 0.40f, wingTipY)
    crestPath.quadraticTo(cx + radius * 0.24f, baseY - radius * 0.26f, cx, baseY - radius * 0.06f)
    crestPath.close()

    drawPath(
        path = crestPath,
        brush = Brush.verticalGradient(colors = listOf(accent, primary, secondary)),
        style = Fill
    )
    drawPath(
        path = crestPath,
        color = accent,
        style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round)
    )
    drawDiamondFacet(
        center = Offset(cx, baseY - radius * 0.12f),
        radius = 3.1.dp.toPx(),
        inner = accent,
        outer = secondary,
        path = crestPath
    )
}

/**
 * 4. Glacial Sovereign (#109):
 * Symmetrical crystalline frost shards radiating at 6 points + articulated
 * Arctic Frost Crown with translucent diamond core.
 */
internal fun DrawScope.drawGlacialSovereignOverlay(
    cx: Float,
    cy: Float,
    radius: Float,
    orbitPhase: Float,
    pulse: Float,
    primary: Color,
    secondary: Color,
    accent: Color,
    crystalPath: Path
) {
    // 6 crystal frost spires symmetrically arranged around bezel
    val rotShift = sin(orbitPhase * MYTHIC_TWO_PI) * 4f
    for (i in 0 until 6) {
        val deg = -90f + i * 60f + rotShift
        val rad = Math.toRadians(deg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val perpX = -sinA
        val perpY = cosA
        val isTop = i == 0
        val baseDist = radius - 0.8.dp.toPx()
        val tipDist = radius + (if (isTop) 10.5.dp.toPx() else 7.2.dp.toPx()) * (0.94f + 0.06f * pulse)
        val midDist = radius + 2.8.dp.toPx()
        val halfW = if (isTop) 4.2.dp.toPx() else 3.0.dp.toPx()

        crystalPath.reset()
        crystalPath.moveTo(cx + tipDist * cosA, cy + tipDist * sinA)
        crystalPath.lineTo(cx + midDist * cosA + perpX * halfW, cy + midDist * sinA + perpY * halfW)
        crystalPath.lineTo(cx + baseDist * cosA, cy + baseDist * sinA)
        crystalPath.lineTo(cx + midDist * cosA - perpX * halfW, cy + midDist * sinA - perpY * halfW)
        crystalPath.close()

        drawPath(
            path = crystalPath,
            brush = Brush.linearGradient(
                colors = listOf(primary.copy(alpha = 0.88f), secondary, accent),
                start = Offset(cx + baseDist * cosA, cy + baseDist * sinA),
                end = Offset(cx + tipDist * cosA, cy + tipDist * sinA)
            ),
            style = Fill
        )
        drawPath(
            path = crystalPath,
            color = accent.copy(alpha = 0.92f),
            style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round)
        )
    }

    // Flanking twin frosted ice wings along top crown
    for (side in listOf(-1f, 1f)) {
        val sx = cx + side * radius * 0.24f
        val sy = cy - radius * 0.96f
        drawDiamondFacet(
            center = Offset(sx, sy),
            radius = 2.6.dp.toPx(),
            inner = accent,
            outer = primary,
            path = crystalPath
        )
    }
}

/**
 * 5. Multi-Target Sovereign (#110):
 * Twin interlocking steel-sapphire shields at lower shoulders +
 * 5-star royal multi-target medallion crest at the crown.
 */
internal fun DrawScope.drawVarietyStrikerOverlay(
    cx: Float,
    cy: Float,
    radius: Float,
    pulse: Float,
    primary: Color,
    secondary: Color,
    accent: Color,
    shieldPath: Path
) {
    // Twin interlocking shoulder shields
    for (side in listOf(-1f, 1f)) {
        val scx = cx + side * radius * 0.78f
        val scy = cy + radius * 0.56f
        val sw = (radius * 0.22f).coerceAtLeast(5.dp.toPx())
        val sh = (radius * 0.27f).coerceAtLeast(6.dp.toPx())

        shieldPath.reset()
        shieldPath.moveTo(scx - sw, scy - sh * 0.6f)
        shieldPath.lineTo(scx, scy - sh)
        shieldPath.lineTo(scx + sw, scy - sh * 0.6f)
        shieldPath.lineTo(scx + sw * 0.85f, scy + sh * 0.25f)
        shieldPath.lineTo(scx, scy + sh)
        shieldPath.lineTo(scx - sw * 0.85f, scy + sh * 0.25f)
        shieldPath.close()

        drawPath(
            path = shieldPath,
            brush = Brush.verticalGradient(colors = listOf(primary, Color(0xFF0F172A))),
            style = Fill
        )
        drawPath(
            path = shieldPath,
            brush = Brush.linearGradient(
                colors = listOf(accent, secondary),
                start = Offset(scx - sw, scy - sh),
                end = Offset(scx + sw, scy + sh)
            ),
            style = Stroke(width = 1.3.dp.toPx(), join = StrokeJoin.Round)
        )
    }

    // 5 golden star-gems arranged along the upper royal arc (1..5 distinct targets)
    val arcDegs = listOf(-126f, -108f, -90f, -72f, -54f)
    arcDegs.forEachIndexed { idx, deg ->
        val rad = Math.toRadians(deg.toDouble())
        val dist = radius + (if (idx == 2) 5.5.dp.toPx() else 3.2.dp.toPx())
        val pt = Offset(cx + dist * cos(rad).toFloat(), cy + dist * sin(rad).toFloat())
        drawStarSpark(
            center = pt,
            radius = (if (idx == 2) 4.4f else 2.8f).dp.toPx() * (0.93f + 0.07f * pulse),
            color = if (idx == 2) secondary else accent,
            path = shieldPath
        )
    }
}

/**
 * 6. First Strike Apex (#111):
 * Jeweled golden crown crest fused with 4 precision sniper reticle crosshairs
 * and a pulsing ruby-amber laser apex jewel.
 */
internal fun DrawScope.drawFirstStrikeApexOverlay(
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
    // Rotating segmented outer tactical calibration ring
    val outerR = radius + 4.8.dp.toPx()
    val rot = orbitPhase * 360f * 0.2f
    for (seg in 0 until 4) {
        drawArc(
            color = primary.copy(alpha = 0.65f),
            startAngle = rot + seg * 90f + 12f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = Offset(cx - outerR, cy - outerR),
            size = Size(outerR * 2f, outerR * 2f),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // 4 inward precision sniper crosshair needles
    val reticleDegs = listOf(0f, 90f, 180f, 270f)
    val inDist = radius - 1.5.dp.toPx()
    val outDist = radius + 8.5.dp.toPx() * (0.94f + 0.06f * pulse)
    reticleDegs.forEach { deg ->
        val rad = Math.toRadians(deg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        drawLine(
            color = secondary.copy(alpha = 0.92f),
            start = Offset(cx + inDist * cosA, cy + inDist * sinA),
            end = Offset(cx + outDist * cosA, cy + outDist * sinA),
            strokeWidth = 2.0.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Royal golden sniper crown at top
    val baseY = cy - radius * 0.94f
    val peakY = cy - radius * (1.36f + 0.04f * pulse)
    val sideY = cy - radius * 1.18f
    workPath.reset()
    workPath.moveTo(cx - radius * 0.34f, baseY + radius * 0.04f)
    workPath.lineTo(cx - radius * 0.42f, sideY)
    workPath.lineTo(cx - radius * 0.16f, baseY - radius * 0.08f)
    workPath.lineTo(cx, peakY)
    workPath.lineTo(cx + radius * 0.16f, baseY - radius * 0.08f)
    workPath.lineTo(cx + radius * 0.42f, sideY)
    workPath.lineTo(cx + radius * 0.34f, baseY + radius * 0.04f)
    workPath.close()

    drawPath(
        path = workPath,
        brush = Brush.verticalGradient(colors = listOf(accent, primary)),
        style = Fill
    )
    drawPath(
        path = workPath,
        color = accent,
        style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round)
    )

    // Ruby target laser gem inside top crown apex
    drawDiamondFacet(
        center = Offset(cx, baseY - radius * 0.10f),
        radius = 3.2.dp.toPx() * (0.90f + 0.10f * pulse),
        inner = accent,
        outer = secondary,
        path = workPath
    )
}
