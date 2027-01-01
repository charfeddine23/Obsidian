package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.profile.TitleFrameCatalog
import com.example.data.profile.TitleItem
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlayfairDisplay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val TWO_PI = (2.0 * PI).toFloat()

/**
 * Draws 3 floating triquetra spear prongs + radiant imperial seal for 3 same-person strikes (#101).
 */
internal fun DrawScope.drawTripleStrikeSealOverlay(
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
internal fun DrawScope.drawQuadStrikeCrownOverlay(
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
internal fun DrawScope.drawPentaCrownCrestOverlay(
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
internal fun DrawScope.drawChokedCobraOverlay(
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
internal fun DrawScope.drawMaidensTormentorOverlay(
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
    val shimmerPhaseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "striker_crest_shimmer"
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
            .drawWithContent {
                drawContent()
                val p = shimmerPhaseState.value
                val borderBrush = Brush.linearGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.85f),
                        accent.copy(alpha = 0.95f),
                        secondary.copy(alpha = 0.85f),
                        primary.copy(alpha = 0.85f)
                    ),
                    start = Offset(p * 180f, 0f),
                    end = Offset(p * 180f + 160f, 44f)
                )
                val strokePx = 1.2.dp.toPx()
                val r = size.height / 2f
                drawRoundRect(
                    brush = borderBrush,
                    topLeft = Offset(strokePx / 2f, strokePx / 2f),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = strokePx)
                )
            }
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
            fontFamily = PlayfairDisplay,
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
