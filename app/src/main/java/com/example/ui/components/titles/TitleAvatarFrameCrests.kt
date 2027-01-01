package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.profile.FrameLuxuryTier
import com.example.data.profile.FrameOrnamentStyle
import com.example.data.profile.TitleFrameCatalog
import com.example.data.profile.TitleFrameSpec
import com.example.data.profile.TitleItem
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.rememberEditorialProfilePalette

/**
 * Draws one articulated Demon/Bat wing extending smoothly from [side] (-1 = left, +1 = right).
 */
internal fun DrawScope.drawDemonicWing(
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
internal fun DrawScope.drawDemonicHornsCrown(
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
internal fun DrawScope.drawImperialCrownCrest(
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

internal fun DrawScope.drawDiamondGem(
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
    val palette = rememberEditorialProfilePalette(isDarkTheme)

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
