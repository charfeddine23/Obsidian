package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Draws the frozen hexagonal ice shield and sharp geometric frost crystals (Score 0-30).
 */
internal fun DrawScope.drawFrozenIceShield(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    time: Float,
    hexPath: Path
) {
    val shieldRadius = min(w, h) * 0.36f

    hexPath.reset()
    for (i in 0 until 6) {
        val angle = (i * 60f - 30f) * (PI.toFloat() / 180f)
        val x = cx + shieldRadius * cos(angle)
        val y = cy + shieldRadius * sin(angle)
        if (i == 0) hexPath.moveTo(x, y) else hexPath.lineTo(x, y)
    }
    hexPath.close()

    val shimmer = 0.82f + sin(time * 1f) * 0.14f

    drawPath(
        path = hexPath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f * shimmer),
                Color(0x33BAE6FD),
                Color(0x1A0284C7)
            ),
            start = Offset(cx - shieldRadius, cy - shieldRadius),
            end = Offset(cx + shieldRadius, cy + shieldRadius)
        )
    )

    drawPath(
        path = hexPath,
        color = Color.White.copy(alpha = 0.88f * shimmer),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    )

    drawLine(
        color = Color(0xCCBAE6FD),
        start = Offset(cx, cy - shieldRadius),
        end = Offset(cx, cy + shieldRadius),
        strokeWidth = 1.5.dp.toPx()
    )
    drawLine(
        color = Color(0xCCBAE6FD),
        start = Offset(cx - shieldRadius * 0.86f, cy - shieldRadius * 0.5f),
        end = Offset(cx + shieldRadius * 0.86f, cy + shieldRadius * 0.5f),
        strokeWidth = 1.5.dp.toPx()
    )
    drawLine(
        color = Color(0xCCBAE6FD),
        start = Offset(cx - shieldRadius * 0.86f, cy + shieldRadius * 0.5f),
        end = Offset(cx + shieldRadius * 0.86f, cy - shieldRadius * 0.5f),
        strokeWidth = 1.5.dp.toPx()
    )

    val starPoints = listOf(
        Offset(cx, cy),
        Offset(cx - shieldRadius * 0.45f, cy - shieldRadius * 0.25f),
        Offset(cx + shieldRadius * 0.45f, cy + shieldRadius * 0.25f),
        Offset(cx + shieldRadius * 0.45f, cy - shieldRadius * 0.25f),
        Offset(cx - shieldRadius * 0.45f, cy + shieldRadius * 0.25f)
    )

    for (pt in starPoints) {
        drawCircle(color = Color.White.copy(alpha = 0.95f), radius = 3.dp.toPx(), center = pt)
        drawCircle(color = Color(0x9938BDF8), radius = 6.dp.toPx(), center = pt)
    }
}

/**
 * Draws the cracking ice fracture lines and flaking ice dust particles (Score 31-60).
 */
internal fun DrawScope.drawCrackingIce(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    progress: Float,
    particles: List<FlameParticle>,
    time: Float,
    crackPath: Path
) {
    val crackAlpha = (1f - progress * 0.4f).coerceIn(0.2f, 1f)
    val maxLen = min(w, h) * 0.38f * progress

    val crackColor = Color.White.copy(alpha = crackAlpha)
    val branchColor = Color(0xFFBAE6FD).copy(alpha = crackAlpha * 0.85f)
    val strokeW = (2.2f * (1f + progress * 0.6f)).dp.toPx()

    val angles = listOf(45f, 135f, 220f, 310f, 85f, 275f)
    for ((idx, baseDeg) in angles.withIndex()) {
        val rad = baseDeg * (PI.toFloat() / 180f)
        val len = maxLen * (0.7f + (idx % 3) * 0.15f)

        var currX = cx
        var currY = cy
        val steps = 4
        val stepLen = len / steps

        crackPath.reset()
        crackPath.moveTo(currX, currY)
        for (s in 1..steps) {
            val jiggleAngle = rad + sin(s * 2.3f + idx) * 0.25f
            currX += stepLen * cos(jiggleAngle)
            currY += stepLen * sin(jiggleAngle)
            crackPath.lineTo(currX, currY)
        }

        drawPath(
            path = crackPath,
            color = if (idx % 2 == 0) crackColor else branchColor,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    val shardCount = (progress * 24).toInt()
    for (i in 0 until shardCount) {
        val p = particles[i]
        val pTime = (time * p.speedMult + p.phase) % (2f * PI.toFloat())
        val normT = pTime / (2f * PI.toFloat())

        val pDist = min(w, h) * 0.32f * (0.4f + normT * 0.7f)
        val pAngle = p.initialXRatio * 2f * PI.toFloat() + normT * 0.5f

        val px = cx + pDist * cos(pAngle)
        val py = cy + pDist * sin(pAngle) - normT * 20f

        val pAlpha = (1f - normT) * 0.8f
        drawCircle(
            color = Color.White.copy(alpha = pAlpha),
            radius = (1.5f + p.sizeRatio * 1.5f).dp.toPx(),
            center = Offset(px, py)
        )
    }
}

/**
 * Draws floating thermal embers and rising sparks (Score 61-3,000).
 */
internal fun DrawScope.drawRisingEmbers(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    colors: Triple<Color, Color, Color>,
    particles: List<FlameParticle>,
    time: Float,
    count: Int
) {
    val flameHeight = h * 0.65f
    val flameWidth = w * 0.45f

    for (i in 0 until count) {
        val p = particles[i]
        val pProgress = ((time * p.speedMult + p.phase) % (2f * PI.toFloat())) / (2f * PI.toFloat())

        val startY = cy + flameHeight * 0.32f
        val endY = cy - flameHeight * 0.68f
        val py = startY - pProgress * (startY - endY)

        val spread = flameWidth * 0.65f * (1f - pProgress * 0.35f)
        val px = cx + (p.initialXRatio - 0.5f) * spread + sin(pProgress * 2f * PI.toFloat() * 2f + p.phase) * 8f

        val pAlpha = (sin(pProgress * PI.toFloat())).coerceIn(0f, 1f) * 0.9f
        val emberColor = when (p.variant) {
            0 -> Color(0xFFFDE047).copy(alpha = pAlpha)
            1 -> Color(0xFFF43F5E).copy(alpha = pAlpha)
            else -> colors.first.copy(alpha = pAlpha)
        }

        val emberRadius = (1.6f + p.sizeRatio * 1.6f).dp.toPx()

        drawCircle(
            color = emberColor,
            radius = emberRadius,
            center = Offset(px, py)
        )
    }
}

/**
 * Draws the blazing supercharged inferno with intense rising glowing orange, gold and rose sparks (3,001 - 12,000).
 */
internal fun DrawScope.drawSuperchargedInferno(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    particles: List<FlameParticle>,
    time: Float
) {
    val flameHeight = h * 0.72f
    val flameWidth = w * 0.56f

    val outerPulse = 1f + sin(time * 3f) * 0.11f
    val infernoRadius = min(w, h) * 0.50f * outerPulse
    if (infernoRadius >= 1f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x55F59E0B),
                    Color(0x33F43F5E),
                    Color(0x117F1D1D),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = infernoRadius
            ),
            radius = infernoRadius,
            center = Offset(cx, cy)
        )
    }

    for (i in 0 until 52) {
        val p = particles[i]
        val pProgress = ((time * (p.speedMult + 1) + p.phase) % (2f * PI.toFloat())) / (2f * PI.toFloat())

        val startY = cy + flameHeight * 0.38f
        val endY = (cy - flameHeight * 0.72f).coerceAtLeast(h * 0.06f)
        val py = startY - pProgress * (startY - endY)

        val spread = flameWidth * 0.85f * (0.8f + pProgress * 0.5f)
        val px = cx + (p.initialXRatio - 0.5f) * spread + sin(pProgress * 2f * PI.toFloat() * 2f + p.phase) * 14f

        val pAlpha = (sin(pProgress * PI.toFloat())).coerceIn(0f, 1f)

        val sparkColor = when (p.variant) {
            0 -> Color(0xFFFB7185).copy(alpha = pAlpha)
            1 -> Color(0xFFFDE047).copy(alpha = pAlpha)
            2 -> Color(0xFFF97316).copy(alpha = pAlpha)
            else -> Color(0xFFFFFFFF).copy(alpha = pAlpha)
        }

        val sparkRadius = (1.9f + p.sizeRatio * 2.2f).dp.toPx()

        drawCircle(
            color = sparkColor.copy(alpha = pAlpha * 0.35f),
            radius = sparkRadius * 2.2f,
            center = Offset(px, py)
        )
        drawCircle(
            color = sparkColor,
            radius = sparkRadius,
            center = Offset(px, py)
        )
    }
}

/**
 * Draws the Supernova Overload (12,001 - 24,000) & Obsidian Black Plasma Max Power (24,001 - 30,000+)
 * with seamless endless shockwaves, electric arcs, and hyper-velocity plasma sparks.
 */
internal fun DrawScope.drawSupernovaOverload(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    particles: List<FlameParticle>,
    time: Float,
    arcPath: Path,
    isObsidian: Boolean
) {
    val flameHeight = h * 0.78f
    val flameWidth = w * 0.62f

    val shockwave1 = 1f + sin(time * 4f) * 0.14f
    val shockwave2 = 1f + cos(time * 3f) * 0.18f
    val shockR1 = min(w, h) * 0.54f * shockwave1
    val shockR2 = min(w, h) * 0.43f * shockwave2

    if (shockR1 >= 1f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isObsidian) {
                    listOf(
                        Color(0x66FFFFFF),
                        Color(0x55E879F9),
                        Color(0x4422D3EE),
                        Color(0x2205050A),
                        Color.Transparent
                    )
                } else {
                    listOf(
                        Color(0x66FFFFFF),
                        Color(0x55C084FC),
                        Color(0x33A855F7),
                        Color(0x153B0764),
                        Color.Transparent
                    )
                },
                center = Offset(cx, cy),
                radius = shockR1
            ),
            radius = shockR1,
            center = Offset(cx, cy)
        )
    }

    if (shockR2 >= 1f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x44E879F9),
                    Color(0x2222D3EE),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = shockR2
            ),
            radius = shockR2,
            center = Offset(cx, cy)
        )
    }

    // Electric plasma discharge arcs crackling seamlessly around perimeter
    val arcCount = if (isObsidian) 8 else 6
    for (idx in 0 until arcCount) {
        val deg = idx * (360f / arcCount) + 15f
        val baseAngle = deg * (PI.toFloat() / 180f) + sin(time * 3f + idx) * 0.16f
        val arcLen = min(w, h) * (0.34f + sin(time * 4f + idx * 2f) * 0.08f)
        var arcX = cx + min(w, h) * 0.15f * cos(baseAngle)
        var arcY = cy + min(w, h) * 0.15f * sin(baseAngle)

        arcPath.reset()
        arcPath.moveTo(arcX, arcY)
        for (step in 1..4) {
            val stepLen = arcLen / 4f
            val jitter = sin(time * 5f + idx * 3f + step) * 11f
            arcX += stepLen * cos(baseAngle) + jitter * -sin(baseAngle)
            arcY += stepLen * sin(baseAngle) + jitter * cos(baseAngle)
            arcPath.lineTo(arcX, arcY)
        }

        val arcColor = if (isObsidian) {
            when (idx % 3) {
                0 -> Color(0xFFFDE047).copy(alpha = 0.92f)
                1 -> Color(0xFFE879F9).copy(alpha = 0.90f)
                else -> Color(0xFF22D3EE).copy(alpha = 0.88f)
            }
        } else {
            if (idx % 2 == 0) Color.White.copy(alpha = 0.92f) else Color(0xFFE879F9).copy(alpha = 0.85f)
        }

        drawPath(
            path = arcPath,
            color = arcColor,
            style = Stroke(width = if (isObsidian) 2.dp.toPx() else 1.7.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Hyper-velocity plasma sparks
    for (i in 0 until 64) {
        val p = particles[i]
        val pProgress = ((time * (p.speedMult + 1) + p.phase) % (2f * PI.toFloat())) / (2f * PI.toFloat())

        val startY = cy + flameHeight * 0.42f
        val endY = (cy - flameHeight * 0.78f).coerceAtLeast(h * 0.05f)
        val py = startY - pProgress * (startY - endY)

        val spread = flameWidth * 0.92f * (0.7f + pProgress * 0.65f)
        val turbulence = sin(pProgress * 2f * PI.toFloat() * 2f + p.phase) * 16f
        val px = cx + (p.initialXRatio - 0.5f) * spread + turbulence

        val pAlpha = (sin(pProgress * PI.toFloat())).coerceIn(0f, 1f)

        val particleColor = if (isObsidian) {
            when (p.variant) {
                0 -> Color(0xFFFDE047).copy(alpha = pAlpha)
                1 -> Color(0xFFE879F9).copy(alpha = pAlpha)
                2 -> Color(0xFF22D3EE).copy(alpha = pAlpha)
                else -> Color(0xFFFFFFFF).copy(alpha = pAlpha)
            }
        } else {
            when (p.variant) {
                0 -> Color(0xFFFFFFFF).copy(alpha = pAlpha)
                1 -> Color(0xFFE879F9).copy(alpha = pAlpha)
                2 -> Color(0xFFC084FC).copy(alpha = pAlpha)
                else -> Color(0xFF22D3EE).copy(alpha = pAlpha)
            }
        }

        val particleRadius = (2.0f + p.sizeRatio * 2.6f).dp.toPx()

        drawCircle(
            color = particleColor.copy(alpha = pAlpha * 0.42f),
            radius = particleRadius * 2.4f,
            center = Offset(px, py)
        )
        drawCircle(
            color = particleColor,
            radius = particleRadius,
            center = Offset(px, py)
        )
    }
}
