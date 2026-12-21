package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.components.StrikerDossierBackground
import com.example.ui.components.StrikerStatus
import com.example.ui.components.drawStrikerRecordLuxuryCardBackdrop
import com.example.ui.components.luxuryRecordCardRimBrush
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.theme.rememberEditorialSpecularRimBrush
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    val cobaltContent: Color,
    val cobaltTint: Color,
    val sageCircle: Color,
    val emeraldAccent: Color
)

@Composable
internal fun rememberRecordsDirectoryPalette(isDarkTheme: Boolean): RecordsDirectoryPalette {
    val dossier = rememberEditorialProfilePalette(isDarkTheme)
    return remember(dossier) {
        RecordsDirectoryPalette(
            pageBackground = dossier.pageBackground,
            cardBackground = dossier.cardBackground,
            cardBorder = dossier.cardBorder,
            surfaceSubtle = dossier.softSurface,
            pillBackground = dossier.sagePillBg,
            pillText = dossier.sagePillText,
            inkPrimary = dossier.inkPrimary,
            inkSecondary = dossier.inkSecondary,
            inkMuted = dossier.inkMuted,
            cobaltAccent = dossier.ctaBackground,
            cobaltContent = dossier.ctaContent,
            cobaltTint = dossier.sagePillBg,
            sageCircle = dossier.sageHeroTop,
            emeraldAccent = dossier.verifiedEmerald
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
    modifier: Modifier = Modifier,
    topDynamicBackground: StrikerDossierBackground? = null,
    isFr: Boolean = false,
    luxuryPhaseState: State<Float>? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val currentOnEdit by rememberUpdatedState(onEdit)
    val cardShape = RoundedCornerShape(22.dp)
    val dossierPalette = rememberEditorialProfilePalette(isDarkTheme)
    val glassSurfaceBrush = rememberObsidianGlassSurfaceBrush(isDarkTheme)
    val baseRimBrush = rememberObsidianGlassRimBrush(dossierPalette, isDarkTheme)
    val luxuryRimBrush = remember(topDynamicBackground) {
        topDynamicBackground?.let { luxuryRecordCardRimBrush(it) }
    }
    val hasLuxuryBg = topDynamicBackground != null
    val cardSeed = remember(individual.id) { (individual.id and 0x7FFF).toInt() }
    val statusGlow = when (status) {
        StrikerStatus.ACTIVE -> if (isDarkTheme) Color(0xFF14B88A) else dossierPalette.verifiedEmerald
        StrikerStatus.STAND_BY -> dossierPalette.amberAccent
        StrikerStatus.RETIRED -> dossierPalette.crimsonAccent
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 540f),
        label = "record_row_press"
    )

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
            .graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .shadow(
                elevation = if (hasLuxuryBg) 10.dp else if (isDarkTheme) 6.dp else 7.dp,
                shape = cardShape,
                ambientColor = topDynamicBackground?.palette?.highlight?.copy(alpha = 0.36f)
                    ?: Color(if (isDarkTheme) 0x30000000 else 0x0E181D1A),
                spotColor = topDynamicBackground?.palette?.accentGlow?.copy(alpha = 0.42f)
                    ?: Color(if (isDarkTheme) 0x38000000 else 0x12181D1A)
            )
            .clip(cardShape)
            .let { mod ->
                if (hasLuxuryBg) mod else mod.background(glassSurfaceBrush)
            }
            .drawBehind {
                if (topDynamicBackground != null) {
                    drawStrikerRecordLuxuryCardBackdrop(
                        background = topDynamicBackground,
                        phase = luxuryPhaseState?.value ?: 0.22f,
                        seedIndex = cardSeed,
                        isGridCard = false
                    )
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                statusGlow.copy(alpha = if (isDarkTheme) 0.08f else 0.04f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.08f, size.height * 0.5f),
                            radius = size.maxDimension * 0.45f
                        ),
                        radius = size.maxDimension * 0.45f,
                        center = Offset(size.width * 0.08f, size.height * 0.5f)
                    )
                }
            }
            .border(
                width = if (hasLuxuryBg) 1.25.dp else 1.dp,
                brush = luxuryRimBrush ?: baseRimBrush,
                shape = cardShape
            )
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
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onOpenProfile
            )
            .padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Circular Portrait Avatar + Bottom-End Status Dot
        EditorialContactAvatar(
            fullName = individual.fullName,
            status = status,
            cardBackground = topDynamicBackground?.palette?.deepBase ?: palette.cardBackground,
            isDarkTheme = isDarkTheme,
            size = 44.dp,
            luxuryBackground = topDynamicBackground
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
                    fontWeight = if (hasLuxuryBg) FontWeight.Bold else FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = if (hasLuxuryBg) Color.White else palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            topDynamicBackground?.palette?.deepBase?.copy(alpha = 0.62f)
                                ?: palette.pillBackground
                        )
                        .border(
                            width = 0.85.dp,
                            color = topDynamicBackground?.palette?.borderColor?.copy(alpha = 0.55f)
                                ?: palette.cardBorder,
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = pillLabel,
                        fontSize = 10.5.sp,
                        fontWeight = if (hasLuxuryBg) FontWeight.SemiBold else FontWeight.Medium,
                        fontFamily = PlusJakartaSans,
                        color = if (hasLuxuryBg) Color.White.copy(alpha = 0.92f) else palette.pillText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (topDynamicBackground != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(topDynamicBackground.palette.deepBase.copy(alpha = 0.86f))
                            .border(
                                width = 1.dp,
                                color = topDynamicBackground.palette.accentGlow.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(50)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("record_bg_badge_${individual.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = topDynamicBackground.icon,
                            contentDescription = topDynamicBackground.localizedTitle(isAr, isFr),
                            tint = topDynamicBackground.palette.accentGlow,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = topDynamicBackground.shortBadgeText(isAr, isFr),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = topDynamicBackground.palette.accentGlow,
                            maxLines = 1
                        )
                    }
                }
            }

            Text(
                text = subtitleText,
                fontSize = 12.sp,
                fontWeight = if (hasLuxuryBg) FontWeight.Medium else FontWeight.Normal,
                fontFamily = PlusJakartaSans,
                color = if (hasLuxuryBg) Color.White.copy(alpha = 0.82f) else palette.inkSecondary,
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
                tint = topDynamicBackground?.palette?.accentGlow ?: palette.inkMuted,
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
    modifier: Modifier = Modifier,
    topDynamicBackground: StrikerDossierBackground? = null,
    isFr: Boolean = false,
    luxuryPhaseState: State<Float>? = null
) {
    val cardShape = RoundedCornerShape(22.dp)
    val dossierPalette = rememberEditorialProfilePalette(isDarkTheme)
    val glassSurfaceBrush = rememberObsidianGlassSurfaceBrush(isDarkTheme)
    val baseRimBrush = rememberObsidianGlassRimBrush(dossierPalette, isDarkTheme)
    val luxuryRimBrush = remember(topDynamicBackground) {
        topDynamicBackground?.let { luxuryRecordCardRimBrush(it) }
    }
    val hasLuxuryBg = topDynamicBackground != null
    val cardSeed = remember(individual.id) { (individual.id and 0x7FFF).toInt() }
    val statusGlow = when (status) {
        StrikerStatus.ACTIVE -> if (isDarkTheme) Color(0xFF14B88A) else dossierPalette.verifiedEmerald
        StrikerStatus.STAND_BY -> dossierPalette.amberAccent
        StrikerStatus.RETIRED -> dossierPalette.crimsonAccent
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.978f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 540f),
        label = "record_grid_press"
    )
    val pillLabel = remember(individual.dType, individual.type) {
        individual.dType.ifBlank { "Class ${individual.type}" }
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .shadow(
                elevation = if (hasLuxuryBg) 10.dp else if (isDarkTheme) 6.dp else 7.dp,
                shape = cardShape,
                ambientColor = topDynamicBackground?.palette?.highlight?.copy(alpha = 0.36f)
                    ?: Color(if (isDarkTheme) 0x30000000 else 0x0E181D1A),
                spotColor = topDynamicBackground?.palette?.accentGlow?.copy(alpha = 0.42f)
                    ?: Color(if (isDarkTheme) 0x38000000 else 0x12181D1A)
            )
            .clip(cardShape)
            .let { mod ->
                if (hasLuxuryBg) mod else mod.background(glassSurfaceBrush)
            }
            .drawBehind {
                if (topDynamicBackground != null) {
                    drawStrikerRecordLuxuryCardBackdrop(
                        background = topDynamicBackground,
                        phase = luxuryPhaseState?.value ?: 0.22f,
                        seedIndex = cardSeed,
                        isGridCard = true
                    )
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                statusGlow.copy(alpha = if (isDarkTheme) 0.08f else 0.04f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.18f),
                            radius = size.maxDimension * 0.52f
                        ),
                        radius = size.maxDimension * 0.52f,
                        center = Offset(size.width * 0.5f, size.height * 0.18f)
                    )
                }
            }
            .border(
                width = if (hasLuxuryBg) 1.25.dp else 1.dp,
                brush = luxuryRimBrush ?: baseRimBrush,
                shape = cardShape
            )
            .testTag("record_card_${individual.id}")
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onOpenProfile
            )
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (topDynamicBackground != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(topDynamicBackground.palette.deepBase.copy(alpha = 0.92f))
                        .border(
                            width = 1.dp,
                            color = topDynamicBackground.palette.borderColor,
                            shape = CircleShape
                        )
                        .testTag("record_bg_badge_${individual.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = topDynamicBackground.icon,
                        contentDescription = topDynamicBackground.localizedTitle(isAr, isFr),
                        tint = topDynamicBackground.palette.accentGlow,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            EditorialContactAvatar(
                fullName = individual.fullName,
                status = status,
                cardBackground = topDynamicBackground?.palette?.deepBase ?: palette.cardBackground,
                isDarkTheme = isDarkTheme,
                size = 50.dp,
                modifier = Modifier.align(Alignment.Center),
                luxuryBackground = topDynamicBackground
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
                    tint = topDynamicBackground?.palette?.accentGlow ?: palette.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Text(
            text = individual.fullName,
            fontSize = 14.sp,
            fontWeight = if (hasLuxuryBg) FontWeight.Bold else FontWeight.SemiBold,
            fontFamily = PlusJakartaSans,
            color = if (hasLuxuryBg) Color.White else palette.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(
                    topDynamicBackground?.palette?.deepBase?.copy(alpha = 0.62f)
                        ?: palette.pillBackground
                )
                .border(
                    width = 0.85.dp,
                    color = topDynamicBackground?.palette?.borderColor?.copy(alpha = 0.55f)
                        ?: palette.cardBorder,
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 9.dp, vertical = 3.dp)
        ) {
            Text(
                text = if (topDynamicBackground != null) {
                    "$pillLabel • ${topDynamicBackground.shortBadgeText(isAr, isFr)}"
                } else {
                    pillLabel
                },
                fontSize = 10.sp,
                fontWeight = if (hasLuxuryBg) FontWeight.SemiBold else FontWeight.Medium,
                fontFamily = PlusJakartaSans,
                color = if (hasLuxuryBg) topDynamicBackground!!.palette.accentGlow else palette.pillText,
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
            fontWeight = if (hasLuxuryBg) FontWeight.Medium else FontWeight.Normal,
            fontFamily = PlusJakartaSans,
            color = if (hasLuxuryBg) Color.White.copy(alpha = 0.82f) else palette.inkSecondary,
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
