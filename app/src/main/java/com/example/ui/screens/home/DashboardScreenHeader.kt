package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.SortOrder
import com.example.util.HapticHelper

@Composable
internal fun DashboardHeaderAndControls(
    searchQuery: String,
    sortOrder: SortOrder,
    sortLabel: String,
    sortMenuExpanded: Boolean,
    activeFilterCount: Int,
    isGridView: Boolean,
    isDashboardOpen: Boolean,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    isHapticFeedbackEnabled: Boolean,
    palette: RecordsDirectoryPalette,
    glassSurfaceBrush: Brush,
    glassRimBrush: Brush,
    tealAccent: Color,
    onNavigateBack: (() -> Unit)?,
    onAddClick: () -> Unit,
    onOpenDashboard: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSortMenuExpandedChange: (Boolean) -> Unit,
    onSortOrderSelected: (SortOrder) -> Unit,
    onOpenFilters: () -> Unit,
    onSetGridView: (Boolean) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Preserved Subheader Row: (<- Home | Records | Overview button)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (onNavigateBack != null) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(glassSurfaceBrush)
                            .border(1.dp, glassRimBrush, RoundedCornerShape(14.dp))
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                onNavigateBack()
                            }
                            .padding(horizontal = 12.dp)
                            .testTag("records_back_to_home_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (isAr) "العودة إلى Home" else "Back to Home",
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Home",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkPrimary
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                onAddClick()
                            }
                            .testTag("records_header_add_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(glassSurfaceBrush)
                                .border(1.dp, glassRimBrush, RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.nav_entry),
                                tint = tealAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.nav_dashboard),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlayfairDisplay,
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                        onOpenDashboard()
                    }
                    .testTag("records_dashboard_btn"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDashboardOpen) {
                                tealAccent.copy(alpha = if (isDarkTheme) 0.22f else 0.14f)
                            } else {
                                if (isDarkTheme) Color(0xE8141B22) else palette.cardBackground
                            }
                        )
                        .border(
                            width = 1.dp,
                            brush = if (isDashboardOpen) {
                                Brush.verticalGradient(listOf(tealAccent, tealAccent.copy(alpha = 0.5f)))
                            } else {
                                glassRimBrush
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Dashboard,
                        contentDescription = stringResource(R.string.records_dashboard_window_title),
                        tint = if (isDashboardOpen) tealAccent else palette.inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // 2. Dark Translucent Liquid Glass Search Field
        val searchContainerColor = if (isDarkTheme) Color(0xDC0F151B) else palette.cardBackground
        val searchUnfocusedBorder = if (isDarkTheme) Color.White.copy(alpha = 0.11f) else palette.cardBorder
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_input"),
            placeholder = {
                Text(
                    text = stringResource(R.string.search_hint),
                    color = palette.inkMuted,
                    fontSize = 13.sp,
                    fontFamily = PlusJakartaSans,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = tealAccent,
                    modifier = Modifier.size(19.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = onClearSearch,
                        modifier = Modifier.testTag("clear_search_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = palette.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tealAccent.copy(alpha = 0.72f),
                unfocusedBorderColor = searchUnfocusedBorder,
                focusedContainerColor = searchContainerColor,
                unfocusedContainerColor = searchContainerColor,
                focusedTextColor = palette.inkPrimary,
                unfocusedTextColor = palette.inkPrimary,
                cursorColor = tealAccent
            )
        )

        // 3. Clean Unified Control Row: [ Sort: Score v ] [ Filters • N ] .... [ List | Grid ]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Compact Sort Selector Pill
                Box(modifier = Modifier.weight(1f, fill = false)) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(glassSurfaceBrush)
                            .border(1.dp, glassRimBrush, RoundedCornerShape(12.dp))
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                onSortMenuExpandedChange(true)
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("records_sort_pill"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = when {
                                isAr -> "ترتيب:"
                                isFr -> "Tri:"
                                else -> "Sort:"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = sortLabel,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { onSortMenuExpandedChange(false) }
                    ) {
                        val options = listOf(
                            SortOrder.NAME_ASC to (if (isAr) "الاسم (أ-ي)" else "Name (A–Z)"),
                            SortOrder.SCORE_DESC to (if (isAr) "أعلى نقاط" else "Highest Score"),
                            SortOrder.STRIKES_DESC to (if (isAr) "الأكثر ضربات" else "Most Strikes"),
                            SortOrder.BOOST_DESC to (if (isAr) "أعلى تعزيز" else "Highest Boost"),
                            SortOrder.SIZE_DESC to (if (isAr) "أكبر حجم" else "Largest Size"),
                            SortOrder.STATUS_ASC to when {
                                isAr -> "الحالة (النشط أولاً)"
                                isFr -> "Statut (Actif d'abord)"
                                else -> "Status (Active first)"
                            }
                        )
                        options.forEach { (order, title) ->
                            DropdownMenuItem(
                                modifier = Modifier.testTag("sort_option_${order.name}"),
                                text = {
                                    Text(
                                        text = title,
                                        fontWeight = if (sortOrder == order) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sortOrder == order) tealAccent else palette.inkPrimary
                                    )
                                },
                                onClick = {
                                    onSortOrderSelected(order)
                                    onSortMenuExpandedChange(false)
                                }
                            )
                        }
                    }
                }

                // Single Unified Filters Liquid Glass Button
                RecordsUnifiedFilterButton(
                    activeFilterCount = activeFilterCount,
                    palette = palette,
                    isDarkTheme = isDarkTheme,
                    isAr = isAr,
                    isFr = isFr,
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                        onOpenFilters()
                    }
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Segmented List | Grid Layout Switcher
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(glassSurfaceBrush)
                    .border(1.dp, glassRimBrush, RoundedCornerShape(50)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeToggleFill = tealAccent.copy(alpha = if (isDarkTheme) 0.18f else 0.12f)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .background(if (!isGridView) activeToggleFill else Color.Transparent)
                        .clickable {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onSetGridView(false)
                        }
                        .testTag("records_view_list_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                        contentDescription = if (isAr) "عرض القائمة" else "List view",
                        tint = if (!isGridView) tealAccent else palette.inkMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(if (isDarkTheme) Color.White.copy(alpha = 0.12f) else palette.cardBorder)
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .background(if (isGridView) activeToggleFill else Color.Transparent)
                        .clickable {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onSetGridView(true)
                        }
                        .testTag("records_view_grid_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = if (isAr) "عرض الشبكة" else "Grid view",
                        tint = if (isGridView) tealAccent else palette.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
