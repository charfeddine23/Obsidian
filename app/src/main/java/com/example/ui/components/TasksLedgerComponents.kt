package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.roadmap.TaskLedgerEntry
import com.example.data.roadmap.TaskPeriod
import com.example.data.roadmap.TaskPools
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayGlassSurfaceElevated
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.DayTextSecondary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TASK_TOGGLE_HOLD_DURATION_MS = 10_000L
private const val TASK_HOLD_ACTIVATION_DELAY_MS = 180L

@Composable
fun LedgerTaskCard(
    entry: TaskLedgerEntry,
    nowMillis: Long,
    currentLang: String,
    onClaimTask: () -> Unit,
    onLongPressToggle: (() -> Unit)? = null,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val task = entry.task
    val isLocked = task.isLocked(nowMillis)
    val percent = (task.progressFraction * 100f).toInt().coerceIn(0, 100)

    val mintTone = if (isDarkTheme) ElectricMint else DayEmerald
    val emeraldTone = if (isDarkTheme) NeonEmerald else DayEmerald
    val cyanTone = if (isDarkTheme) NeonCyan else DayCyan
    val violetTone = if (isDarkTheme) NeonViolet else DayPurple
    val orangeTone = if (isDarkTheme) WarmFireOrange else DayOrange
    val amberTone = if (isDarkTheme) NeonAmber else DayOrange

    val (periodLabel, periodColor) = when (task.period) {
        TaskPeriod.DAILY -> (if (isAr) "يومية" else if (isFr) "Quotidienne" else "Daily") to cyanTone
        TaskPeriod.WEEKLY -> (if (isAr) "أسبوعية" else if (isFr) "Hebdo" else "Weekly") to violetTone
        TaskPeriod.MONTHLY -> (if (isAr) "شهرية" else if (isFr) "Mensuelle" else "Monthly") to orangeTone
        TaskPeriod.YEARLY, TaskPeriod.EVERLASTING -> (if (isAr) "الأبدية" else if (isFr) "Éternelle" else "Eternal") to amberTone
    }

    var holdProgress by remember(task.id) { mutableFloatStateOf(0f) }
    var isHolding by remember(task.id) { mutableStateOf(false) }
    val latestOnToggle by rememberUpdatedState(onLongPressToggle)
    val holdHighlightColor = if (task.isCompleted) amberTone else mintTone
    val titleColor = if (isDarkTheme) Color.White else DayTextPrimary
    val descColor = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary
    val countColor = if (isDarkTheme) Color(0xFFE2E8F0) else DayTextPrimary
    val mutedColor = if (isDarkTheme) Color(0xFF64748B) else DayTextSecondary
    val glassConfig = LocalLiquidGlassConfig.current
    val effectiveCorner = if (glassConfig.customGlassEnabled) glassConfig.cornerRadiusDp.dp else 12.dp

    val cardModifier = Modifier
        .fillMaxWidth()
        .then(
            if (isHolding && holdProgress > 0f) {
                Modifier.border(1.6.dp, holdHighlightColor, RoundedCornerShape(effectiveCorner))
            } else {
                Modifier
            }
        )
        .then(
            if (onLongPressToggle != null) {
                Modifier.pointerInput(task.id, task.isCompleted) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        val pointerId = down.id
                        val startPos = down.position
                        val startTime = System.currentTimeMillis()
                        val touchSlop = viewConfiguration.touchSlop
                        isHolding = true
                        holdProgress = 0f

                        try {
                            var triggered = false
                            while (!triggered) {
                                val elapsed = System.currentTimeMillis() - startTime
                                if (elapsed >= TASK_TOGGLE_HOLD_DURATION_MS) {
                                    holdProgress = 1f
                                    triggered = true
                                    latestOnToggle?.invoke()
                                    break
                                } else if (elapsed >= TASK_HOLD_ACTIVATION_DELAY_MS) {
                                    holdProgress = ((elapsed - TASK_HOLD_ACTIVATION_DELAY_MS).toFloat() /
                                        (TASK_TOGGLE_HOLD_DURATION_MS - TASK_HOLD_ACTIVATION_DELAY_MS).toFloat())
                                        .coerceIn(0f, 1f)
                                }

                                val event = withTimeoutOrNull(45L) { awaitPointerEvent() }
                                if (event != null) {
                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                        ?: event.changes.firstOrNull()
                                    if (change == null || !change.pressed ||
                                        (change.position - startPos).getDistance() > touchSlop
                                    ) {
                                        break
                                    }
                                }
                            }
                        } finally {
                            isHolding = false
                            holdProgress = 0f
                        }
                    }
                }
            } else {
                Modifier
            }
        )
        .testTag("ledger_card_${task.id}")

    LiquidGlassCard(
        modifier = cardModifier,
        shape = RoundedCornerShape(effectiveCorner),
        darkTheme = isDarkTheme
    ) {
        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(periodColor.copy(alpha = if (isDarkTheme) 0.16f else 0.12f))
                                .border(0.8.dp, periodColor.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                                .padding(horizontal = 5.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = periodLabel,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = periodColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (isDarkTheme) Color(0x331E293B) else DayGlassSurfaceElevated)
                                .border(
                                    0.8.dp,
                                    if (isDarkTheme) Color(0x40FFFFFF) else Color(0xFFCBD5E1),
                                    RoundedCornerShape(5.dp)
                                )
                                .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                .testTag("ledger_task_id_badge_${task.id}")
                        ) {
                            Text(
                                text = task.taskCode,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PlusJakartaSans,
                                color = if (isDarkTheme) Color(0xFFE2E8F0) else DayTextPrimary
                            )
                        }
                        if (task.isCompleted) {
                            Text(
                                text = if (isAr) "منجزة ✓" else if (isFr) "Terminée ✓" else "Completed ✓",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = emeraldTone
                            )
                        } else if (task.isReadyToClaim) {
                            Text(
                                text = if (isAr) "جاهزة للجمع ✨" else if (isFr) "Prête ✨" else "Ready ✨",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = mintTone
                            )
                        } else if (isLocked) {
                            val cd = TaskPools.formatRemainingCountdown(task.unlockAtMillis, nowMillis, currentLang)
                            Text(
                                text = if (isAr) "تفتح بعد $cd" else "Unlocks in $cd",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = amberTone
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = task.getLocalizedTitle(currentLang),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = task.getLocalizedDescription(currentLang),
                        fontSize = 10.sp,
                        color = descColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(emeraldTone.copy(alpha = if (isDarkTheme) 0.20f else 0.14f))
                            .border(0.8.dp, emeraldTone, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "+${task.xpBounty} XP",
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            color = emeraldTone
                        )
                    }
                    Text(
                        text = "$percent%",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (task.isCompleted || task.isReadyToClaim) mintTone else descColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Progress Bar + Count
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (isDarkTheme) Color(0x331E293B) else DayGlassSurfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(task.progressFraction)
                            .height(5.dp)
                            .background(
                                when {
                                    task.isCompleted -> emeraldTone
                                    task.isReadyToClaim -> mintTone
                                    else -> periodColor
                                }
                            )
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${task.currentCount} / ${task.targetCount}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = countColor
                )
            }

            if (task.isReadyToClaim) {
                Spacer(modifier = Modifier.height(6.dp))
                GlassButton(
                    onClick = onClaimTask,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = mintTone,
                        contentColor = if (isDarkTheme) Color(0xFF041418) else Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("btn_ledger_claim_${task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isAr) "جمع المكافأة (+${task.xpBounty} XP)" else "Collect (+${task.xpBounty} XP)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            } else if (task.isCompleted && entry.completedAtMillis != null) {
                val formattedDate = remember(entry.completedAtMillis) {
                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(entry.completedAtMillis))
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = emeraldTone,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = if (isAr) "نُقلت إلى السجل في $formattedDate" else "Recorded in ledger at $formattedDate",
                        fontSize = 9.5.sp,
                        color = descColor
                    )
                }
            }

            if (isHolding && holdProgress > 0f) {
                val heldSeconds = (holdProgress * 10f).coerceIn(0f, 10f)
                val formattedHeld = String.format(Locale.US, "%.1f", heldSeconds)
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(holdHighlightColor.copy(alpha = 0.12f))
                        .border(0.8.dp, holdHighlightColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .testTag("ledger_hold_progress_${task.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                isAr -> if (task.isCompleted) {
                                    "استمر بالضغط لإرجاعها غير منجزة (XP محفوظ)"
                                } else {
                                    "استمر بالضغط لإنجازها (XP محفوظ)"
                                }
                                isFr -> if (task.isCompleted) {
                                    "Maintenez pour réactiver (XP gardé)"
                                } else {
                                    "Maintenez pour terminer (XP gardé)"
                                }
                                else -> if (task.isCompleted) {
                                    "Holding to mark uncompleted (XP kept)"
                                } else {
                                    "Holding to mark completed (XP kept)"
                                }
                            },
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = holdHighlightColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${formattedHeld}s / 10s",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PlusJakartaSans,
                            color = holdHighlightColor
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (isDarkTheme) Color(0x401E293B) else DayGlassSurfaceElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(holdProgress)
                                .height(5.dp)
                                .background(holdHighlightColor)
                        )
                    }
                }
            } else if (onLongPressToggle != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = mutedColor,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = when {
                            isAr -> "ضغط مطوّل 10ث: تبديل الحالة دون مساس بـ XP"
                            isFr -> "Appui long 10s : basculer l'état (XP conservé)"
                            else -> "Hold 10s to toggle status (earned XP intact)"
                        },
                        fontSize = 9.sp,
                        color = mutedColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
