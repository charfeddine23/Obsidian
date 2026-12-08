package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.profile.SkipKeyType
import com.example.data.roadmap.TaskItem
import com.example.data.roadmap.TaskPeriod
import com.example.data.roadmap.TaskPools
import com.example.data.roadmap.TaskStatus
import com.example.ui.components.ElectricMint
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassOutlinedButton
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayGlassSurface
import com.example.ui.theme.DayGlassSurfaceElevated
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.DayTextSecondary
import com.example.ui.theme.DayTextTertiary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans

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
    val readyCount = tasks.count { it.isReadyToClaim }
    val lockedCount = tasks.count { it.isLocked(nowMillis) }
    val activeCount = (tasks.size - readyCount - lockedCount).coerceAtLeast(0)
    val mutedColor = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary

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

    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = if (readyCount > 0) mintAccent else cyanAccent,
                        isDarkTheme = isDarkTheme,
                        cornerRadiusOverrideDp = 14.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDarkTheme) Color(0x880B1324) else Color(0xEBFFFFFF))
                        .border(
                            width = 0.9.dp,
                            color = if (readyCount > 0) mintAccent.copy(alpha = 0.55f) else if (isDarkTheme) Color(0x2838BDF8) else Color(0xFFD6E2F0),
                            shape = RoundedCornerShape(14.dp)
                        )
                }
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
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
                    dotColor = mintAccent,
                    text = if (isAr) "$readyCount جاهزة" else if (isFr) "$readyCount prêtes" else "$readyCount ready"
                )
            }
            CycleDotMetric(
                dotColor = cyanAccent,
                text = if (isAr) "$activeCount نشطة" else if (isFr) "$activeCount actives" else "$activeCount active"
            )
            if (lockedCount > 0) {
                CycleDotMetric(
                    dotColor = amberAccent,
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

/**
 * Refined, uncluttered, luxurious Task Card:
 * - Minimal quiet meta header (Task Code + Dot/Tier + Can't-Skip when applicable + Glowing XP pill)
 * - Clean frosted emblem + crisp title/subtitle
 * - Smooth gradient progress bar
 * - Clean contextual footer only when actionable
 */
@Composable
fun TaskItemCard(
    task: TaskItem,
    nowMillis: Long = System.currentTimeMillis(),
    currentLang: String = "ar",
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    availableKeysForType: Int,
    modifier: Modifier = Modifier,
    onClaimReward: () -> Unit = {},
    onSkipWithKey: () -> Unit
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val isLocked = task.isLocked(nowMillis)
    val isReady = task.status == TaskStatus.READY_TO_CLAIM

    val cyanAccent = if (isDarkTheme) NeonCyan else DayCyan
    val emeraldAccent = if (isDarkTheme) NeonEmerald else DayEmerald
    val mintAccent = if (isDarkTheme) ElectricMint else DayEmerald
    val amberAccent = if (isDarkTheme) NeonAmber else DayOrange
    val violetAccent = if (isDarkTheme) NeonViolet else DayPurple
    val titleColor = if (isDarkTheme) Color.White else DayTextPrimary
    val descColor = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary
    val mutedColor = if (isDarkTheme) Color(0xFF64748B) else DayTextTertiary

    val stateAccent = when {
        isReady -> mintAccent
        task.isCompleted -> emeraldAccent
        isLocked -> amberAccent
        else -> cyanAccent
    }
    val animatedProgress by animateFloatAsState(
        targetValue = when {
            isReady || task.isCompleted -> 1f
            isLocked -> 0f
            else -> task.progressFraction
        }.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "task_progress_${task.id}"
    )

    val cardShape = RoundedCornerShape(22.dp)
    val cardBg = if (isDarkTheme) Color(0xB80C1426) else Color(0xF5FFFFFF)
    val cardBorder = when {
        isReady -> Brush.linearGradient(listOf(mintAccent.copy(alpha = 0.9f), cyanAccent.copy(alpha = 0.7f)))
        isLocked -> Brush.linearGradient(listOf(amberAccent.copy(alpha = 0.45f), amberAccent.copy(alpha = 0.18f)))
        isDarkTheme -> Brush.linearGradient(listOf(Color(0x3638BDF8), Color(0x1494A3B8)))
        else -> Brush.linearGradient(listOf(Color(0x550284C7), Color(0x33CBD5E1)))
    }

    val useCustomGlassCard = LocalLiquidGlassConfig.current.customGlassEnabled
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (useCustomGlassCard) {
                    Modifier.liquidGlassSurface(
                        accentColor = stateAccent,
                        isDarkTheme = isDarkTheme,
                        cornerRadiusOverrideDp = 22.dp
                    )
                } else {
                    Modifier
                        .clip(cardShape)
                        .background(cardBg)
                        .drawBehind {
                            if (isReady || isDarkTheme) {
                                val r = size.width * 0.65f
                                if (size.minDimension >= 2f && r >= 1f) {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                stateAccent.copy(alpha = if (isReady) 0.14f else 0.07f),
                                                Color.Transparent
                                            ),
                                            center = Offset(size.width * 0.88f, 0f),
                                            radius = r
                                        ),
                                        center = Offset(size.width * 0.88f, 0f),
                                        radius = r
                                    )
                                }
                            }
                            drawLine(
                                color = if (isDarkTheme) Color(0x28FFFFFF) else Color(0xCCFFFFFF),
                                start = Offset(24.dp.toPx(), 1.dp.toPx()),
                                end = Offset(size.width - 24.dp.toPx(), 1.dp.toPx()),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                        .border(width = if (isReady) 1.4.dp else 1.dp, brush = cardBorder, shape = cardShape)
                }
            )
            .testTag("task_card_${task.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Quiet Top Meta Strip: Code + Tier dot + optional can't-skip + XP pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(cyanAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                            .padding(horizontal = 7.dp, vertical = 2.5.dp)
                            .testTag("task_id_badge_${task.id}")
                    ) {
                        Text(
                            text = task.taskCode,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = PlusJakartaSans,
                            color = cyanAccent
                        )
                    }

                    val (tierLabel, tierColor) = when (task.difficultyTier) {
                        1 -> (if (isAr) "سهل" else if (isFr) "Facile" else "Easy") to cyanAccent
                        2 -> (if (isAr) "متوسط" else if (isFr) "Moyen" else "Medium") to amberAccent
                        3 -> (if (isAr) "متقدم" else if (isFr) "Difficile" else "Hard") to if (isDarkTheme) Color(0xFFF97316) else Color(0xFFC2410C)
                        else -> (if (isAr) "نخبوي" else if (isFr) "Élite" else "Elite") to violetAccent
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(tierColor)
                        )
                        Text(
                            text = tierLabel,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tierColor,
                            maxLines = 1
                        )
                    }

                    if (!task.canBeSkipped) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(amberAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("task_cant_skip_badge_${task.id}")
                        ) {
                            Text(
                                text = "can't skip",
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                color = amberAccent,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            (if (isReady) mintAccent else emeraldAccent).copy(alpha = if (isDarkTheme) 0.16f else 0.11f)
                        )
                        .border(
                            0.9.dp,
                            (if (isReady) mintAccent else emeraldAccent).copy(alpha = 0.65f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 9.dp, vertical = 3.5.dp)
                ) {
                    Text(
                        text = "+${task.xpBounty} XP",
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        fontFamily = PlusJakartaSans,
                        color = if (isReady) mintAccent else emeraldAccent,
                        maxLines = 1
                    )
                }
            }

            // 2. Hero Content Row: Minimalist Frosted Emblem + Clear Title & Subtitle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(stateAccent.copy(alpha = if (isDarkTheme) 0.15f else 0.11f))
                        .border(1.dp, stateAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isReady -> Icons.Default.AutoAwesome
                            task.isCompleted -> Icons.Default.CheckCircle
                            isLocked -> Icons.Default.Lock
                            else -> Icons.Default.Bolt
                        },
                        contentDescription = null,
                        tint = stateAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = task.getLocalizedTitle(currentLang),
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        color = if (isLocked) descColor else titleColor
                    )
                    Text(
                        text = task.getLocalizedDescription(currentLang),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = descColor
                    )
                }
            }

            // 3. Clean Linear Progress Track + Tabular Counter
            if (!isLocked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(if (isDarkTheme) Color(0x331E293B) else DayGlassSurfaceElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(stateAccent.copy(alpha = 0.78f), stateAccent)
                                    )
                                )
                        )
                    }
                    Text(
                        text = "${task.currentCount} / ${task.targetCount}",
                        fontSize = 11.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = if (isReady) mintAccent else if (isDarkTheme) Color(0xFFCBD5E1) else DayTextSecondary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if ((task.period == TaskPeriod.DAILY || task.period == TaskPeriod.WEEKLY || task.period == TaskPeriod.MONTHLY) &&
                task.status == TaskStatus.PENDING &&
                task.currentCount > 0 &&
                task.progressStartedAtMillis > 0L
            ) {
                val windowMillis = when (task.period) {
                    TaskPeriod.DAILY -> TaskPools.DAILY_FULFILLMENT_WINDOW_MILLIS
                    TaskPeriod.WEEKLY -> TaskPools.WEEKLY_FULFILLMENT_WINDOW_MILLIS
                    else -> TaskPools.MONTHLY_FULFILLMENT_WINDOW_MILLIS
                }
                val deadlineMillis = task.progressStartedAtMillis + windowMillis
                val remainingStr = TaskPools.formatRemainingCountdown(deadlineMillis, nowMillis, currentLang)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(amberAccent.copy(alpha = if (isDarkTheme) 0.13f else 0.09f))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = amberAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = when (task.period) {
                            TaskPeriod.DAILY -> when {
                                isAr -> "مهلة 24 ساعة • المتبقي: $remainingStr"
                                isFr -> "Délai 24h • Reste : $remainingStr"
                                else -> "24h window • $remainingStr left"
                            }
                            TaskPeriod.WEEKLY -> when {
                                isAr -> "مهلة أسبوع • المتبقي: $remainingStr"
                                isFr -> "Délai 7j • Reste : $remainingStr"
                                else -> "1-week window • $remainingStr left"
                            }
                            else -> when {
                                isAr -> "مهلة شهر • المتبقي: $remainingStr"
                                isFr -> "Délai 30j • Reste : $remainingStr"
                                else -> "1-month window • $remainingStr left"
                            }
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = amberAccent
                    )
                }
            }

            // 4. Contextual Footer (shown only when actionable or locked/completed)
            when {
                isReady -> {
                    GlassButton(
                        onClick = onClaimReward,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = mintAccent,
                            contentColor = if (isDarkTheme) Color(0xFF041418) else Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("btn_claim_task_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                isAr -> "جمع المكافأة (+${task.xpBounty} XP)"
                                isFr -> "Récupérer (+${task.xpBounty} XP)"
                                else -> "Collect Reward (+${task.xpBounty} XP)"
                            },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                isLocked -> {
                    val countdown = TaskPools.formatRemainingCountdown(task.unlockAtMillis, nowMillis, currentLang)
                    val unlockHint = when (task.period) {
                        TaskPeriod.DAILY -> when {
                            isAr -> "تفتح في اليوم الجديد (12:00 ليلاً)"
                            isFr -> "Déblocage à minuit (00h00)"
                            else -> "Unlocks at 12:00 AM midnight"
                        }
                        TaskPeriod.WEEKLY -> when {
                            isAr -> "تفتح يوم الأحد (12:00 ليلاً)"
                            isFr -> "Déblocage dimanche (00h00)"
                            else -> "Unlocks Sunday (12:00 AM)"
                        }
                        TaskPeriod.MONTHLY -> when {
                            isAr -> "تفتح في 1 من الشهر"
                            isFr -> "Déblocage le 1er du mois"
                            else -> "Unlocks 1st of month"
                        }
                        else -> ""
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (useCustomGlassCard) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = amberAccent,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 12.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(amberAccent.copy(alpha = if (isDarkTheme) 0.10f else 0.08f))
                                        .border(0.9.dp, amberAccent.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("task_cooldown_timer_${task.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = amberAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = unlockHint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDarkTheme) Color(0xFFE2E8F0) else DayTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDarkTheme) Color(0xCC0B1324) else DayGlassSurface)
                                .border(1.dp, amberAccent.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = countdown,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PlusJakartaSans,
                                color = amberAccent
                            )
                        }
                    }
                }
                task.isCompleted -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(emeraldAccent.copy(alpha = if (isDarkTheme) 0.11f else 0.08f))
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = emeraldAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isAr -> "مكتملة • +${task.xpBounty} XP"
                                isFr -> "Terminée • +${task.xpBounty} XP"
                                else -> "Completed • +${task.xpBounty} XP"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = emeraldAccent
                        )
                    }
                }
                task.canBeSkipped -> {
                    val keyColor = when (task.requiredSkipKey) {
                        SkipKeyType.WOODEN -> if (isDarkTheme) Color(0xFFD97706) else Color(0xFF92400E)
                        SkipKeyType.BRONZE -> if (isDarkTheme) Color(0xFFF59E0B) else Color(0xFFB45309)
                        SkipKeyType.SILVER -> if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF475569)
                    }
                    val hasKeyAvailable = availableKeysForType > 0

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassOutlinedButton(
                            onClick = onSkipWithKey,
                            enabled = hasKeyAvailable,
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            border = BorderStroke(
                                1.dp,
                                if (hasKeyAvailable) keyColor.copy(alpha = 0.78f) else mutedColor.copy(alpha = 0.30f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("btn_skip_task_${task.id}")
                        ) {
                            SkipKeyShapeIcon(
                                keyType = task.requiredSkipKey,
                                enabled = hasKeyAvailable,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.testTag("skip_key_shape_${task.requiredSkipKey.name.lowercase()}_${task.id}")
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isAr -> if (hasKeyAvailable) "تجاوز ($availableKeysForType)" else "تجاوز"
                                    isFr -> if (hasKeyAvailable) "Passer ($availableKeysForType)" else "Passer"
                                    else -> if (hasKeyAvailable) "Skip ($availableKeysForType)" else "Skip"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (hasKeyAvailable) keyColor else mutedColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PeriodFilterChip(
    label: String,
    isSelected: Boolean,
    hasReadyTask: Boolean = false,
    accentColor: Color = NeonCyan,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val baseSurface = Color(0xFF060D1E)
    val bgColor = if (isSelected) {
        accentColor.copy(alpha = 0.26f).compositeOver(baseSurface)
    } else {
        Color(0x94081020)
    }
    val borderColor = if (isSelected) accentColor.copy(alpha = 0.85f) else Color(0x2238BDF8)
    val textColor = when {
        isSelected -> accentColor
        isDarkTheme -> Color(0xFFCBD5E1)
        else -> Color(0xFFE2E8F0)
    }

    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        isButton = true,
                        selected = isSelected,
                        isInnerPanel = true,
                        isDarkened = true,
                        cornerRadiusOverrideDp = 11.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(bgColor)
                        .border(if (isSelected) 1.dp else 0.7.dp, borderColor, RoundedCornerShape(11.dp))
                }
            )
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
                    .background(ElectricMint)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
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
    val amberAccent = if (isDarkTheme) NeonAmber else Color(0xFFFBBF24)
    val baseSurface = Color(0xFF060D1D)
    val bgColor = if (selected) {
        amberAccent.copy(alpha = 0.24f).compositeOver(baseSurface)
    } else {
        Color(0x94091224)
    }
    val borderColor = if (selected) {
        amberAccent.copy(alpha = 0.85f)
    } else {
        Color(0x33FFFFFF)
    }
    val textColor = when {
        selected -> amberAccent
        isDarkTheme -> Color(0xFFCBD5E1)
        else -> Color(0xFFE2E8F0)
    }

    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = amberAccent,
                        isDarkTheme = isDarkTheme,
                        isButton = true,
                        selected = selected,
                        isInnerPanel = true,
                        isDarkened = true,
                        cornerRadiusOverrideDp = 9.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(bgColor)
                        .border(1.dp, borderColor, RoundedCornerShape(9.dp))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1
        )
    }
}
