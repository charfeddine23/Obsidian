package com.example.ui.screens.inventory

import android.view.SoundEffectConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalAppHapticEnabled
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil

const val INVENTORY_LONG_PRESS_MS = 1000L
private const val INVENTORY_CLAIM_HOLD_MS = 10_000L

@Composable
fun cardGlassBackground(isDarkTheme: Boolean): Color =
    if (isDarkTheme) Color(0xFF0F151B) else Color(0xFFFFFFFF)

@Composable
fun cardPrimaryTextColor(isDarkTheme: Boolean): Color =
    if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)

@Composable
fun cardSecondaryTextColor(isDarkTheme: Boolean): Color =
    if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF475569)

fun readableInventoryAccent(color: Color, isDarkTheme: Boolean): Color {
    if (isDarkTheme) return color
    val lum = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
    return if (lum > 0.42f) lerp(color, Color(0xFF0F172A), 0.48f) else color
}

/**
 * Wraps any inventory card with a smooth 1-second (1000ms) long-press hold detector
 * and renders a live progress state while holding.
 */
@Composable
fun LongPressTooltipContainer(
    onLongPress1s: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (isHolding: Boolean, progress: Float) -> Unit
) {
    val context = LocalContext.current
    val isHapticEnabled = LocalAppHapticEnabled.current
    val scope = rememberCoroutineScope()
    var isHolding by remember { mutableStateOf(false) }

    val progress by animateFloatAsState(
        targetValue = if (isHolding) 1f else 0f,
        animationSpec = if (isHolding) {
            tween(durationMillis = INVENTORY_LONG_PRESS_MS.toInt(), easing = LinearEasing)
        } else {
            tween(durationMillis = 120)
        },
        label = "hold_1s_progress"
    )

    val holdScale by animateFloatAsState(
        targetValue = if (isHolding) 0.985f else 1f,
        animationSpec = tween(140),
        label = "hold_scale"
    )

    Box(
        modifier = modifier
            .scale(holdScale)
            .pointerInput(onLongPress1s, isHapticEnabled) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        val job = scope.launch {
                            delay(INVENTORY_LONG_PRESS_MS)
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            isHolding = false
                            onLongPress1s()
                        }
                        tryAwaitRelease()
                        isHolding = false
                        job.cancel()
                    }
                )
            }
    ) {
        content(isHolding, progress)
    }
}

/**
 * Distinct 2x2 hub category card in Editorial Studio style supporting tap-to-open AND 1s long-press explanation.
 */
@Composable
fun InventoryCategoryTile(
    title: String,
    subtitle: String,
    badgeText: String,
    icon: ImageVector,
    accentColor: Color,
    secondaryColor: Color,
    isDarkTheme: Boolean,
    testTag: String,
    onClick: () -> Unit,
    onLongPress1s: () -> Unit,
    modifier: Modifier = Modifier,
    avatarPhotoUrl: String? = null
) {
    val context = LocalContext.current
    val isHapticEnabled = LocalAppHapticEnabled.current
    val scope = rememberCoroutineScope()
    var isHolding by remember { mutableStateOf(false) }

    val progress by animateFloatAsState(
        targetValue = if (isHolding) 1f else 0f,
        animationSpec = if (isHolding) {
            tween(durationMillis = INVENTORY_LONG_PRESS_MS.toInt(), easing = LinearEasing)
        } else {
            tween(durationMillis = 120)
        },
        label = "cat_hold_progress"
    )
    val scale by animateFloatAsState(
        targetValue = if (isHolding) 0.97f else 1f,
        animationSpec = tween(140),
        label = "cat_hold_scale"
    )

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val displayAccent = readableInventoryAccent(accentColor, isDarkTheme)
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 158.dp)
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = Color(0x14000000),
                spotColor = Color(0x18000000)
            )
            .clip(shape)
            .background(palette.cardBackground)
            .border(1.dp, palette.cardBorder, shape)
            .clickable(onClick = onClick)
            .pointerInput(onLongPress1s) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    isHolding = true
                    var longPressed = false
                    val job = scope.launch {
                        delay(INVENTORY_LONG_PRESS_MS)
                        longPressed = true
                        isHolding = false
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        onLongPress1s()
                    }
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val distX = abs(change.position.x - down.position.x)
                        val distY = abs(change.position.y - down.position.y)
                        if (distX > slop || distY > slop) {
                            break
                        }
                        if (change.changedToUpIgnoreConsumed()) {
                            if (longPressed) {
                                change.consume()
                            }
                            break
                        }
                        if (longPressed) {
                            change.consume()
                        }
                    }
                    isHolding = false
                    job.cancel()
                }
            }
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.softSurface)
                        .border(1.dp, palette.cardBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val resolvedUrl = avatarPhotoUrl?.trim()?.takeIf { it.isNotBlank() }
                    if (resolvedUrl != null) {
                        var loaded by remember(resolvedUrl) { mutableStateOf(false) }
                        if (!loaded) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = displayAccent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(resolvedUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            onSuccess = { loaded = true },
                            onError = { loaded = false },
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = displayAccent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                EditorialPillBadge(
                    text = badgeText,
                    palette = palette,
                    backgroundColor = palette.sagePillBg,
                    textColor = palette.sagePillText,
                    borderColor = palette.cardBorder
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Medium,
                    color = palette.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp
                )
            }
        }

        if (isHolding) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(progress)
                    .height(3.dp)
                    .background(palette.ctaBackground)
            )
        }
    }
}

@Composable
fun SubPageTopBar(
    title: String,
    subtitle: String,
    accentColor: Color,
    icon: ImageVector,
    currentLang: String,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    avatarPhotoUrl: String? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val displayAccent = readableInventoryAccent(accentColor, isDarkTheme)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    onBack()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.cardBackground)
                    .border(1.dp, palette.cardBorder, CircleShape)
                    .testTag("inv_subpage_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = locText(currentLang, "رجوع", "Retour", "Back"),
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.cardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                val resolvedUrl = avatarPhotoUrl?.trim()?.takeIf { it.isNotBlank() }
                if (resolvedUrl != null) {
                    var loaded by remember(resolvedUrl) { mutableStateOf(false) }
                    if (!loaded) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = displayAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(resolvedUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        onSuccess = { loaded = true },
                        onError = { loaded = false },
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = displayAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkSecondary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        IconButton(
            onClick = {
                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                view.playSoundEffect(SoundEffectConstants.CLICK)
                onOpenGuide()
            },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.softSurface)
                .border(1.dp, palette.cardBorder, CircleShape)
                .testTag("inventory_longpress_hint_btn")
        ) {
            Icon(
                imageVector = Icons.Default.TouchApp,
                contentDescription = locText(currentLang, "دليل الاستخدام", "Guide d'utilisation", "Usage Guide"),
                tint = palette.inkPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun EmptyInventoryCategoryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    isDarkTheme: Boolean,
    testTag: String
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val displayAccent = readableInventoryAccent(accentColor, isDarkTheme)
    EditorialSectionCard(
        palette = palette,
        cornerRadius = 24.dp,
        contentPadding = 28.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.cardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = displayAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlayfairDisplay,
                color = palette.inkPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                fontFamily = PlusJakartaSans,
                color = palette.inkSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
fun InventoryTooltipSheetContent(
    spec: InventoryTooltipSpec,
    currentLang: String,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onClose: () -> Unit,
    onClaimLockedTitle: ((Int) -> Unit)? = null
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val goldOrAmberAccent = palette.amberAccent
    val emeraldAccent = palette.verifiedEmerald
    val sheetAccent = readableInventoryAccent(spec.accentColor, isDarkTheme)

    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .clip(sheetShape)
            .background(palette.cardBackground)
            .border(1.dp, palette.cardBorder, sheetShape)
            .padding(horizontal = 20.dp, vertical = 20.dp)
            .testTag("inventory_tooltip_sheet")
    ) {
        // Subtle editorial handle pill
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(38.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.dividerColor)
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.sagePillBg)
                        .border(1.dp, palette.cardBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = spec.title,
                        tint = sheetAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = spec.title,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary
                    )
                    Text(
                        text = "${spec.subtitle} • ${spec.rarityLabel}",
                        fontSize = 11.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.inkSecondary
                    )
                }
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.softSurface)
                    .border(1.dp, palette.cardBorder, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = locText(currentLang, "إغلاق", "Fermer", "Close"),
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        TooltipRuleBlock(
            label = locText(currentLang, "الشرح وآلية العمل", "Explication et Mécanisme", "Explanation & Mechanics"),
            body = spec.mechanics,
            icon = Icons.Default.Info,
            color = sheetAccent,
            palette = palette
        )

        Spacer(modifier = Modifier.height(10.dp))

        TooltipRuleBlock(
            label = locText(currentLang, "كيفية الحصول على الشيء", "Comment l'obtenir", "How to Obtain"),
            body = spec.howToObtain,
            icon = Icons.Default.EmojiEvents,
            color = goldOrAmberAccent,
            palette = palette,
            modifier = Modifier.testTag("inv_tooltip_how_to_obtain")
        )

        Spacer(modifier = Modifier.height(10.dp))

        TooltipRuleBlock(
            label = locText(currentLang, "المزايا والمكافآت", "Avantages et Effets", "Bonuses & Effects"),
            body = spec.bonuses,
            icon = Icons.Default.AutoAwesome,
            color = emeraldAccent,
            palette = palette
        )

        Spacer(modifier = Modifier.height(10.dp))

        TooltipRuleBlock(
            label = locText(currentLang, "قواعد الصلاحية والاستهلاك", "Règles d'utilisation", "Expiration & Usage Rules"),
            body = spec.expirationRules,
            icon = Icons.Default.Timer,
            color = goldOrAmberAccent,
            palette = palette
        )

        val lockedTitleId = spec.claimableLockedTitleId
        if (lockedTitleId != null && onClaimLockedTitle != null) {
            Spacer(modifier = Modifier.height(12.dp))
            TooltipHoldToClaimPanel(
                titleId = lockedTitleId,
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                palette = palette,
                accentColor = emeraldAccent,
                secondaryAccent = goldOrAmberAccent,
                onClaim = { onClaimLockedTitle(lockedTitleId) }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun TooltipHoldToClaimPanel(
    titleId: Int,
    currentLang: String,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    accentColor: Color,
    secondaryAccent: Color,
    onClaim: () -> Unit
) {
    val currentOnClaim by rememberUpdatedState(onClaim)
    val holdScope = rememberCoroutineScope()
    var isHolding by remember { mutableStateOf(false) }
    var holdElapsedMs by remember { mutableLongStateOf(0L) }
    var holdTriggered by remember { mutableStateOf(false) }

    val progress = (holdElapsedMs.toFloat() / INVENTORY_CLAIM_HOLD_MS.toFloat()).coerceIn(0f, 1f)
    val remainingSeconds = ceil((INVENTORY_CLAIM_HOLD_MS - holdElapsedMs) / 1000.0).toInt().coerceIn(1, 10)
    val cardShape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(cardShape)
            .background(
                if (isHolding) accentColor.copy(alpha = if (isDarkTheme) 0.16f else 0.10f)
                else palette.softSurface
            )
            .border(
                width = if (isHolding) 1.5.dp else 1.dp,
                color = if (isHolding) accentColor else palette.cardBorder,
                shape = cardShape
            )
            .pointerInput(titleId) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    isHolding = true
                    holdTriggered = false
                    holdElapsedMs = 0L
                    var activePointerId = down.id
                    val startPos = down.position
                    val holdJob = holdScope.launch {
                        var elapsed = 0L
                        val tickMs = 50L
                        while (elapsed < INVENTORY_CLAIM_HOLD_MS) {
                            delay(tickMs)
                            elapsed += tickMs
                            holdElapsedMs = elapsed.coerceAtMost(INVENTORY_CLAIM_HOLD_MS)
                        }
                        holdTriggered = true
                        isHolding = false
                        currentOnClaim()
                    }
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == activePointerId }
                                ?: event.changes.firstOrNull()
                                ?: break
                            activePointerId = change.id
                            val movedDistance = (change.position - startPos).getDistance()
                            if (!change.pressed || movedDistance > touchSlop) {
                                if (holdTriggered && !change.pressed) {
                                    change.consume()
                                }
                                break
                            }
                            if (holdTriggered) {
                                change.consume()
                            }
                        }
                    } finally {
                        holdJob.cancel()
                        isHolding = false
                        holdElapsedMs = 0L
                    }
                }
            }
            .padding(14.dp)
            .testTag("inv_tooltip_hold_claim_btn_$titleId")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.TouchApp,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isHolding && holdElapsedMs > 150L) {
                        locText(
                            currentLang,
                            "أبقِ الضغط $remainingSeconds ث للمطالبة بالإطار واللقب...",
                            "Maintenez ${remainingSeconds}s pour réclamer...",
                            "Hold ${remainingSeconds}s to claim frame & title..."
                        )
                    } else {
                        locText(
                            currentLang,
                            "حققت هذا الإنجاز سابقاً؟ اضغط مطولاً 10 ثوانٍ للمطالبة به",
                            "Déjà accompli ? Maintenez 10s pour réclamer",
                            "Achieved in the past? Hold 10s to claim"
                        )
                    },
                    fontSize = 11.5.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = if (isHolding) accentColor else palette.inkPrimary
                )
            }
            if (isHolding && holdElapsedMs > 150L) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${(progress * 100).toInt()}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = accentColor
                )
            }
        }
        if (isHolding && holdElapsedMs > 150L) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accentColor.copy(alpha = 0.2f))
                    .testTag("inv_tooltip_hold_claim_progress_$titleId")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(accentColor, secondaryAccent)))
                )
            }
        }
    }
}

@Composable
private fun TooltipRuleBlock(
    label: String,
    body: String,
    icon: ImageVector,
    color: Color,
    palette: EditorialProfilePalette,
    modifier: Modifier = Modifier
) {
    EditorialInnerPanel(
        palette = palette,
        cornerRadius = 16.dp,
        contentPadding = 12.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                color = palette.inkPrimary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            fontSize = 12.5.sp,
            fontFamily = PlusJakartaSans,
            color = palette.inkSecondary,
            lineHeight = 18.sp
        )
    }
}
