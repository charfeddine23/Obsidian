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
import com.example.ui.theme.DayRose
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PlusJakartaSans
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = if (isDarkTheme) 0.18f else 0.12f))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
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
                style = MaterialTheme.typography.titleSmall,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
    val surfaceBg = if (isDarkTheme) Color(0xFF0E1729) else Color(0xFFF8FAFC)
    val borderColor = if (isRowEditing) {
        accentCyan.copy(alpha = 0.85f)
    } else {
        accentEmerald.copy(alpha = if (isDarkTheme) 0.36f else 0.45f)
    }
    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled
    val roseAccent = if (isDarkTheme) NeonRose else DayRose

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = if (isRowEditing) accentCyan else accentEmerald,
                        isDarkTheme = isDarkTheme,
                        isInnerPanel = true,
                        cornerRadiusOverrideDp = 14.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(surfaceBg)
                        .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                }
            )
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
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PlusJakartaSans,
                    fontSize = 13.sp,
                    color = accentCyan,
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
                    fontSize = 12.sp,
                    color = accentEmerald,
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
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isDarkTheme) Color(0x16FFFFFF) else Color(0xFFE2E8F0))
                        .testTag("dec_historical_year_$year")
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = if (isAr) "إنقاص" else "Decrease",
                        tint = if (count > 1) accentCyan else accentCyan.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isDarkTheme) Color(0x16FFFFFF) else Color(0xFFE2E8F0))
                        .testTag("inc_historical_year_$year")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = if (isAr) "زيادة" else "Increase",
                        tint = accentEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onToggleEdit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isRowEditing) accentCyan.copy(alpha = 0.22f)
                            else if (isDarkTheme) Color(0x16FFFFFF) else Color(0xFFE2E8F0)
                        )
                        .testTag("edit_historical_year_$year")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = if (isAr) "تعديل" else "Edit",
                        tint = accentCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(roseAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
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
            val inlineCustomGlass = com.example.ui.theme.LocalLiquidGlassConfig.current.customGlassEnabled
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (inlineCustomGlass) {
                            Modifier.liquidGlassSurface(
                                accentColor = accentCyan,
                                isDarkTheme = isDarkTheme,
                                isInnerPanel = true,
                                cornerRadiusOverrideDp = 12.dp
                            )
                        } else {
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDarkTheme) Color(0xFF09101E) else Color(0xFFF1F5F9))
                        }
                    )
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
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentCyan,
                            unfocusedBorderColor = accentCyan.copy(alpha = 0.35f)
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
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentEmerald,
                            unfocusedBorderColor = accentEmerald.copy(alpha = 0.35f)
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
                        shape = RoundedCornerShape(10.dp),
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
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentEmerald,
                            contentColor = Color(0xFF031712)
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
    val hasActivePoints = selectedCount > 0 || isLegacyManual
    val fillFraction = if (isLegacyManual) 1f else (selectedCount.toFloat() / maxCount.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = fillFraction,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "trigger_fill_$categoryKey"
    )
    val cardBg = when {
        hasActivePoints -> accent.copy(alpha = if (isDarkTheme) 0.16f else 0.11f)
        isDarkTheme -> Color(0xFF0E1729)
        else -> Color(0xFFF8FAFC)
    }
    val cardBorder = accent.copy(alpha = if (hasActivePoints) 0.72f else 0.28f)
    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = accent,
                        isDarkTheme = isDarkTheme,
                        isButton = true,
                        selected = hasActivePoints,
                        isInnerPanel = true,
                        cornerRadiusOverrideDp = 16.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .border(if (hasActivePoints) 1.4.dp else 1.dp, cardBorder, RoundedCornerShape(16.dp))
                }
            )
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
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val panelBg = if (isDarkTheme) Color(0xFF0A1222) else Color(0xFFFFFFFF)
    val surfaceElevated = if (isDarkTheme) Color(0xFF111C33) else Color(0xFFF1F5F9)
    val accentLuminance = accent.red * 0.299f + accent.green * 0.587f + accent.blue * 0.114f
    val solidButtonContentColor = if (accentLuminance > 0.45f) Color(0xFF04141F) else Color.White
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
            .background(Color.Black.copy(alpha = 0.72f))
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
                    elevation = 28.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = accent.copy(alpha = 0.30f),
                    spotColor = accent.copy(alpha = 0.28f)
                )
                .clip(RoundedCornerShape(26.dp))
                .background(panelBg)
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lerp(panelBg, accent, if (isDarkTheme) 0.08f else 0.04f),
                                panelBg
                            )
                        )
                    )
                    drawLine(
                        color = if (isDarkTheme) Color(0xFF283754) else Color(0xFFE2E8F0),
                        start = Offset(28.dp.toPx(), 1.dp.toPx()),
                        end = Offset(size.width - 28.dp.toPx(), 1.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx()
                    )
                }
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            lerp(panelBg, accent, 0.78f),
                            lerp(panelBg, accent, 0.30f)
                        )
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(18.dp)
                .testTag("score_category_popup_dialog")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Clean Top Header (100% opaque)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        lerp(panelBg, accent, if (isDarkTheme) 0.28f else 0.16f),
                                        lerp(panelBg, accent, if (isDarkTheme) 0.14f else 0.08f)
                                    )
                                )
                            )
                            .border(1.2.dp, lerp(panelBg, accent, 0.72f), RoundedCornerShape(14.dp)),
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
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = categoryKey,
                                fontSize = 15.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Black,
                                color = accent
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
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            .background(if (isDarkTheme) Color(0xFF172238) else Color(0xFFE2E8F0))
                            .border(
                                1.dp,
                                if (isDarkTheme) Color(0xFF283754) else Color(0xFFCBD5E1),
                                CircleShape
                            )
                            .testTag("close_score_category_popup_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cancel),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // 2. Hero Score Summary Card + Circular Ring + Quick Select-All / Clear (100% opaque)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    lerp(panelBg, accent, if (isDarkTheme) 0.18f else 0.11f),
                                    surfaceElevated
                                )
                            )
                        )
                        .border(1.dp, lerp(panelBg, accent, 0.42f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Animated Progress Ring
                    Box(
                        modifier = Modifier.size(52.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 4.2.dp.toPx()
                            drawCircle(
                                color = accent.copy(alpha = if (isDarkTheme) 0.18f else 0.14f),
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
                            fontWeight = FontWeight.Black,
                            color = accent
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = scoreDisplayText,
                                fontSize = 26.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Black,
                                color = accent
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
                                color = accent.copy(alpha = 0.85f),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }

                    // One-tap Select All / Clear All control (100% opaque)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                lerp(
                                    surfaceElevated,
                                    accent,
                                    when {
                                        allSelected -> if (isDarkTheme) 0.28f else 0.20f
                                        isDarkTheme -> 0.18f
                                        else -> 0.13f
                                    }
                                )
                            )
                            .border(0.9.dp, lerp(surfaceElevated, accent, 0.55f), RoundedCornerShape(10.dp))
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, true)
                                if (allSelected) {
                                    buttons.filter { it in selectedButtons }.forEach(onToggleButton)
                                } else {
                                    buttons.filter { it !in selectedButtons }.forEach(onToggleButton)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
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
                            fontWeight = FontWeight.ExtraBold,
                            color = accent,
                            maxLines = 1
                        )
                    }
                }

                // 3. Symmetrical 2-Column Interactive Grid of Criteria Tiles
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

                // 4. Primary Done CTA (100% solid opaque button)
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = solidButtonContentColor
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
                        fontWeight = FontWeight.ExtraBold,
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
    val tagSlug = label.replace(Regex("\\s+"), "_")
    val baseTileSurface = if (isDarkTheme) Color(0xFF111B30) else Color(0xFFF1F5F9)
    val targetBg = when {
        isSelected -> lerp(baseTileSurface, accent, if (isDarkTheme) 0.24f else 0.14f)
        else -> baseTileSurface
    }
    val targetBorder = when {
        isSelected -> lerp(baseTileSurface, accent, 0.88f)
        isDarkTheme -> Color(0xFF23324D)
        else -> Color(0xFFCBD5E1)
    }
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

    val accentLuminance = accent.red * 0.299f + accent.green * 0.587f + accent.blue * 0.114f
    val selectedIconTint = if (accentLuminance > 0.45f) Color(0xFF04141F) else Color.White
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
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
                    if (isSelected) accent
                    else if (isDarkTheme) Color(0xFF1D2B45) else Color(0xFFE2E8F0)
                ),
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
                tint = if (isSelected) selectedIconTint else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
        }

        Text(
            text = label,
            fontSize = 12.5.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (isSelected) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(lerp(bgColor, accent, if (isDarkTheme) 0.24f else 0.16f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "+1",
                    fontSize = 10.5.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Black,
                    color = accent
                )
            }
        }
    }
}
