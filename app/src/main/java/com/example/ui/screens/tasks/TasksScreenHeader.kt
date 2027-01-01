package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.roadmap.TaskItem
import com.example.data.roadmap.TaskPeriod
import com.example.data.roadmap.TaskPools
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette

@Composable
internal fun TasksPeriodSegmentedBar(
    selectedTaskPeriod: TaskPeriod,
    dailyTasks: List<TaskItem>,
    weeklyTasks: List<TaskItem>,
    monthlyTasks: List<TaskItem>,
    yearlyTasks: List<TaskItem>,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    onSelectPeriod: (TaskPeriod) -> Unit,
    onMeasuredHeight: (Int) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { onMeasuredHeight(it.height) }
            .padding(top = 4.dp, bottom = 10.dp)
            .clip(RoundedCornerShape(50))
            .background(palette.cardBackground)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
            .padding(4.dp)
    ) {
        val segmentWidth = ((maxWidth - 12.dp) / 4f).coerceAtLeast(72.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PeriodFilterChip(
                label = if (isAr) "اليومية" else if (isFr) "Jour" else "Daily",
                isSelected = selectedTaskPeriod == TaskPeriod.DAILY,
                hasReadyTask = dailyTasks.any { it.isReadyToClaim },
                accentColor = palette.verifiedEmerald,
                isDarkTheme = isDarkTheme,
                modifier = Modifier.width(segmentWidth),
                onClick = { onSelectPeriod(TaskPeriod.DAILY) }
            )
            PeriodFilterChip(
                label = if (isAr) "الأسبوعية" else if (isFr) "Semaine" else "Weekly",
                isSelected = selectedTaskPeriod == TaskPeriod.WEEKLY,
                hasReadyTask = weeklyTasks.any { it.isReadyToClaim },
                accentColor = palette.verifiedEmerald,
                isDarkTheme = isDarkTheme,
                modifier = Modifier.width(segmentWidth),
                onClick = { onSelectPeriod(TaskPeriod.WEEKLY) }
            )
            PeriodFilterChip(
                label = if (isAr) "الشهرية" else if (isFr) "Mois" else "Monthly",
                isSelected = selectedTaskPeriod == TaskPeriod.MONTHLY,
                hasReadyTask = monthlyTasks.any { it.isReadyToClaim },
                accentColor = palette.verifiedEmerald,
                isDarkTheme = isDarkTheme,
                modifier = Modifier.width(segmentWidth),
                onClick = { onSelectPeriod(TaskPeriod.MONTHLY) }
            )
            PeriodFilterChip(
                label = if (isAr) "الأبدية" else if (isFr) "Éternel" else "Eternal",
                isSelected = selectedTaskPeriod == TaskPeriod.YEARLY,
                hasReadyTask = yearlyTasks.any { it.isReadyToClaim },
                accentColor = palette.amberAccent,
                isDarkTheme = isDarkTheme,
                modifier = Modifier
                    .width(segmentWidth)
                    .testTag("period_chip_eternal"),
                onClick = { onSelectPeriod(TaskPeriod.YEARLY) }
            )
        }
    }
}

@Composable
internal fun TasksEternalGoalsHeaderCard(
    visible: Boolean,
    yearlyTasks: List<TaskItem>,
    everlastingFilter: Int,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    onSelectFilter: (Int) -> Unit,
    onOpenLedger: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(
            expandFrom = Alignment.Top,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        ) + fadeIn(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)),
        exit = shrinkVertically(
            shrinkTowards = Alignment.Top,
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
        ) + fadeOut(animationSpec = tween(durationMillis = 150, easing = FastOutLinearInEasing)),
        label = "eternal_goals_header_visibility"
    ) {
        val readyEternalCount = yearlyTasks.count { it.isReadyToClaim }
        val claimedEternalCount = (TaskPools.ALL_EVERLASTING_TASKS.size - yearlyTasks.size).coerceAtLeast(0)
        val totalEternal = TaskPools.ALL_EVERLASTING_TASKS.size.coerceAtLeast(1)
        val progressFraction = (claimedEternalCount.toFloat() / totalEternal.toFloat()).coerceIn(0f, 1f)

        EditorialSectionCard(
            palette = palette,
            cornerRadius = 22.dp,
            contentPadding = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .testTag("eternal_goals_header")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAr) "الأهداف الأبدية (${yearlyTasks.size})" else "Eternal Goals (${yearlyTasks.size})",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = when {
                                isAr -> "بلا حد زمني • تُحفظ في الدفتر عند جمعها"
                                isFr -> "Sans limite • Transférées au Registre"
                                else -> "No time limit • Saved to Ledger on collect"
                            },
                            fontSize = 11.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.sagePillBg)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                            .clickable(onClick = onOpenLedger)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isAr) "الدفتر: $claimedEternalCount/$totalEternal" else "Ledger: $claimedEternalCount/$totalEternal",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.sagePillText
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.softSurface)
                        .border(0.5.dp, palette.cardBorder, RoundedCornerShape(50))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.amberAccent)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChipTiny(
                        label = if (isAr) "الكل (${yearlyTasks.size})" else "All (${yearlyTasks.size})",
                        selected = everlastingFilter == 0,
                        isDarkTheme = isDarkTheme,
                        onClick = { onSelectFilter(0) }
                    )
                    FilterChipTiny(
                        label = if (isAr) "جاهزة ($readyEternalCount)" else "Ready ($readyEternalCount)",
                        selected = everlastingFilter == 1,
                        isDarkTheme = isDarkTheme,
                        onClick = { onSelectFilter(1) }
                    )
                    FilterChipTiny(
                        label = if (isAr) "جارية (${yearlyTasks.size - readyEternalCount})" else "Active (${yearlyTasks.size - readyEternalCount})",
                        selected = everlastingFilter == 2,
                        isDarkTheme = isDarkTheme,
                        onClick = { onSelectFilter(2) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun TasksHubTabDock(
    selectedTab: Int,
    topPadding: Dp,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    onSelectTab: (Int) -> Unit,
    onMeasuredHeight: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { onMeasuredHeight(it.height) }
            .padding(
                top = topPadding,
                start = 16.dp,
                end = 16.dp,
                bottom = 6.dp
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(palette.cardBackground)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TasksHubPillTabButton(
                label = stringResource(R.string.nav_tasks),
                icon = Icons.Default.TaskAlt,
                selected = selectedTab == 0,
                isDarkTheme = isDarkTheme,
                onClick = { onSelectTab(0) },
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("tasks_hub_tab_tasks")
            )
            TasksHubPillTabButton(
                label = when {
                    isAr -> "دفتر المهام"
                    isFr -> "Registre"
                    else -> "Tasks Ledger"
                },
                icon = Icons.AutoMirrored.Filled.MenuBook,
                selected = selectedTab == 1,
                isDarkTheme = isDarkTheme,
                onClick = { onSelectTab(1) },
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("tasks_hub_tab_ledger")
            )
            TasksHubPillTabButton(
                label = when {
                    isAr -> "سجل XP"
                    isFr -> "Journaux XP"
                    else -> "Xp Logs"
                },
                icon = Icons.Default.History,
                selected = selectedTab == 2,
                isDarkTheme = isDarkTheme,
                onClick = { onSelectTab(2) },
                modifier = Modifier
                    .weight(1.0f)
                    .testTag("tasks_hub_tab_xp_logs")
            )
        }
    }
}

@Composable
private fun TasksHubPillTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.ctaBackground else Color.Transparent,
        animationSpec = tween(160),
        label = "tasks_pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.ctaContent else palette.inkSecondary,
        animationSpec = tween(160),
        label = "tasks_pill_content"
    )

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
