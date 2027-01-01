package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.StrikerDossierBackground
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans

@Composable
internal fun EditorialStatColumn(
    icon: ImageVector,
    value: String,
    label: String,
    palette: EditorialProfilePalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.inkSecondary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = value,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PlusJakartaSans,
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = PlusJakartaSans,
            color = palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Editorial arched portrait bust illustration matching the soft ivory-and-sage
 * aesthetic of the reference design without relying on unbundled stock photos.
 */
@Composable
internal fun EditorialPortraitArtwork(
    fullName: String,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    activeDynamicBackground: StrikerDossierBackground? = null
) {
    val initial = remember(fullName) {
        fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
    }
    val archFill = when {
        activeDynamicBackground != null -> activeDynamicBackground.palette.deepBase.copy(alpha = 0.78f)
        isDarkTheme -> Color(0xFF28352F)
        else -> Color(0xFFE7EDE9)
    }
    val archRing = when {
        activeDynamicBackground != null -> activeDynamicBackground.palette.accentGlow.copy(alpha = 0.75f)
        isDarkTheme -> Color(0x45FFFFFF)
        else -> Color(0x88FFFFFF)
    }
    val knitMain = if (isDarkTheme) Color(0xFFDFD7CC) else Color(0xFFEAE3D8)
    val knitShadow = if (isDarkTheme) Color(0xFFC5BCB0) else Color(0xFFD6CEC2)
    val skinTone = if (isDarkTheme) Color(0xFFDCC3B3) else Color(0xFFEBD6C8)
    val silhouetteHair = if (isDarkTheme) Color(0xFF161312) else Color(0xFF2F2825)
    val hairlineInk = when {
        activeDynamicBackground != null -> activeDynamicBackground.palette.accentGlow.copy(alpha = 0.45f)
        isDarkTheme -> Color(0x55FFFFFF)
        else -> Color(0x28181A1C)
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f

            // Soft Oval Portrait Halo Frame (matches the right card's sage oval portrait cut)
            val ovalPadX = w * 0.08f
            val ovalPadTop = h * 0.06f
            val ovalW = w - ovalPadX * 2f
            val ovalH = h * 0.90f
            drawOval(
                color = archFill,
                topLeft = Offset(ovalPadX, ovalPadTop),
                size = Size(ovalW, ovalH)
            )
            drawOval(
                color = archRing,
                topLeft = Offset(ovalPadX, ovalPadTop),
                size = Size(ovalW, ovalH),
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Minimalist Editorial Portrait Bust inside the soft oval
            val headCy = h * 0.42f
            val headR = w * 0.165f

            // Back hair volume
            drawCircle(
                color = silhouetteHair,
                radius = headR * 1.24f,
                center = Offset(cx, headCy - headR * 0.08f)
            )

            // Ribbed Knit Turtleneck Shoulders
            val shoulderPath = Path().apply {
                moveTo(cx - w * 0.34f, h * 0.98f)
                cubicTo(
                    cx - w * 0.30f, h * 0.71f,
                    cx - w * 0.16f, h * 0.65f,
                    cx, h * 0.65f
                )
                cubicTo(
                    cx + w * 0.16f, h * 0.65f,
                    cx + w * 0.30f, h * 0.71f,
                    cx + w * 0.34f, h * 0.98f
                )
                close()
            }
            drawPath(shoulderPath, color = knitMain)

            // Subtle vertical knit texture lines
            for (i in -3..3) {
                val xOff = cx + i * (w * 0.065f)
                drawLine(
                    color = knitShadow,
                    start = Offset(xOff, h * 0.71f),
                    end = Offset(xOff * 1.01f - cx * 0.01f, h * 0.96f),
                    strokeWidth = 1.2.dp.toPx()
                )
            }

            // Neck + High Turtleneck Collar
            drawRoundRect(
                color = skinTone,
                topLeft = Offset(cx - headR * 0.40f, headCy + headR * 0.65f),
                size = Size(headR * 0.80f, headR * 0.75f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = knitMain,
                topLeft = Offset(cx - headR * 0.56f, headCy + headR * 1.02f),
                size = Size(headR * 1.12f, headR * 0.78f),
                cornerRadius = CornerRadius(18f, 18f)
            )
            drawRoundRect(
                color = knitShadow,
                topLeft = Offset(cx - headR * 0.56f, headCy + headR * 1.02f),
                size = Size(headR * 1.12f, headR * 0.78f),
                cornerRadius = CornerRadius(18f, 18f),
                style = Stroke(width = 1.dp.toPx())
            )

            // Sculpted Head Oval
            drawOval(
                color = skinTone,
                topLeft = Offset(cx - headR * 0.86f, headCy - headR),
                size = Size(headR * 1.72f, headR * 2.02f)
            )

            // Editorial Hair Sweep over top forehead
            val hairSweep = Path().apply {
                moveTo(cx - headR * 0.96f, headCy - headR * 0.1f)
                cubicTo(
                    cx - headR * 0.98f, headCy - headR * 1.18f,
                    cx + headR * 0.98f, headCy - headR * 1.18f,
                    cx + headR * 0.96f, headCy - headR * 0.05f
                )
                cubicTo(
                    cx + headR * 0.55f, headCy - headR * 0.58f,
                    cx - headR * 0.28f, headCy - headR * 0.62f,
                    cx - headR * 0.96f, headCy - headR * 0.1f
                )
                close()
            }
            drawPath(hairSweep, color = silhouetteHair)

            // Fine geometric arc accent
            drawArc(
                color = hairlineInk,
                startAngle = 210f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Rect(
                    left = cx - headR * 1.48f,
                    top = headCy - headR * 1.48f,
                    right = cx + headR * 1.48f,
                    bottom = headCy + headR * 1.48f
                ).topLeft,
                size = Size(headR * 2.96f, headR * 2.96f),
                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Subtle monogram water-stamp at upper corner of oval frame
        Text(
            text = initial,
            fontSize = 11.sp,
            fontFamily = PlayfairDisplay,
            fontWeight = FontWeight.Bold,
            color = if (isDarkTheme) Color(0x66FFFFFF) else Color(0x44181A1C),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 18.dp, end = 22.dp)
        )
    }
}
