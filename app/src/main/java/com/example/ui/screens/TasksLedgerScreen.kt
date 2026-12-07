package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.TaskLedgerEntry
import com.example.data.roadmap.TaskPeriod
import com.example.ui.components.LedgerTaskCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NeonAqua
import com.example.ui.components.RoadmapAmbientBackground
import com.example.ui.components.TopFrostedLiquidGlassVeil
import com.example.ui.components.WarmFireOrange
import com.example.ui.components.edgeFadeInBlur
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayGlassSurface
import com.example.ui.theme.DayGlassSurfaceElevated
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.DayTextSecondary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import kotlinx.coroutines.delay

@Composable
fun TasksLedgerContent(
    viewModel: IndividualViewModel,
    topHeaderClearanceDp: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val dailyTasks by viewModel.dailyTasks.collectAsStateWithLifecycle()
    val weeklyTasks by viewModel.weeklyTasks.collectAsStateWithLifecycle()
    val monthlyTasks by viewModel.monthlyTasks.collectAsStateWithLifecycle()
    val yearlyTasks by viewModel.yearlyTasks.collectAsStateWithLifecycle()
    val completedTaskIds by viewModel.completedTaskIds.collectAsStateWithLifecycle()
    val completedTaskTimestamps by viewModel.completedTaskTimestamps.collectAsStateWithLifecycle()

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        viewModel.refreshTaskCycles()
        while (true) {
            val tick = System.currentTimeMillis()
            nowMillis = tick
            val expired = (viewModel.dailyTasks.value + viewModel.weeklyTasks.value + viewModel.monthlyTasks.value)
                .any { it.unlockAtMillis in 1L..tick }
            if (expired) {
                viewModel.refreshTaskCycles()
            }
            delay(1000L)
        }
    }

    val entries = remember(
        dailyTasks,
        weeklyTasks,
        monthlyTasks,
        yearlyTasks,
        completedTaskIds,
        completedTaskTimestamps
    ) {
        RoadmapManager.getTasksLedgerSnapshot()
    }

    val completedCount = remember(entries) { entries.count { it.task.isCompleted } }
    val uncompletedCount = entries.size - completedCount

    // 0 = الكل (All), 1 = منجزة (Completed), 2 = غير منجزة (Uncompleted)
    var statusFilter by remember { mutableIntStateOf(0) }
    // null = الكل (All), or specific TaskPeriod
    var periodFilter by remember { mutableStateOf<TaskPeriod?>(null) }

    val filteredEntries = remember(entries, statusFilter, periodFilter) {
        entries.filter { entry ->
            val task = entry.task
            val matchesStatus = when (statusFilter) {
                1 -> task.isCompleted
                2 -> !task.isCompleted
                else -> true
            }
            val matchesPeriod = when (periodFilter) {
                null -> true
                TaskPeriod.YEARLY, TaskPeriod.EVERLASTING ->
                    task.period == TaskPeriod.YEARLY || task.period == TaskPeriod.EVERLASTING
                else -> task.period == periodFilter
            }
            matchesStatus && matchesPeriod
        }.sortedWith(
            compareBy<TaskLedgerEntry> { !it.task.isReadyToClaim }
                .thenBy { !it.task.isCompleted }
                .thenByDescending { it.completedAtMillis ?: 0L }
                .thenByDescending { it.task.currentCount }
                .thenBy { it.task.period.ordinal }
                .thenBy { it.task.difficultyTier }
                .thenBy { it.task.xpBounty }
        )
    }

    val darkenedEmeraldTone = if (isDarkTheme) NeonEmerald else Color(0xFF34D399)
    val darkenedCyanTone = if (isDarkTheme) NeonCyan else Color(0xFF38BDF8)
    val darkenedVioletTone = if (isDarkTheme) NeonViolet else Color(0xFFC084FC)
    val darkenedOrangeTone = if (isDarkTheme) WarmFireOrange else Color(0xFFFB923C)
    val darkenedAmberTone = if (isDarkTheme) NeonAmber else Color(0xFFFBBF24)
    val darkenedAquaTone = if (isDarkTheme) NeonAqua else Color(0xFF22D3EE)
    val mutedColor = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary

    val scaffoldPadding = LocalScaffoldContentPadding.current
    val density = LocalDensity.current
    var ledgerFilterHeightPx by remember { mutableIntStateOf(0) }
    val ledgerContentStartDp = if (ledgerFilterHeightPx > 0) {
        topHeaderClearanceDp + with(density) { ledgerFilterHeightPx.toDp() }
    } else {
        topHeaderClearanceDp + 116.dp
    }
    val ledgerTopFadeHeightDp = ledgerContentStartDp + 46.dp

    val dailyCount = remember(entries) { entries.count { it.task.period == TaskPeriod.DAILY } }
    val weeklyCount = remember(entries) { entries.count { it.task.period == TaskPeriod.WEEKLY } }
    val monthlyCount = remember(entries) { entries.count { it.task.period == TaskPeriod.MONTHLY } }
    val eternalCount = remember(entries) {
        entries.count { it.task.period == TaskPeriod.YEARLY || it.task.period == TaskPeriod.EVERLASTING }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("tasks_ledger_screen")
    ) {

        // 1. FULL-BLEED EXPANDED TASKS DISPLAY AREA (scrolls seamlessly behind Switch View + Period filters with frosted liquid glass fade)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .edgeFadeInBlur(
                    topHeight = ledgerTopFadeHeightDp,
                    bottomHeight = 0.dp,
                    blurRadius = 24.dp,
                    maxEdgeFraction = 0.55f
                )
        ) {
            if (filteredEntries.isEmpty()) {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(
                            top = ledgerContentStartDp + 14.dp,
                            start = 14.dp,
                            end = 14.dp
                        ),
                    shape = RoundedCornerShape(16.dp),
                    darkTheme = isDarkTheme
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = mutedColor,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = when {
                                isAr -> "لا توجد مهام مطابقة للتصفية الحالية"
                                isFr -> "Aucune mission ne correspond au filtre"
                                else -> "No tasks match the active filter"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = mutedColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("tasks_ledger_list"),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = ledgerContentStartDp + 6.dp,
                        bottom = scaffoldPadding.calculateBottomPadding() + 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(filteredEntries, key = { it.task.id }) { entry ->
                        LedgerTaskCard(
                            entry = entry,
                            nowMillis = nowMillis,
                            currentLang = currentLang,
                            isDarkTheme = isDarkTheme,
                            onClaimTask = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                viewModel.claimTaskReward(entry.task.id)
                            },
                            onLongPressToggle = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                viewModel.toggleTaskCompletionLedger(entry.task.id)
                            }
                        )
                    }
                }
            }
        }

        // Expanded frosted liquid-glass fade veil beneath Switch View & Daily/Weekly/Monthly/Eternal filters
        TopFrostedLiquidGlassVeil(
            height = ledgerTopFadeHeightDp,
            isDarkTheme = isDarkTheme,
            testTag = "ledger_expanded_fade_veil"
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(
                    start = 14.dp,
                    end = 14.dp,
                    top = topHeaderClearanceDp
                )
                .onSizeChanged { ledgerFilterHeightPx = it.height }
        ) {
            // 2. TWO SUMMARY CONTAINERS: Completed Tasks & Uncompleted Tasks
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LedgerCountContainer(
                    count = completedCount,
                    label = when {
                        isAr -> "المهام المنجزة"
                        isFr -> "Missions terminées"
                        else -> "Completed Tasks"
                    },
                    icon = Icons.Default.CheckCircle,
                    accentColor = darkenedEmeraldTone,
                    selected = statusFilter == 1,
                    isDarkTheme = isDarkTheme,
                    testTag = "ledger_stat_completed",
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        statusFilter = if (statusFilter == 1) 0 else 1
                    },
                    modifier = Modifier.weight(1f)
                )

                LedgerCountContainer(
                    count = uncompletedCount,
                    label = when {
                        isAr -> "المهام غير المنجزة"
                        isFr -> "Missions restantes"
                        else -> "Uncompleted Tasks"
                    },
                    icon = Icons.Default.HourglassTop,
                    accentColor = darkenedCyanTone,
                    selected = statusFilter == 2,
                    isDarkTheme = isDarkTheme,
                    testTag = "ledger_stat_uncompleted",
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        statusFilter = if (statusFilter == 2) 0 else 2
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // 3. PERIOD FILTER ROW: اليومية | الأسبوعية | الشهرية | الأبدية | الكل
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LedgerPeriodChip(
                    label = when {
                        isAr -> "اليومية ($dailyCount)"
                        isFr -> "Quotidiennes ($dailyCount)"
                        else -> "Daily ($dailyCount)"
                    },
                    selected = periodFilter == TaskPeriod.DAILY,
                    accentColor = darkenedCyanTone,
                    isDarkTheme = isDarkTheme,
                    testTag = "ledger_period_daily",
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        periodFilter = TaskPeriod.DAILY
                    }
                )
                LedgerPeriodChip(
                    label = when {
                        isAr -> "الأسبوعية ($weeklyCount)"
                        isFr -> "Hebdo ($weeklyCount)"
                        else -> "Weekly ($weeklyCount)"
                    },
                    selected = periodFilter == TaskPeriod.WEEKLY,
                    accentColor = darkenedVioletTone,
                    isDarkTheme = isDarkTheme,
                    testTag = "ledger_period_weekly",
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        periodFilter = TaskPeriod.WEEKLY
                    }
                )
                LedgerPeriodChip(
                    label = when {
                        isAr -> "الشهرية ($monthlyCount)"
                        isFr -> "Mensuelles ($monthlyCount)"
                        else -> "Monthly ($monthlyCount)"
                    },
                    selected = periodFilter == TaskPeriod.MONTHLY,
                    accentColor = darkenedOrangeTone,
                    isDarkTheme = isDarkTheme,
                    testTag = "ledger_period_monthly",
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        periodFilter = TaskPeriod.MONTHLY
                    }
                )
                LedgerPeriodChip(
                    label = when {
                        isAr -> "الأبدية ($eternalCount)"
                        isFr -> "Éternelles ($eternalCount)"
                        else -> "Eternal ($eternalCount)"
                    },
                    selected = periodFilter == TaskPeriod.YEARLY,
                    accentColor = darkenedAmberTone,
                    isDarkTheme = isDarkTheme,
                    testTag = "ledger_period_eternal",
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        periodFilter = TaskPeriod.YEARLY
                    }
                )
                LedgerPeriodChip(
                    label = when {
                        isAr -> "الكل (${entries.size})"
                        isFr -> "Toutes (${entries.size})"
                        else -> "All (${entries.size})"
                    },
                    selected = periodFilter == null,
                    accentColor = darkenedAquaTone,
                    isDarkTheme = isDarkTheme,
                    testTag = "ledger_period_all",
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        periodFilter = null
                    }
                )
            }
        }
    }
}

@Composable
private fun LedgerCountContainer(
    count: Int,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    selected: Boolean,
    isDarkTheme: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val darkenedBase = Color(0xFF050B18)
    val bgBrush = Brush.verticalGradient(
        listOf(
            accentColor.copy(alpha = if (selected) 0.28f else 0.14f).compositeOver(darkenedBase),
            if (isDarkTheme) Color(0xF0030712) else Color(0xED081020)
        )
    )
    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        isButton = true,
                        selected = selected,
                        isDarkened = true,
                        cornerRadiusOverrideDp = 14.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgBrush)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) accentColor else accentColor.copy(alpha = 0.52f),
                            shape = RoundedCornerShape(14.dp)
                        )
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$count",
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PlusJakartaSans,
                color = accentColor
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFFF1F5F9),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accentColor.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun LedgerPeriodChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    isDarkTheme: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val darkenedBase = Color(0xFF050B18)
    val unselectedBg = if (isDarkTheme) Color(0xD8050B18) else Color(0xE20A1324)
    val selectedBg = accentColor.copy(alpha = 0.26f).compositeOver(darkenedBase)
    val unselectedBorder = accentColor.copy(alpha = 0.34f)
    val unselectedText = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFFE2E8F0)

    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        isButton = true,
                        selected = selected,
                        isDarkened = true,
                        cornerRadiusOverrideDp = 10.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) selectedBg else unselectedBg)
                        .border(
                            width = if (selected) 1.2.dp else 1.dp,
                            color = if (selected) accentColor else unselectedBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
            color = if (selected) accentColor else unselectedText,
            maxLines = 1
        )
    }
}
