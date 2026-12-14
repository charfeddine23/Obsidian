package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Individual
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
internal fun HotspotCircularStrikerPopup(
    person: Individual,
    anchorPx: Offset,
    containerWidthPx: Float,
    containerHeightPx: Float,
    anchorKey: String,
    totalPeople: Int,
    activeIndex: Int,
    isFirstStrikeAccent: Boolean,
    isDark: Boolean,
    accentCyan: Color,
    isAr: Boolean,
    isFr: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenProfile: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(enabled = true) { onDismiss() }

    val popupScale = remember(anchorKey) { Animatable(0.08f) }
    val popupAlpha = remember(anchorKey) { Animatable(0f) }
    val rippleProgress = remember(anchorKey) { Animatable(0f) }

    LaunchedEffect(anchorKey) {
        launch {
            popupScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 380f
                )
            )
        }
        launch {
            popupAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 150)
            )
        }
        launch {
            rippleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420)
            )
        }
    }

    val palette = rememberEditorialProfilePalette(isDark)
    val primaryAccent = if (isFirstStrikeAccent) palette.amberAccent else palette.verifiedEmerald
    val secondaryAccent = palette.sagePillText
    val textPrimary = palette.inkPrimary
    val textSecondary = palette.inkSecondary

    val strikeUnitLabel = when {
        isAr -> when (person.strikeCount) {
            1 -> "ضربة"
            2 -> "ضربتان"
            in 3..10 -> "ضربات"
            else -> "ضربة"
        }
        isFr -> if (person.strikeCount == 1) "strike" else "strikes"
        else -> if (person.strikeCount == 1) "Strike" else "Strikes"
    }

    val density = LocalDensity.current
    val circleDiameterDp = 152.dp
    val haloSizeDp = 176.dp

    val haloSizePx = with(density) { haloSizeDp.toPx() }
    val edgePaddingPx = with(density) { 10.dp.toPx() }
    val statusTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val navBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    val topSafePx = statusTopPx + with(density) { 74.dp.toPx() }
    val bottomSafePx = navBottomPx + with(density) { 98.dp.toPx() }

    val leftPx = (anchorPx.x - haloSizePx / 2f)
        .coerceIn(edgePaddingPx, (containerWidthPx - haloSizePx - edgePaddingPx).coerceAtLeast(edgePaddingPx))
    val topPx = (anchorPx.y - haloSizePx / 2f)
        .coerceIn(topSafePx, (containerHeightPx - haloSizePx - bottomSafePx).coerceAtLeast(topSafePx))

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle scrim behind the circle to dismiss when tapping elsewhere on the map
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.24f * popupAlpha.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                .size(haloSizeDp)
                .graphicsLayer {
                    scaleX = popupScale.value
                    scaleY = popupScale.value
                    alpha = popupAlpha.value
                    transformOrigin = TransformOrigin.Center
                }
                .then(
                    if (totalPeople > 1) {
                        Modifier.pointerInput(totalPeople, activeIndex) {
                            var totalDrag = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { totalDrag = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    totalDrag += dragAmount
                                    change.consume()
                                },
                                onDragEnd = {
                                    if (totalDrag > 36f) onPrevious()
                                    else if (totalDrag < -36f) onNext()
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .testTag("heatmap_hotspot_sheet"),
            contentAlignment = Alignment.Center
        ) {
            // Ambient sage halo + expanding burst ring emerging from the hotspot
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        0.00f to primaryAccent.copy(alpha = if (isDark) 0.30f else 0.22f),
                        0.58f to secondaryAccent.copy(alpha = if (isDark) 0.14f else 0.10f),
                        0.86f to primaryAccent.copy(alpha = 0.05f),
                        1.00f to Color.Transparent,
                        center = center,
                        radius = size.minDimension / 2f
                    ),
                    radius = size.minDimension / 2f,
                    center = center
                )
                val pulseAlpha = (1f - rippleProgress.value).coerceIn(0f, 1f) * 0.65f
                if (pulseAlpha > 0.01f) {
                    drawCircle(
                        color = primaryAccent.copy(alpha = pulseAlpha),
                        radius = (size.minDimension * 0.34f) + (size.minDimension * 0.16f * rippleProgress.value),
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            // Compact Editorial Circular Striker Medallion
            Box(
                modifier = Modifier
                    .size(circleDiameterDp)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = Color(0x1F000000),
                        spotColor = Color(0x28000000)
                    )
                    .clip(CircleShape)
                    .background(palette.cardBackground)
                    .border(
                        width = 1.6.dp,
                        color = if (isFirstStrikeAccent) primaryAccent else palette.cardBorder,
                        shape = CircleShape
                    )
                    .clickable(onClick = onOpenProfile)
                    .testTag("hotspot_person_item_${person.id}"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.00f to palette.sageHeroTop.copy(alpha = 0.28f),
                            0.65f to Color.Transparent,
                            center = Offset(size.width * 0.32f, size.height * 0.22f),
                            radius = size.minDimension * 0.48f
                        ),
                        radius = size.minDimension * 0.48f,
                        center = Offset(size.width * 0.32f, size.height * 0.22f)
                    )
                    drawCircle(
                        color = palette.cardBorder,
                        radius = (size.minDimension / 2f) - 7.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Strictly ONLY Striker Name and Strike Count below it
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = person.fullName,
                        fontSize = 16.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(7.dp))

                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(1.dp)
                            .clip(CircleShape)
                            .background(palette.dividerColor)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "${person.strikeCount}",
                        fontSize = 26.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = strikeUnitLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                if (totalPeople > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 11.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(totalPeople.coerceAtMost(8)) { dotIdx ->
                            val isCurrent = dotIdx == (activeIndex % totalPeople.coerceAtMost(8))
                            Box(
                                modifier = Modifier
                                    .size(if (isCurrent) 6.dp else 4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isCurrent) palette.inkPrimary
                                        else palette.inkMuted.copy(alpha = 0.45f)
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LayerChipButton(
    label: String,
    selected: Boolean,
    accent: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDark)

    Box(
        modifier = modifier
            .sizeIn(minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(50))
                .background(if (selected) palette.ctaBackground else palette.softSurface)
                .border(
                    1.dp,
                    if (selected) palette.ctaBackground else palette.cardBorder,
                    RoundedCornerShape(50)
                )
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) palette.ctaContent else palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun HeatmapFilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    isDark: Boolean,
    textPrimary: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = rememberEditorialProfilePalette(isDark)
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .height(36.dp)
                .shadow(
                    elevation = 4.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = Color(0x14000000),
                    spotColor = Color(0x18000000)
                )
                .clip(RoundedCornerShape(50))
                .background(if (selected) palette.ctaBackground else palette.cardBackground)
                .border(
                    1.dp,
                    if (selected) palette.ctaBackground else palette.cardBorder,
                    RoundedCornerShape(50)
                )
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontFamily = PlusJakartaSans,
                color = if (selected) palette.ctaContent else palette.inkPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun Modifier.mapGlassOrStandardSurface(
    shape: Shape? = null,
    accentColor: Color,
    secondaryColor: Color = Color.Transparent,
    isMapDark: Boolean,
    isButton: Boolean = false,
    cornerRadiusOverrideDp: Dp? = null,
    fallbackCornerDp: Dp = 20.dp,
    selected: Boolean = false,
    isDarkened: Boolean = false
): Modifier {
    val palette = rememberEditorialProfilePalette(isMapDark)
    val stdShape = shape ?: RoundedCornerShape(cornerRadiusOverrideDp ?: fallbackCornerDp)
    val stdBg = when {
        isButton && selected -> palette.ctaBackground
        else -> palette.cardBackground.copy(alpha = 0.97f)
    }
    val stdBorder = when {
        isButton && selected -> palette.ctaBackground
        selected -> palette.inkPrimary
        else -> palette.cardBorder
    }
    return this
        .shadow(
            elevation = if (isButton) 6.dp else 10.dp,
            shape = stdShape,
            ambientColor = Color(0x18000000),
            spotColor = Color(0x20000000)
        )
        .clip(stdShape)
        .background(stdBg)
        .border(if (selected && !isButton) 1.4.dp else 1.dp, stdBorder, stdShape)
}
