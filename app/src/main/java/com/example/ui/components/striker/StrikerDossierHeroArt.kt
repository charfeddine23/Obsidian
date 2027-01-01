package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawPregnantMakerNebula(
    slowPhase: Float,
    pulsePhase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val angle = slowPhase * 2f * PI.toFloat()

    // Sweeping imperial magenta & champagne aurora ribbons
    for (i in 0..2) {
        val rx = w * (0.20f + i * 0.30f) + cos(angle + i * 2.1f) * w * 0.12f
        val ry = h * (0.34f + (i % 2) * 0.32f) + sin(angle + i * 1.5f) * h * 0.12f
        val color = when (i) {
            0 -> pal.highlight
            1 -> pal.accentGlow
            else -> Color(0xFFEC4899)
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.38f), Color.Transparent),
                center = Offset(rx, ry),
                radius = w * 0.44f
            ),
            radius = w * 0.44f,
            center = Offset(rx, ry)
        )
    }

    // Silk ribbon wave
    val ribbon = Path()
    for (i in 0..32) {
        val t = i / 32f
        val x = t * w
        val y = h * 0.50f + sin(t * 2.5f * PI + angle).toFloat() * h * 0.18f
        if (i == 0) ribbon.moveTo(x, y) else ribbon.lineTo(x, y)
    }
    drawPath(
        path = ribbon,
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, pal.accentGlow.copy(alpha = 0.55f), pal.highlight.copy(alpha = 0.65f), Color.Transparent)
        ),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
    )

    // Radiant starlight & bokeh orbs
    for (i in 0..17) {
        val sp = (slowPhase + i * 0.055f) % 1f
        val bx = w * ((i * 31 + 13) % 96 / 100f) + sin(angle + i) * 8f
        val by = h * (1f - sp)
        val tw = (0.3f + 0.7f * kotlin.math.abs(sin(pulsePhase * 2f * PI + i))).toFloat()
        val r = (1.8f + (i % 4) * 1.1f).dp.toPx()
        val starColor = if (i % 2 == 0) pal.accentGlow else Color.White
        drawCircle(color = starColor.copy(alpha = tw * 0.85f), radius = r, center = Offset(bx, by))
    }
}

internal fun DrawScope.drawCompleteLegendPrism(
    slowPhase: Float,
    pulsePhase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.50f
    val angle = slowPhase * 2f * PI.toFloat()

    // Sovereign golden core sunburst
    val haloPulse = 0.28f + 0.16f * sin(pulsePhase * 2f * PI).toFloat()
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pal.accentGlow.copy(alpha = haloPulse), pal.highlight.copy(alpha = haloPulse * 0.55f), Color.Transparent),
            center = Offset(cx, cy),
            radius = w * 0.56f
        ),
        radius = w * 0.56f,
        center = Offset(cx, cy)
    )

    // Rotating golden crown rays
    val rayCount = 12
    for (i in 0 until rayCount) {
        val theta = angle * 0.35f + (i.toFloat() / rayCount) * 2f * PI.toFloat()
        val endX = cx + cos(theta) * w * 0.62f
        val endY = cy + sin(theta) * w * 0.62f
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(pal.accentGlow.copy(alpha = 0.42f), Color.Transparent),
                start = Offset(cx, cy),
                end = Offset(endX, endY)
            ),
            start = Offset(cx, cy),
            end = Offset(endX, endY),
            strokeWidth = (if (i % 2 == 0) 2.4f else 1.2f).dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Layered rotating diamond prism facets
    listOf(0.24f to 1.0f, 0.36f to -0.65f).forEachIndexed { idx, (frac, speed) ->
        val r = h * frac
        rotate(degrees = slowPhase * 360f * 0.18f * speed + idx * 45f, pivot = Offset(cx, cy)) {
            val diamond = Path().apply {
                moveTo(cx, cy - r * 1.15f)
                lineTo(cx + r * 1.15f, cy)
                lineTo(cx, cy + r * 1.15f)
                lineTo(cx - r * 1.15f, cy)
                close()
            }
            drawPath(
                path = diamond,
                color = if (idx == 0) pal.accentGlow.copy(alpha = 0.55f) else pal.highlight.copy(alpha = 0.42f),
                style = Stroke(width = if (idx == 0) 2.2.dp.toPx() else 1.4.dp.toPx())
            )
        }
    }

    // Sovereign shimmer dust
    for (i in 0..19) {
        val p = (slowPhase + i * 0.05f) % 1f
        val sx = w * ((i * 37 + 11) % 94 / 100f) + cos(angle + i) * 6f
        val sy = h * (1f - p)
        val tw = (0.3f + 0.7f * kotlin.math.abs(sin(pulsePhase * 2f * PI + i * 0.8f))).toFloat()
        val c = if (i % 3 == 0) Color.White else pal.accentGlow
        drawCircle(color = c.copy(alpha = tw * 0.9f), radius = (1.5f + (i % 3) * 0.9f).dp.toPx(), center = Offset(sx, sy))
    }
}

internal fun DrawScope.drawNetworkHubConstellation(
    slowPhase: Float,
    pulsePhase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.52f
    val angle = slowPhase * 2f * PI.toFloat()

    // Orbital constellation nodes anchored around the central hub
    val nodes = listOf(
        Offset(w * 0.14f + sin(angle) * 8f, h * 0.24f + cos(angle * 0.9f) * 6f),
        Offset(w * 0.34f + cos(angle * 1.1f) * 6f, h * 0.78f + sin(angle) * 6f),
        Offset(w * 0.78f + sin(angle * 0.8f) * 8f, h * 0.22f - cos(angle) * 6f),
        Offset(w * 0.88f - cos(angle) * 7f, h * 0.74f + sin(angle * 1.2f) * 5f),
        Offset(w * 0.16f + cos(angle * 0.7f) * 6f, h * 0.68f - sin(angle) * 5f),
        Offset(w * 0.62f + sin(angle) * 6f, h * 0.18f + cos(angle) * 5f)
    )
    val hub = Offset(cx, cy)

    // Soft central violet nebula glow
    val hubGlow = 0.22f + 0.14f * sin(pulsePhase * 2f * PI).toFloat()
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pal.highlight.copy(alpha = hubGlow), pal.accentGlow.copy(alpha = hubGlow * 0.35f), Color.Transparent),
            center = hub,
            radius = w * 0.44f
        ),
        radius = w * 0.44f,
        center = hub
    )

    // Mesh edges between peers
    val peerPairs = listOf(0 to 4, 0 to 5, 2 to 5, 2 to 3, 1 to 4, 1 to 3)
    peerPairs.forEach { (a, b) ->
        drawLine(
            color = pal.accentGlow.copy(alpha = 0.18f),
            start = nodes[a],
            end = nodes[b],
            strokeWidth = 1.dp.toPx()
        )
    }

    // Active hub spokes + traveling signal packets
    nodes.forEachIndexed { idx, pt ->
        drawLine(
            color = pal.accentGlow.copy(alpha = 0.34f),
            start = hub,
            end = pt,
            strokeWidth = 1.6.dp.toPx()
        )
        val packetT = (slowPhase + idx * 0.16f) % 1f
        val px = hub.x + (pt.x - hub.x) * packetT
        val py = hub.y + (pt.y - hub.y) * packetT
        drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 2.6.dp.toPx(), center = Offset(px, py))

        // Peer node ring
        drawCircle(color = pal.highlight.copy(alpha = 0.42f), radius = 7.dp.toPx(), center = pt)
        drawCircle(color = pal.accentGlow, radius = 3.2.dp.toPx(), center = pt)
    }

    // Pulsing concentric signal wave around the central hub
    val waveR = w * (0.06f + pulsePhase * 0.28f)
    drawCircle(
        color = pal.accentGlow.copy(alpha = (1f - pulsePhase) * 0.45f),
        radius = waveR,
        center = hub,
        style = Stroke(width = 1.8.dp.toPx())
    )
    drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 4.5.dp.toPx(), center = hub)
}

internal fun DrawScope.drawSwapPartnerMirrorArcs(
    slowPhase: Float,
    pulsePhase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.52f
    val phase = slowPhase * 2f * PI.toFloat()

    // Dual opposing ambient aura pools (cyan left, magenta right)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pal.highlight.copy(alpha = 0.30f), Color.Transparent),
            center = Offset(w * 0.26f, cy),
            radius = w * 0.42f
        ),
        radius = w * 0.42f,
        center = Offset(w * 0.26f, cy)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pal.accentGlow.copy(alpha = 0.28f), Color.Transparent),
            center = Offset(w * 0.74f, cy),
            radius = w * 0.42f
        ),
        radius = w * 0.42f,
        center = Offset(w * 0.74f, cy)
    )

    // Counter-rotating opposing vortex arcs
    for (ring in 0..2) {
        val r = h * (0.28f + ring * 0.14f)
        val spin = slowPhase * 360f * (if (ring % 2 == 0) 1f else -1f)
        drawArc(
            color = pal.highlight.copy(alpha = 0.56f - ring * 0.12f),
            startAngle = spin + ring * 40f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = pal.accentGlow.copy(alpha = 0.56f - ring * 0.12f),
            startAngle = spin + 180f + ring * 40f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Symmetrical swapping light beads orbiting along infinity curve
    val dx = w * 0.28f
    val dy = h * 0.24f
    val ax = cx + sin(phase) * dx
    val ay = cy + sin(phase * 2f) * dy
    val bx = cx - sin(phase) * dx
    val by = cy - sin(phase * 2f) * dy
    val beadGlow = 7.dp.toPx() + 2.5.dp.toPx() * sin(pulsePhase * 2f * PI).toFloat()
    drawCircle(color = pal.highlight.copy(alpha = 0.35f), radius = beadGlow * 1.9f, center = Offset(ax, ay))
    drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = Offset(ax, ay))
    drawCircle(color = pal.accentGlow.copy(alpha = 0.35f), radius = beadGlow * 1.9f, center = Offset(bx, by))
    drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = Offset(bx, by))
}
