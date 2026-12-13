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
import androidx.compose.foundation.shape.CircleShape
import com.example.data.roadmap.TaskLedgerEntry
import com.example.data.roadmap.TaskPeriod
import com.example.data.roadmap.TaskPools
import com.example.ui.theme.EditorialCapsuleButton
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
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
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val task = entry.task
    val isLocked = task.isLocked(nowMillis)
    val percent = (task.progressFraction * 100f).toInt().coerceIn(0, 100)

    val mintTone = palette.verifiedEmerald
    val emeraldTone = palette.verifiedEmerald
    val cyanTone = palette.sagePillText
    val violetTone = palette.inkPrimary
    val orangeTone = palette.amberAccent
    val amberTone = palette.amberAccent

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
    val titleColor = palette.inkPrimary
    val descColor = palette.inkSecondary
    val countColor = palette.inkPrimary
    val mutedColor = palette.inkMuted

    val cardModifier = Modifier
        .fillMaxWidth()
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

    EditorialSectionCard(
        palette = palette,
        cornerRadius = 18.dp,
        contentPadding = 12.dp,
        borderColor = if (isHolding && holdProgress > 0f) holdHighlightColor else palette.cardBorder,
        modifier = cardModifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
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
                                .clip(RoundedCornerShape(50))
                                .background(palette.sagePillBg)
                                .border(0.8.dp, palette.cardBorder, RoundedCornerShape(50))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = periodLabel,
                                fontSize = 9.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                color = periodColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(palette.softSurface)
                                .border(0.8.dp, palette.cardBorder, RoundedCornerShape(50))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                .testTag("ledger_task_id_badge_${task.id}")
                        ) {
                            Text(
                                text = task.taskCode,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkPrimary
                            )
                        }
                        if (task.isCompleted) {
                            Text(
                                text = if (isAr) "منجزة ✓" else if (isFr) "Terminée ✓" else "Completed ✓",
                                fontSize = 9.5.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                color = emeraldTone
                            )
                        } else if (task.isReadyToClaim) {
                            Text(
                                text = if (isAr) "جاهزة للجمع ✨" else if (isFr) "Prête ✨" else "Ready ✨",
                                fontSize = 9.5.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                color = mintTone
                            )
                        } else if (isLocked) {
                            val cd = TaskPools.formatRemainingCountdown(task.unlockAtMillis, nowMillis, currentLang)
                            Text(
                                text = if (isAr) "تفتح بعد $cd" else "Unlocks in $cd",
                                fontSize = 9.5.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                color = amberTone
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = task.getLocalizedTitle(currentLang),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = task.getLocalizedDescription(currentLang),
                        fontSize = 11.sp,
                        fontFamily = PlusJakartaSans,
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
                            .clip(RoundedCornerShape(50))
                            .background(emeraldTone.copy(alpha = 0.12f))
                            .border(0.8.dp, emeraldTone.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.5.dp)
                    ) {
                        Text(
                            text = "+${task.xpBounty} XP",
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            fontSize = 10.sp,
                            color = emeraldTone
                        )
                    }
                    Text(
                        text = "$percent%",
                        fontSize = 10.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        color = if (task.isCompleted || task.isReadyToClaim) mintTone else descColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Progress Bar + Count
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(palette.softSurface)
                        .border(0.5.dp, palette.cardBorder, CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(task.progressFraction)
                            .height(5.dp)
                            .clip(CircleShape)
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
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = countColor
                )
            }

            if (task.isReadyToClaim) {
                Spacer(modifier = Modifier.height(8.dp))
                EditorialCapsuleButton(
                    text = if (isAr) "جمع المكافأة (+${task.xpBounty} XP)" else "Collect (+${task.xpBounty} XP)",
                    onClick = onClaimTask,
                    palette = palette,
                    icon = Icons.Default.AutoAwesome,
                    showArrow = true,
                    testTag = "btn_ledger_claim_${task.id}",
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (task.isCompleted && entry.completedAtMillis != null) {
                val formattedDate = remember(entry.completedAtMillis) {
                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(entry.completedAtMillis))
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = emeraldTone,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (isAr) "نُقلت إلى السجل في $formattedDate" else "Recorded in ledger at $formattedDate",
                        fontSize = 9.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = descColor
                    )
                }
            }

            if (isHolding && holdProgress > 0f) {
                val heldSeconds = (holdProgress * 10f).coerceIn(0f, 10f)
                val formattedHeld = String.format(Locale.US, "%.1f", heldSeconds)
                Spacer(modifier = Modifier.height(8.dp))
                EditorialInnerPanel(
                    palette = palette,
                    cornerRadius = 12.dp,
                    contentPadding = 8.dp,
                    borderColor = holdHighlightColor.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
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
                            fontFamily = PlusJakartaSans,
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
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = holdHighlightColor
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(palette.cardBackground)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(holdProgress)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(holdHighlightColor)
                        )
                    }
                }
            } else if (onLongPressToggle != null) {
                Spacer(modifier = Modifier.height(5.dp))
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
                        fontSize = 9.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = mutedColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
