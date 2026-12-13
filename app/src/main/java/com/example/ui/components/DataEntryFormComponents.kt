package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.util.HapticHelper

internal enum class ScoreCategoryType {
    S, C, F
}

/**
 * Unified, collision-free section header used across all cards in DataEntryDialog.
 * Stacking subtitle below the title inside Modifier.weight(1f) guarantees zero text overlap
 * across Arabic (RTL), French, and English on narrow screens.
 */
@Composable
internal fun DataEntrySectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    accent: Color,
    isDarkTheme: Boolean,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(palette.sagePillBg)
                .border(1.dp, palette.cardBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontFamily = PlayfairDisplay,
                fontWeight = FontWeight.Bold,
                color = palette.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkSecondary
                )
            }
        }

        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
internal fun HistoricalStrikeEntryCard(
    year: Int,
    count: Int,
    isRowEditing: Boolean,
    inlineEditYearText: String,
    inlineEditCountText: String,
    accentCyan: Color,
    accentEmerald: Color,
    isDarkTheme: Boolean,
    isAr: Boolean,
    currentLang: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onToggleEdit: () -> Unit,
    onRemove: () -> Unit,
    onEditYearChange: (String) -> Unit,
    onEditCountChange: (String) -> Unit,
    onApplyEdit: () -> Unit,
    onCancelEdit: () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val surfaceBg = palette.softSurface
    val borderColor = if (isRowEditing) palette.ctaBackground else palette.cardBorder
    val roseAccent = palette.crimsonAccent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(surfaceBg)
            .border(if (isRowEditing) 1.3.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Year & Count stacked inside weight(1f) so labels NEVER collide with action controls
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isAr) "سنة $year" else "Year $year",
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
                    fontSize = 14.5.sp,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        isAr -> "$count ضربة"
                        currentLang == "fr" -> "$count frappes"
                        else -> "$count strikes"
                    },
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    color = palette.verifiedEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Crisp evenly spaced action strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onDecrement,
                    enabled = count > 1,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.cardBackground)
                        .border(1.dp, palette.cardBorder, CircleShape)
                        .testTag("dec_historical_year_$year")
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = if (isAr) "إنقاص" else "Decrease",
                        tint = if (count > 1) palette.inkPrimary else palette.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.cardBackground)
                        .border(1.dp, palette.cardBorder, CircleShape)
                        .testTag("inc_historical_year_$year")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = if (isAr) "زيادة" else "Increase",
                        tint = palette.verifiedEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onToggleEdit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (isRowEditing) palette.ctaBackground else palette.cardBackground
                        )
                        .border(1.dp, palette.cardBorder, CircleShape)
                        .testTag("edit_historical_year_$year")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = if (isAr) "تعديل" else "Edit",
                        tint = if (isRowEditing) palette.ctaContent else palette.inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(roseAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                        .border(1.dp, roseAccent.copy(alpha = 0.25f), CircleShape)
                        .testTag("remove_historical_year_$year")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = if (isAr) "حذف" else "Remove",
                        tint = roseAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (isRowEditing) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.cardBackground)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inlineEditYearText,
                        onValueChange = onEditYearChange,
                        label = { Text(stringResource(R.string.year), fontSize = 11.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.inkPrimary,
                            unfocusedBorderColor = palette.cardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inline_edit_year_input_$year")
                    )
                    OutlinedTextField(
                        value = inlineEditCountText,
                        onValueChange = onEditCountChange,
                        label = { Text(stringResource(R.string.strikes_amount), fontSize = 11.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.verifiedEmerald,
                            unfocusedBorderColor = palette.cardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inline_edit_count_input_$year")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassOutlinedButton(
                        onClick = onCancelEdit,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.cancel),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    GlassButton(
                        onClick = onApplyEdit,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ctaBackground,
                            contentColor = palette.ctaContent
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("inline_edit_apply_btn_$year")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isAr -> "تطبيق"
                                currentLang == "fr" -> "Appliquer"
                                else -> "Apply"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ScoreCategoryTriggerButton(
    categoryKey: String,
    valueText: String,
    selectedCount: Int,
    maxCount: Int,
    isLegacyManual: Boolean,
    accent: Color,
    currentLang: String,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val hasActivePoints = selectedCount > 0 || isLegacyManual
    val fillFraction = if (isLegacyManual) 1f else (selectedCount.toFloat() / maxCount.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = fillFraction,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "trigger_fill_$categoryKey"
    )
    val cardBg = if (hasActivePoints) palette.sagePillBg else palette.softSurface
    val cardBorder = if (hasActivePoints) palette.sagePillText.copy(alpha = 0.45f) else palette.cardBorder

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(if (hasActivePoints) 1.3.dp else 1.dp, cardBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = if (isDarkTheme) 0.24f else 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = categoryKey,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PlusJakartaSans,
                    color = accent
                )
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (isDarkTheme) 0.15f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = when (currentLang) {
                        "ar" -> "تعديل نقاط $categoryKey"
                        "fr" -> "Modifier les points $categoryKey"
                        else -> "Edit $categoryKey points"
                    },
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Text(
            text = valueText,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            fontFamily = PlusJakartaSans,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("score_total_${categoryKey.lowercase()}")
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = if (isDarkTheme) 0.16f else 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFill)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }

        Text(
            text = if (isLegacyManual) {
                when (currentLang) {
                    "ar" -> "قيمة سابقة"
                    "fr" -> "Ancien"
                    else -> "Legacy"
                }
            } else {
                "$selectedCount / $maxCount"
            },
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ScoreCategorySelectorPopup(
    categoryKey: String,
    buttons: List<String>,
    selectedButtons: Set<String>,
    scoreDisplayText: String,
    isLegacyManual: Boolean,
    accent: Color,
    currentLang: String,
    isDarkTheme: Boolean,
    onToggleButton: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val panelBg = palette.cardBackground
    val surfaceElevated = palette.softSurface
    val popupScroll = rememberScrollState()

    val totalCount = buttons.size.coerceAtLeast(1)
    val progressFraction by animateFloatAsState(
        targetValue = (selectedButtons.size.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "popup_ring_progress"
    )
    val categoryIcon = when (categoryKey.uppercase()) {
        "S" -> Icons.Default.Tune
        "C" -> Icons.Default.AutoAwesome
        else -> Icons.Default.Bolt
    }
    val allSelected = selectedButtons.size >= buttons.size && buttons.isNotEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isDarkTheme) 0.66f else 0.44f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 460.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = Color(0x18000000),
                    spotColor = Color(0x22000000)
                )
                .clip(RoundedCornerShape(26.dp))
                .background(panelBg)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(26.dp))
                .padding(18.dp)
                .testTag("score_category_popup_dialog")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(palette.sagePillBg)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = categoryKey,
                                fontSize = 14.sp,
                                fontFamily = PlayfairDisplay,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkPrimary
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = when {
                                isAr -> "إضافة نقاط الفئة $categoryKey"
                                isFr -> "Points catégorie $categoryKey"
                                else -> "Add $categoryKey Points"
                            },
                            fontSize = 18.sp,
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                isAr -> "اختر العناصر لإضافة +1 نقطة لكل عنصر"
                                isFr -> "Sélectionnez les critères (+1 pt chacun)"
                                else -> "Tap items below (+1 pt per criterion)"
                            },
                            fontSize = 11.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(surfaceElevated)
                            .border(1.dp, palette.cardBorder, CircleShape)
                            .testTag("close_score_category_popup_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cancel),
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Hero Score Summary Card + Circular Ring + Quick Select-All / Clear
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(surfaceElevated)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(52.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 4.2.dp.toPx()
                            drawCircle(
                                color = palette.dividerColor,
                                style = Stroke(width = strokeW)
                            )
                            if (progressFraction > 0.005f) {
                                drawArc(
                                    color = accent,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progressFraction,
                                    useCenter = false,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Text(
                            text = "${selectedButtons.size}/${buttons.size}",
                            fontSize = 11.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            color = palette.inkPrimary
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = when {
                                isAr -> "مجموع نقاط $categoryKey"
                                isFr -> "Total $categoryKey"
                                else -> "$categoryKey Total Score"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = scoreDisplayText,
                                fontSize = 26.sp,
                                fontFamily = PlayfairDisplay,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkPrimary
                            )
                            Text(
                                text = if (isLegacyManual) {
                                    when {
                                        isAr -> "قيمة سابقة"
                                        isFr -> "ancien"
                                        else -> "legacy"
                                    }
                                } else {
                                    when {
                                        isAr -> "نقاط"
                                        isFr -> "pts"
                                        else -> "pts"
                                    }
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkMuted,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(if (allSelected) palette.ctaBackground else palette.sagePillBg)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, true)
                                if (allSelected) {
                                    buttons.filter { it in selectedButtons }.forEach(onToggleButton)
                                } else {
                                    buttons.filter { it !in selectedButtons }.forEach(onToggleButton)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (allSelected) {
                                when {
                                    isAr -> "مسح"
                                    isFr -> "Effacer"
                                    else -> "Clear"
                                }
                            } else {
                                when {
                                    isAr -> "الكل"
                                    isFr -> "Tout"
                                    else -> "All"
                                }
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = if (allSelected) palette.ctaContent else palette.sagePillText,
                            maxLines = 1
                        )
                    }
                }

                // Symmetrical 2-Column Interactive Grid of Criteria Tiles
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                        .verticalScroll(popupScroll),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    buttons.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { label ->
                                val isSelected = label in selectedButtons
                                ScoreCriterionTile(
                                    categoryKey = categoryKey,
                                    label = label,
                                    isSelected = isSelected,
                                    accent = accent,
                                    currentLang = currentLang,
                                    isDarkTheme = isDarkTheme,
                                    onToggle = {
                                        HapticHelper.triggerActionHaptic(context, true)
                                        onToggleButton(label)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Primary Done Capsule CTA
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ctaBackground,
                        contentColor = palette.ctaContent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("btn_done_score_category_popup")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isAr -> "حفظ النقاط ($scoreDisplayText)"
                            isFr -> "Valider ($scoreDisplayText pts)"
                            else -> "Done ($scoreDisplayText pts)"
                        },
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        fontSize = 14.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreCriterionTile(
    categoryKey: String,
    label: String,
    isSelected: Boolean,
    accent: Color,
    currentLang: String,
    isDarkTheme: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val tagSlug = label.replace(Regex("\\s+"), "_")
    val targetBg = if (isSelected) palette.sagePillBg else palette.softSurface
    val targetBorder = if (isSelected) palette.sagePillText.copy(alpha = 0.55f) else palette.cardBorder
    val bgColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(160),
        label = "tile_bg_$tagSlug"
    )
    val borderColor by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = tween(160),
        label = "tile_border_$tagSlug"
    )

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(if (isSelected) 1.4.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("score_btn_${categoryKey.lowercase()}_$tagSlug"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    if (isSelected) palette.ctaBackground else palette.cardBackground
                )
                .border(1.dp, palette.cardBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Default.Check else Icons.Default.Add,
                contentDescription = if (isSelected) {
                    when (currentLang) {
                        "ar" -> "إزالة $label"
                        "fr" -> "Retirer $label"
                        else -> "Remove $label"
                    }
                } else {
                    when (currentLang) {
                        "ar" -> "إضافة $label"
                        "fr" -> "Ajouter $label"
                        else -> "Add $label"
                    }
                },
                tint = if (isSelected) palette.ctaContent else palette.inkSecondary,
                modifier = Modifier.size(15.dp)
            )
        }

        Text(
            text = label,
            fontSize = 12.5.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
            color = palette.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (isSelected) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.cardBackground)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "+1",
                    fontSize = 10.5.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
        }
    }
}
