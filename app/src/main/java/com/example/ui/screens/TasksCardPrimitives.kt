package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.profile.SkipKeyType
import com.example.data.roadmap.TaskItem
import com.example.data.roadmap.TaskPeriod
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette

/**
 * Custom key icon drawn cleanly with Canvas so WOODEN, BRONZE, and SILVER keys
 * have unmistakably distinct silhouettes & metallic/wood accents matching their type.
 */
@Composable
fun SkipKeyShapeIcon(
    keyType: SkipKeyType,
    enabled: Boolean,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    modifier: Modifier = Modifier
) {
    val primaryColor = if (!enabled) {
        Color(0xFF94A3B8)
    } else when (keyType) {
        SkipKeyType.WOODEN -> if (isDarkTheme) Color(0xFFD97706) else Color(0xFF92400E)
        SkipKeyType.BRONZE -> if (isDarkTheme) Color(0xFFF59E0B) else Color(0xFFB45309)
        SkipKeyType.SILVER -> if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF475569)
    }
    val highlightColor = if (!enabled) {
        Color(0xFFCBD5E1)
    } else when (keyType) {
        SkipKeyType.WOODEN -> if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFD97706)
        SkipKeyType.BRONZE -> if (isDarkTheme) Color(0xFFFDE68A) else Color(0xFFF59E0B)
        SkipKeyType.SILVER -> if (isDarkTheme) Color.White else Color(0xFF94A3B8)
    }

    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val strokeThin = 1.3.dp.toPx()

        when (keyType) {
            SkipKeyType.WOODEN -> {
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(w * 0.05f, h * 0.24f),
                    size = Size(w * 0.34f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.12f, h * 0.18f),
                    style = Stroke(width = strokeThin * 1.35f)
                )
                drawLine(
                    color = highlightColor,
                    start = Offset(w * 0.14f, h * 0.44f),
                    end = Offset(w * 0.30f, h * 0.44f),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = primaryColor,
                    start = Offset(w * 0.39f, h * 0.50f),
                    end = Offset(w * 0.93f, h * 0.50f),
                    strokeWidth = strokeThin * 1.4f,
                    cap = StrokeCap.Round
                )
                drawRect(
                    color = primaryColor,
                    topLeft = Offset(w * 0.64f, h * 0.50f),
                    size = Size(w * 0.11f, h * 0.24f)
                )
                drawRect(
                    color = highlightColor,
                    topLeft = Offset(w * 0.81f, h * 0.50f),
                    size = Size(w * 0.11f, h * 0.28f)
                )
            }

            SkipKeyType.BRONZE -> {
                val diamond = Path().apply {
                    moveTo(w * 0.23f, h * 0.18f)
                    lineTo(w * 0.40f, h * 0.50f)
                    lineTo(w * 0.23f, h * 0.82f)
                    lineTo(w * 0.06f, h * 0.50f)
                    close()
                }
                drawPath(
                    path = diamond,
                    color = primaryColor,
                    style = Stroke(width = strokeThin * 1.25f, join = StrokeJoin.Round)
                )
                drawCircle(
                    color = highlightColor,
                    radius = w * 0.06f,
                    center = Offset(w * 0.23f, h * 0.50f)
                )
                drawLine(
                    color = highlightColor,
                    start = Offset(w * 0.48f, h * 0.38f),
                    end = Offset(w * 0.48f, h * 0.62f),
                    strokeWidth = strokeThin,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = primaryColor,
                    start = Offset(w * 0.40f, h * 0.50f),
                    end = Offset(w * 0.94f, h * 0.50f),
                    strokeWidth = strokeThin * 1.2f,
                    cap = StrokeCap.Round
                )
                val bitPath = Path().apply {
                    moveTo(w * 0.62f, h * 0.50f)
                    lineTo(w * 0.62f, h * 0.78f)
                    lineTo(w * 0.72f, h * 0.78f)
                    lineTo(w * 0.72f, h * 0.65f)
                    lineTo(w * 0.82f, h * 0.65f)
                    lineTo(w * 0.82f, h * 0.80f)
                    lineTo(w * 0.92f, h * 0.80f)
                    lineTo(w * 0.92f, h * 0.50f)
                }
                drawPath(
                    path = bitPath,
                    color = primaryColor,
                    style = Stroke(width = strokeThin, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            SkipKeyType.SILVER -> {
                val hex = Path().apply {
                    moveTo(w * 0.14f, h * 0.22f)
                    lineTo(w * 0.31f, h * 0.22f)
                    lineTo(w * 0.40f, h * 0.50f)
                    lineTo(w * 0.31f, h * 0.78f)
                    lineTo(w * 0.14f, h * 0.78f)
                    lineTo(w * 0.05f, h * 0.50f)
                    close()
                }
                drawPath(
                    path = hex,
                    color = primaryColor,
                    style = Stroke(width = strokeThin * 1.25f, join = StrokeJoin.Round)
                )
                drawLine(
                    color = highlightColor,
                    start = Offset(w * 0.17f, h * 0.38f),
                    end = Offset(w * 0.28f, h * 0.38f),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = highlightColor,
                    start = Offset(w * 0.46f, h * 0.35f),
                    end = Offset(w * 0.46f, h * 0.65f),
                    strokeWidth = 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = primaryColor,
                    start = Offset(w * 0.40f, h * 0.50f),
                    end = Offset(w * 0.95f, h * 0.50f),
                    strokeWidth = strokeThin * 1.15f,
                    cap = StrokeCap.Round
                )
                listOf(0.60f to 0.70f, 0.75f to 0.80f, 0.90f to 0.74f).forEachIndexed { idx, (tx, ty) ->
                    drawLine(
                        color = if (idx == 1) highlightColor else primaryColor,
                        start = Offset(w * tx, h * 0.50f),
                        end = Offset(w * tx, h * ty),
                        strokeWidth = strokeThin * 1.1f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

/**
 * Slim, luxury glass summary bar replacing heavy stat boxes.
 */
@Composable
internal fun TasksCycleOverviewBanner(
    period: TaskPeriod,
    tasks: List<TaskItem>,
    nowMillis: Long,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    cyanAccent: Color,
    mintAccent: Color,
    amberAccent: Color
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val readyCount = tasks.count { it.isReadyToClaim }
    val lockedCount = tasks.count { it.isLocked(nowMillis) }
    val activeCount = (tasks.size - readyCount - lockedCount).coerceAtLeast(0)
    val mutedColor = palette.inkMuted

    val shortCadence = when (period) {
        TaskPeriod.DAILY -> when {
            isAr -> "تتجدد يومياً 12:00 ص"
            isFr -> "Cycle 24h • Minuit"
            else -> "Resets 12:00 AM"
        }
        TaskPeriod.WEEKLY -> when {
            isAr -> "تتجدد كل أحد"
            isFr -> "Dimanche 00h00"
            else -> "Resets Sunday"
        }
        TaskPeriod.MONTHLY -> when {
            isAr -> "1 من كل شهر"
            isFr -> "1er du mois"
            else -> "1st of month"
        }
        else -> ""
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.cardBackground)
            .border(
                width = 1.dp,
                color = if (readyCount > 0) palette.verifiedEmerald.copy(alpha = 0.55f) else palette.cardBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (readyCount > 0) {
                CycleDotMetric(
                    dotColor = palette.verifiedEmerald,
                    text = if (isAr) "$readyCount جاهزة" else if (isFr) "$readyCount prêtes" else "$readyCount ready"
                )
            }
            CycleDotMetric(
                dotColor = palette.sagePillText,
                text = if (isAr) "$activeCount نشطة" else if (isFr) "$activeCount actives" else "$activeCount active"
            )
            if (lockedCount > 0) {
                CycleDotMetric(
                    dotColor = palette.amberAccent,
                    text = if (isAr) "$lockedCount مقفلة" else if (isFr) "$lockedCount en attente" else "$lockedCount queued"
                )
            }
        }

        if (shortCadence.isNotEmpty()) {
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = mutedColor,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = shortCadence,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = PlusJakartaSans,
                    color = mutedColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CycleDotMetric(
    dotColor: Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PlusJakartaSans,
            color = dotColor,
            maxLines = 1
        )
    }
}

@Composable
fun PeriodFilterChip(
    label: String,
    isSelected: Boolean,
    hasReadyTask: Boolean = false,
    accentColor: Color = Color(0xFF10B981),
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val bgColor = if (isSelected) palette.ctaBackground else Color.Transparent
    val textColor = if (isSelected) palette.ctaContent else palette.inkSecondary

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (hasReadyTask) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(palette.verifiedEmerald)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FilterChipTiny(
    label: String,
    selected: Boolean,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onClick: () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val bgColor = if (selected) palette.ctaBackground else palette.softSurface
    val borderColor = if (selected) palette.ctaBackground else palette.cardBorder
    val textColor = if (selected) palette.ctaContent else palette.inkSecondary

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1
        )
    }
}
