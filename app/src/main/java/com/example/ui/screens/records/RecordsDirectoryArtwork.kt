package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.StrikerDossierBackground
import com.example.ui.components.StrikerStatus
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.rememberEditorialProfilePalette

@Composable
internal fun EditorialContactAvatar(
    fullName: String,
    status: StrikerStatus,
    cardBackground: Color,
    isDarkTheme: Boolean,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    luxuryBackground: StrikerDossierBackground? = null
) {
    val dossier = rememberEditorialProfilePalette(isDarkTheme)
    val initial = remember(fullName) {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        when {
            parts.size >= 2 -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
            parts.size == 1 -> parts.first().first().uppercaseChar().toString()
            else -> "S"
        }
    }
    val dotColor = when (status) {
        StrikerStatus.ACTIVE -> dossier.verifiedEmerald
        StrikerStatus.STAND_BY -> dossier.amberAccent
        StrikerStatus.RETIRED -> dossier.crimsonAccent
    }
    val pal = luxuryBackground?.palette

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    if (pal != null) {
                        Brush.radialGradient(listOf(pal.midTone, pal.deepBase))
                    } else {
                        Brush.radialGradient(listOf(dossier.sageHeroTop, dossier.sageHeroTop))
                    }
                )
                .border(
                    width = if (pal != null) 1.6.dp else 1.dp,
                    brush = if (pal != null) {
                        Brush.linearGradient(listOf(pal.accentGlow, pal.borderColor, pal.highlight))
                    } else {
                        Brush.linearGradient(listOf(dossier.cardBorder, dossier.cardBorder))
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                fontSize = (size.value * 0.35f).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlayfairDisplay,
                color = pal?.accentGlow ?: dossier.sagePillText
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(11.dp)
                .clip(CircleShape)
                .background(cardBackground)
                .padding(1.8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
    }
}

/**
 * Empty state artwork matching the leftmost screen of the Contacts mockup:
 * bright royal-cobalt circle, message bubble card with dots & curved arrow, and minimalist standing character.
 */
@Composable
internal fun EditorialEmptyDirectoryArtwork(
    cobaltColor: Color,
    cardColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(width = 190.dp, height = 166.dp)) {
        val w = size.width
        val h = size.height
        val circleR = w * 0.34f
        val circleCenter = Offset(w * 0.44f, h * 0.56f)

        // Subtle back card
        drawRoundRect(
            color = cardColor,
            topLeft = Offset(w * 0.24f, h * 0.08f),
            size = Size(w * 0.62f, h * 0.72f),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(w * 0.24f, h * 0.08f),
            size = Size(w * 0.62f, h * 0.72f),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )

        // Three top dots inside back card
        val dotY = h * 0.145f
        for (i in 0..2) {
            drawCircle(
                color = Color(0xFF56657D),
                radius = 2.4.dp.toPx(),
                center = Offset(w * 0.33f + i * 9.dp.toPx(), dotY)
            )
        }

        // Signature royal-cobalt studio circle
        drawCircle(
            color = cobaltColor,
            radius = circleR,
            center = circleCenter
        )

        // Floating message card overlapping right side
        drawRoundRect(
            color = cardColor,
            topLeft = Offset(w * 0.48f, h * 0.20f),
            size = Size(w * 0.46f, h * 0.26f),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
        )
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(w * 0.48f, h * 0.20f),
            size = Size(w * 0.46f, h * 0.26f),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )

        // Small minimalist standing character in mustard sweater & dark trousers
        val personX = w * 0.39f
        val headY = h * 0.29f
        drawCircle(
            color = Color(0xFF172029),
            radius = 7.dp.toPx(),
            center = Offset(personX, headY)
        )
        // Champagne-gold torso
        val torso = Path().apply {
            moveTo(personX - 11.dp.toPx(), h * 0.36f)
            lineTo(personX + 12.dp.toPx(), h * 0.36f)
            lineTo(personX + 9.dp.toPx(), h * 0.56f)
            lineTo(personX - 10.dp.toPx(), h * 0.56f)
            close()
        }
        drawPath(torso, color = Color(0xFFE8B86B))
        // Trousers / legs
        drawLine(
            color = Color(0xFF1A232C),
            start = Offset(personX - 5.dp.toPx(), h * 0.55f),
            end = Offset(personX - 8.dp.toPx(), h * 0.85f),
            strokeWidth = 6.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF1A232C),
            start = Offset(personX + 4.dp.toPx(), h * 0.55f),
            end = Offset(personX + 10.dp.toPx(), h * 0.85f),
            strokeWidth = 6.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Ground rule line
        drawLine(
            color = borderColor,
            start = Offset(w * 0.14f, h * 0.89f),
            end = Offset(w * 0.86f, h * 0.89f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Curved arrow accent from floating card
        val arrowPath = Path().apply {
            moveTo(w * 0.65f, h * 0.35f)
            quadraticTo(w * 0.68f, h * 0.48f, w * 0.57f, h * 0.51f)
        }
        drawPath(
            path = arrowPath,
            color = Color(0xFF1E2832),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
