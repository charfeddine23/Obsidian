package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Individual
import com.example.ui.components.StrikerStatus
import com.example.ui.theme.PlusJakartaSans
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Immutable
internal data class RecordsDirectoryPalette(
    val pageBackground: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val surfaceSubtle: Color,
    val pillBackground: Color,
    val pillText: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val cobaltAccent: Color,
    val cobaltTint: Color
)

@Composable
internal fun rememberRecordsDirectoryPalette(isDarkTheme: Boolean): RecordsDirectoryPalette =
    remember(isDarkTheme) {
        if (isDarkTheme) {
            RecordsDirectoryPalette(
                pageBackground = Color(0xFF0D1114),
                cardBackground = Color(0xFF151B20),
                cardBorder = Color(0xFF252E36),
                surfaceSubtle = Color(0xFF1C242C),
                pillBackground = Color(0xFF212B34),
                pillText = Color(0xFFB3BCC8),
                inkPrimary = Color(0xFFF5F7FA),
                inkSecondary = Color(0xFFB3BCC8),
                inkMuted = Color(0xFF7D8794),
                cobaltAccent = Color(0xFF6E84FF),
                cobaltTint = Color(0xFF1D2744)
            )
        } else {
            RecordsDirectoryPalette(
                pageBackground = Color(0xFFF7F8FB),
                cardBackground = Color(0xFFFFFFFF),
                cardBorder = Color(0xFFE9ECF2),
                surfaceSubtle = Color(0xFFF1F4F9),
                pillBackground = Color(0xFFF1F4F9),
                pillText = Color(0xFF647082),
                inkPrimary = Color(0xFF1A1E26),
                inkSecondary = Color(0xFF6B7384),
                inkMuted = Color(0xFF949CAD),
                cobaltAccent = Color(0xFF4F66EB),
                cobaltTint = Color(0xFFEEF1FD)
            )
        }
    }

/**
 * Clean minimalist contact row card styled directly after the reference Contacts directory:
 * - Soft circular studio portrait avatar with status indicator dot at bottom-end
 * - Crisp primary name + subtle neutral role/category pill beside it
 * - Concise muted subline (phone / boost / strikes / score)
 * - Trailing minimalist overflow/open button (`...`) with >=48dp touch target
 */
@Composable
internal fun EditorialContactRowCard(
    individual: Individual,
    status: StrikerStatus,
    mappedLocationCount: Int,
    palette: RecordsDirectoryPalette,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isHapticFeedbackEnabled: Boolean,
    onOpenProfile: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val currentOnEdit by rememberUpdatedState(onEdit)
    val cardShape = RoundedCornerShape(14.dp)

    val pillLabel = remember(individual.dType, individual.type) {
        individual.dType.ifBlank { "Class ${individual.type}" }
    }
    val subtitleText = remember(
        individual.phoneNumber,
        individual.boost,
        individual.strikeCount,
        individual.totalScore,
        mappedLocationCount,
        isAr
    ) {
        val parts = mutableListOf<String>()
        if (individual.phoneNumber.isNotBlank()) {
            parts.add(individual.phoneNumber)
        }
        parts.add(
            if (isAr) "تعزيز ${Individual.formatNumber(individual.boost)}"
            else "Boost ${Individual.formatNumber(individual.boost)}"
        )
        parts.add(
            if (isAr) "${individual.strikeCount} ضربة"
            else "${individual.strikeCount} strikes"
        )
        if (mappedLocationCount > 0) {
            parts.add("${mappedLocationCount} pin${if (mappedLocationCount > 1) "s" else ""}")
        }
        parts.joinToString("  •  ")
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDarkTheme) 2.dp else 3.dp,
                shape = cardShape,
                ambientColor = Color(0x0D000000),
                spotColor = Color(0x12000000)
            )
            .clip(cardShape)
            .background(palette.cardBackground)
            .border(1.dp, palette.cardBorder, cardShape)
            .testTag("record_card_${individual.id}")
            .pointerInput(individual.id) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    val downPos = down.position
                    var triggered = false
                    val holdJob = coroutineScope.launch {
                        delay(500L)
                        triggered = true
                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                        currentOnEdit()
                    }
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (triggered) {
                                event.changes.forEach { it.consume() }
                                if (event.changes.none { it.pressed }) {
                                    break
                                }
                            } else {
                                val movedTooFar = event.changes.any { change ->
                                    (change.position - downPos).getDistance() > touchSlop
                                }
                                if (movedTooFar || event.changes.none { it.pressed }) {
                                    holdJob.cancel()
                                    break
                                }
                            }
                        }
                    } finally {
                        holdJob.cancel()
                    }
                }
            }
            .clickable(onClick = onOpenProfile)
            .padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Circular Portrait Avatar + Bottom-End Status Dot
        EditorialContactAvatar(
            fullName = individual.fullName,
            status = status,
            cardBackground = palette.cardBackground,
            isDarkTheme = isDarkTheme,
            size = 44.dp
        )

        Spacer(modifier = Modifier.width(12.dp))

        // Name + Subtle Role Pill + Clean Secondary Line
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = individual.fullName,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.pillBackground)
                        .padding(horizontal = 8.dp, vertical = 2.5.dp)
                ) {
                    Text(
                        text = pillLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = PlusJakartaSans,
                        color = palette.pillText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = subtitleText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                fontFamily = PlusJakartaSans,
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Trailing Overflow / Open Profile Button (preserves testTag record_expand_btn_${id})
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onOpenProfile)
                .testTag("record_expand_btn_${individual.id}"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.MoreHoriz,
                contentDescription = stringResource(R.string.open_profile),
                tint = palette.inkMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Compact Grid tile used when the user toggles the toolbar from List view to Grid view.
 */
@Composable
internal fun EditorialContactGridCard(
    individual: Individual,
    status: StrikerStatus,
    palette: RecordsDirectoryPalette,
    isDarkTheme: Boolean,
    isAr: Boolean,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(16.dp)
    val pillLabel = remember(individual.dType, individual.type) {
        individual.dType.ifBlank { "Class ${individual.type}" }
    }

    Column(
        modifier = modifier
            .shadow(
                elevation = if (isDarkTheme) 2.dp else 3.dp,
                shape = cardShape,
                ambientColor = Color(0x0D000000),
                spotColor = Color(0x12000000)
            )
            .clip(cardShape)
            .background(palette.cardBackground)
            .border(1.dp, palette.cardBorder, cardShape)
            .testTag("record_card_${individual.id}")
            .clickable(onClick = onOpenProfile)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            EditorialContactAvatar(
                fullName = individual.fullName,
                status = status,
                cardBackground = palette.cardBackground,
                isDarkTheme = isDarkTheme,
                size = 50.dp,
                modifier = Modifier.align(Alignment.Center)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenProfile)
                    .testTag("record_expand_btn_${individual.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MoreHoriz,
                    contentDescription = stringResource(R.string.open_profile),
                    tint = palette.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Text(
            text = individual.fullName,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = PlusJakartaSans,
            color = palette.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(palette.pillBackground)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = pillLabel,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = PlusJakartaSans,
                color = palette.pillText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = if (isAr) {
                "${individual.strikeCount} ضربة • ${Individual.formatNumber(individual.totalScore)}"
            } else {
                "${individual.strikeCount} strikes • ${Individual.formatNumber(individual.totalScore)}"
            },
            fontSize = 11.5.sp,
            fontFamily = PlusJakartaSans,
            color = palette.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun EditorialContactAvatar(
    fullName: String,
    status: StrikerStatus,
    cardBackground: Color,
    isDarkTheme: Boolean,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val paletteSeeds = remember(isDarkTheme) {
        if (isDarkTheme) {
            listOf(
                Color(0xFF283548) to Color(0xFF93C5FD),
                Color(0xFF2B3A32) to Color(0xFF86EFAC),
                Color(0xFF3B2F4A) to Color(0xFFD8B4FE),
                Color(0xFF3F3426) to Color(0xFFFCD34D),
                Color(0xFF422C36) to Color(0xFFF9A8D4)
            )
        } else {
            listOf(
                Color(0xFFE7EEFA) to Color(0xFF3559C7),
                Color(0xFFE3F2EA) to Color(0xFF1F7A4C),
                Color(0xFFF1E9FA) to Color(0xFF6B3EC7),
                Color(0xFFF8EFE0) to Color(0xFFB36B14),
                Color(0xFFF9E8EE) to Color(0xFFB83B66)
            )
        }
    }
    val pair = remember(fullName, paletteSeeds) {
        val hash = abs(fullName.hashCode())
        paletteSeeds[hash % paletteSeeds.size]
    }
    val initial = remember(fullName) {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        when {
            parts.size >= 2 -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
            parts.size == 1 -> parts.first().first().uppercaseChar().toString()
            else -> "S"
        }
    }
    val dotColor = when (status) {
        StrikerStatus.ACTIVE -> Color(0xFF22C55E)
        StrikerStatus.STAND_BY -> Color(0xFFF59E0B)
        StrikerStatus.RETIRED -> Color(0xFFEF4444)
    }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(pair.first),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                fontSize = (size.value * 0.34f).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = pair.second
            )
        }
        // Signature status dot anchored cleanly at BottomEnd with subtle white ring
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
            color = Color(0xFF1F2430),
            radius = 7.dp.toPx(),
            center = Offset(personX, headY)
        )
        // Mustard torso
        val torso = Path().apply {
            moveTo(personX - 11.dp.toPx(), h * 0.36f)
            lineTo(personX + 12.dp.toPx(), h * 0.36f)
            lineTo(personX + 9.dp.toPx(), h * 0.56f)
            lineTo(personX - 10.dp.toPx(), h * 0.56f)
            close()
        }
        drawPath(torso, color = Color(0xFFF2B749))
        // Trousers / legs
        drawLine(
            color = Color(0xFF202530),
            start = Offset(personX - 5.dp.toPx(), h * 0.55f),
            end = Offset(personX - 8.dp.toPx(), h * 0.85f),
            strokeWidth = 6.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF202530),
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
            color = Color(0xFF273043),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
