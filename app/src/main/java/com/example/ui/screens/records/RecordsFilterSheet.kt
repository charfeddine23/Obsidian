package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.RecordStatusFilter
import com.example.util.HapticHelper
import com.example.ui.theme.CosmicDarkSheet
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayGlassBg
import com.example.ui.theme.DayGlassSurfaceElevated
import com.example.ui.theme.GlassDarkBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald

@Composable
internal fun RecordsUnifiedFilterButton(
    activeFilterCount: Int,
    palette: RecordsDirectoryPalette,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasActive = activeFilterCount > 0
    val accentColor = if (isDarkTheme) NeonCyan else palette.emeraldAccent
    val bgBrush = rememberObsidianGlassSurfaceBrush(isDarkTheme)
    val rimBrush = remember(hasActive, isDarkTheme, palette, accentColor) {
        if (hasActive) {
            Brush.verticalGradient(
                listOf(
                    accentColor.copy(alpha = 0.65f),
                    accentColor.copy(alpha = 0.32f)
                )
            )
        } else if (isDarkTheme) {
            Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = 0.12f),
                0.45f to GlassDarkBorder.copy(alpha = 0.85f),
                1.0f to Color.White.copy(alpha = 0.04f)
            )
        } else {
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.95f), palette.cardBorder)
            )
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 540f),
        label = "records_filter_btn_scale"
    )
    val shape = RoundedCornerShape(12.dp)
    val labelText = when {
        hasActive -> when {
            isAr -> "تصفية • $activeFilterCount"
            isFr -> "Filtres • $activeFilterCount"
            else -> "Filters • $activeFilterCount"
        }
        isAr -> "تصفية"
        isFr -> "Filtres"
        else -> "Filters"
    }

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .graphicsLayer {
                if (scale != 1f) {
                    scaleX = scale
                    scaleY = scale
                }
            }
            .clip(shape)
            .background(bgBrush)
            .then(
                if (hasActive) {
                    Modifier.background(accentColor.copy(alpha = if (isDarkTheme) 0.12f else 0.08f))
                } else {
                    Modifier
                }
            )
            .border(1.dp, rimBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("records_filters_btn"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.FilterList,
            contentDescription = labelText,
            tint = if (hasActive) accentColor else palette.inkSecondary,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = labelText,
            fontSize = 12.5.sp,
            fontWeight = if (hasActive) FontWeight.Bold else FontWeight.SemiBold,
            fontFamily = PlusJakartaSans,
            color = if (hasActive && isDarkTheme) Color(0xFFF8FAFC) else palette.inkPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        if (hasActive) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun RecordsFilterModalSheet(
    currentFilterType: String,
    currentStatusFilter: RecordStatusFilter,
    typeCounts: List<Pair<String, Int>>,
    statusCounts: List<Triple<RecordStatusFilter, String, Color>>,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    isHapticEnabled: Boolean,
    palette: RecordsDirectoryPalette,
    onApply: (String, RecordStatusFilter) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draftType by remember(currentFilterType) { mutableStateOf(currentFilterType) }
    var draftStatus by remember(currentStatusFilter) { mutableStateOf(currentStatusFilter) }

    val draftActiveCount = (if (draftType != "ALL") 1 else 0) +
        (if (draftStatus != RecordStatusFilter.ALL) 1 else 0)

    val accentColor = if (isDarkTheme) NeonCyan else palette.emeraldAccent
    val sheetContainerColor = if (isDarkTheme) CosmicDarkSheet else DayGlassBg
    val sectionBg = if (isDarkTheme) Color(0xFF141B22) else Color.White
    val sectionBorder = if (isDarkTheme) Color.White.copy(alpha = 0.09f) else palette.cardBorder

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetContainerColor,
        contentColor = palette.inkPrimary,
        scrimColor = Color.Black.copy(alpha = if (isDarkTheme) 0.68f else 0.36f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = if (isDarkTheme) Color.White.copy(alpha = 0.24f) else palette.cardBorder
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .testTag("records_filters_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when {
                            isAr -> "تصفية السجلات"
                            isFr -> "Filtrer les dossiers"
                            else -> "Filter Records"
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary
                    )
                    Text(
                        text = when {
                            draftActiveCount > 0 -> when {
                                isAr -> "$draftActiveCount فلاتر نشطة"
                                isFr -> "$draftActiveCount filtre(s) actif(s)"
                                else -> "$draftActiveCount active filter${if (draftActiveCount > 1) "s" else ""}"
                            }
                            isAr -> "تحديد الفئة وحالة الخريطة"
                            isFr -> "Catégorie, statut et carte"
                            else -> "Select category and activity status"
                        },
                        fontSize = 12.sp,
                        fontFamily = PlusJakartaSans,
                        color = if (draftActiveCount > 0) accentColor else palette.inkSecondary
                    )
                }

                AnimatedVisibility(
                    visible = draftActiveCount > 0 || currentFilterType != "ALL" || currentStatusFilter != RecordStatusFilter.ALL,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accentColor.copy(alpha = 0.14f))
                            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                draftType = "ALL"
                                draftStatus = RecordStatusFilter.ALL
                                onReset()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("records_filters_clear_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                isAr -> "مسح الكل"
                                isFr -> "Effacer"
                                else -> "Clear All"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = accentColor
                        )
                    }
                }
            }

            HorizontalDivider(color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else palette.cardBorder)

            // Category Section (ALL / M / G / TS / FG)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(sectionBg)
                    .border(1.dp, sectionBorder, RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when {
                        isAr -> "الفئة"
                        isFr -> "Catégorie"
                        else -> "Category"
                    },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkSecondary
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    typeCounts.forEach { (opt, count) ->
                        val isSelected = draftType == opt
                        val pillLabel = if (opt == "ALL") stringResource(R.string.filter_all) else opt
                        FilterSheetOptionChip(
                            label = pillLabel,
                            countText = "$count",
                            dotColor = null,
                            isSelected = isSelected,
                            accentColor = accentColor,
                            isDarkTheme = isDarkTheme,
                            palette = palette,
                            testTag = "filter_chip_$opt",
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                draftType = if (isSelected && opt != "ALL") "ALL" else opt
                            }
                        )
                    }
                }
            }

            // Status / Map Section (All / Active / Dormant / No Map)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(sectionBg)
                    .border(1.dp, sectionBorder, RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when {
                        isAr -> "الحالة والموقع"
                        isFr -> "Statut & Carte"
                        else -> "Status & Map"
                    },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkSecondary
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    statusCounts.forEach { (opt, label, dotColor) ->
                        val isSelected = draftStatus == opt
                        FilterSheetOptionChip(
                            label = label,
                            countText = null,
                            dotColor = dotColor,
                            isSelected = isSelected,
                            accentColor = accentColor,
                            isDarkTheme = isDarkTheme,
                            palette = palette,
                            testTag = "status_filter_${opt.name}",
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                draftStatus = if (isSelected && opt != RecordStatusFilter.ALL) {
                                    RecordStatusFilter.ALL
                                } else {
                                    opt
                                }
                            }
                        )
                    }
                }
            }

            // Bottom Actions: Reset | Apply
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(sectionBg)
                        .border(1.dp, sectionBorder, RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button) {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            draftType = "ALL"
                            draftStatus = RecordStatusFilter.ALL
                            onReset()
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("records_filters_reset_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = when {
                                isAr -> "إعادة ضبط"
                                isFr -> "Réinitialiser"
                                else -> "Reset"
                            },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkPrimary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1.35f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (isDarkTheme) {
                                    listOf(NeonEmerald, NeonCyan)
                                } else {
                                    listOf(palette.emeraldAccent, DayCyan)
                                }
                            )
                        )
                        .drawBehind {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.14f),
                                radius = size.maxDimension * 0.55f,
                                center = Offset(size.width * 0.2f, 0f)
                            )
                        }
                        .clickable(role = Role.Button) {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            onApply(draftType, draftStatus)
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("records_filters_apply_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(0xFF071315),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                isAr -> "تطبيق"
                                isFr -> "Appliquer"
                                else -> "Apply"
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = Color(0xFF071315)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterSheetOptionChip(
    label: String,
    countText: String?,
    dotColor: Color?,
    isSelected: Boolean,
    accentColor: Color,
    isDarkTheme: Boolean,
    palette: RecordsDirectoryPalette,
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor = when {
        isSelected && isDarkTheme -> accentColor.copy(alpha = 0.18f)
        isSelected -> accentColor.copy(alpha = 0.14f)
        isDarkTheme -> Color(0xFF1A232D)
        else -> DayGlassSurfaceElevated
    }
    val borderColor = when {
        isSelected -> accentColor.copy(alpha = 0.72f)
        isDarkTheme -> Color.White.copy(alpha = 0.10f)
        else -> palette.cardBorder
    }

    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontFamily = PlusJakartaSans,
            color = if (isSelected) {
                if (isDarkTheme) Color(0xFFF8FAFC) else palette.inkPrimary
            } else {
                palette.inkSecondary
            },
            maxLines = 1
        )
        if (countText != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (isSelected) accentColor.copy(alpha = 0.24f) else palette.surfaceSubtle
                    )
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = countText,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = if (isSelected) accentColor else palette.inkMuted
                )
            }
        }
    }
}
