package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.profile.StrikerDossierBackgroundPrefs
import com.example.ui.components.DashboardOpaqueCard
import com.example.ui.components.DashboardOpaqueStatCard
import com.example.ui.components.RecordsDashboardShimmerSkeleton
import com.example.ui.components.TopFrostedLiquidGlassVeil
import com.example.ui.components.TopThreePodiumCard
import com.example.ui.components.TypeDistributionStackedBarCard
import com.example.ui.components.YearlyDistributionBarChartCard
import com.example.ui.components.YearlyStatCard
import com.example.ui.components.evaluateStrikerDossierBackgrounds
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import java.text.NumberFormat
import java.util.Locale

@Composable
fun RecordsDashboardScreen(
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit,
    onOpenStrikerDetail: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val context = LocalContext.current
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled

    val allList by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val yearlyStats by viewModel.yearlyStrikeStats.collectAsStateWithLifecycle()
    val allTimeStrikes by viewModel.allTimeStrikesCount.collectAsStateWithLifecycle()
    val allStrikeEvents by viewModel.allStrikeEvents.collectAsStateWithLifecycle()
    val knowledgeGraphState by viewModel.knowledgeGraphState.collectAsStateWithLifecycle()
    val isNetworkOnline by viewModel.isNetworkOnline.collectAsStateWithLifecycle()

    LaunchedEffect(context) {
        StrikerDossierBackgroundPrefs.ensureLoaded(context)
    }
    val savedBgSelections by StrikerDossierBackgroundPrefs.selections.collectAsStateWithLifecycle()
    val eventsByIndividual = remember(allStrikeEvents) { allStrikeEvents.groupBy { it.individualId } }

    val totalCount = allList.size
    val topStriker = remember(allList) { allList.maxByOrNull { it.strikeCount } }
    val highestBoost = remember(allList) { allList.maxByOrNull { it.boost } }
    val avgSize = remember(allList) {
        if (allList.isNotEmpty()) (allList.map { it.size }.average() * 10.0).toLong() / 10.0 else 0.0
    }
    val topThree = remember(allList) {
        allList.sortedWith(
            compareByDescending<Individual> { it.totalScore }
                .thenByDescending { it.strikeCount }
        ).take(3)
    }
    val topThreeBackgrounds = remember(
        topThree,
        eventsByIndividual,
        knowledgeGraphState.doubleStrikes,
        knowledgeGraphState.swapStrikes,
        knowledgeGraphState.links,
        savedBgSelections
    ) {
        topThree.associate { person ->
            val unlocked = evaluateStrikerDossierBackgrounds(
                individual = person,
                strikeEvents = eventsByIndividual[person.id].orEmpty(),
                doubleStrikes = knowledgeGraphState.doubleStrikes,
                swapStrikes = knowledgeGraphState.swapStrikes,
                graphLinks = knowledgeGraphState.links
            )
            person.id to StrikerDossierBackgroundPrefs.resolveActive(
                unlockedBackgrounds = unlocked,
                manualSelection = savedBgSelections[person.id]
            )
        }
    }
    val hasAnyTopThreeBg = remember(topThreeBackgrounds) {
        topThreeBackgrounds.values.any { it != null }
    }
    val luxuryPhaseState = if (hasAnyTopThreeBg) {
        rememberInfiniteTransition(label = "records_podium_bg_phase").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "records_podium_phase"
        )
    } else {
        null
    }

    var showYearlyAnalytics by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteEvent by remember { mutableStateOf<StrikeEvent?>(null) }

    BackHandler {
        if (showYearlyAnalytics) {
            showYearlyAnalytics = false
        } else {
            onNavigateBack()
        }
    }

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val scaffoldPadding = LocalScaffoldContentPadding.current
    val accentCyan = palette.sagePillText
    val accentEmerald = palette.verifiedEmerald
    val accentAmber = palette.amberAccent
    val accentViolet = palette.inkSecondary
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("records_dashboard_dialog"),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedContent(
            targetState = showYearlyAnalytics,
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
            },
            label = "records_dashboard_full_tab_switch",
            modifier = Modifier.fillMaxSize()
        ) { showingYearly ->
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .align(Alignment.TopCenter)
                    .then(
                        if (showingYearly) Modifier.testTag("dashboard_yearly_analytics_list") else Modifier
                    ),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = scaffoldPadding.calculateTopPadding() + 8.dp,
                    bottom = scaffoldPadding.calculateBottomPadding() + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header + Segmented Switcher
                item(key = "records_dashboard_header") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                IconButton(
                                    onClick = {
                                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                        if (showYearlyAnalytics) {
                                            showYearlyAnalytics = false
                                        } else {
                                            onNavigateBack()
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("close_dashboard_dialog_btn")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isDarkTheme) Color(0xE8141B22) else palette.cardBackground
                                            )
                                            .border(1.dp, palette.cardBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = stringResource(R.string.cancel),
                                            tint = palette.inkPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column {
                                    Text(
                                        text = if (showingYearly) {
                                            stringResource(R.string.yearly_dashboard_title)
                                        } else {
                                            stringResource(R.string.records_dashboard_window_title)
                                        },
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlayfairDisplay,
                                        color = palette.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (showingYearly) {
                                            stringResource(R.string.yearly_analytics)
                                        } else {
                                            stringResource(R.string.records_dashboard_banner_subtitle)
                                        },
                                        fontSize = 11.5.sp,
                                        fontFamily = PlusJakartaSans,
                                        color = if (showingYearly) accentEmerald else palette.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Clean full-width segmented switcher (Overview / Yearly)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isDarkTheme) Color(0xDC0F151B) else palette.softSurface)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DashboardSegmentChip(
                                label = if (isAr) "نظرة عامة" else "Overview",
                                selected = !showingYearly,
                                isDarkTheme = isDarkTheme,
                                onClick = {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    showYearlyAnalytics = false
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_tab_overview")
                            )
                            DashboardSegmentChip(
                                label = if (isAr) "التحليل السنوي" else "Yearly",
                                selected = showingYearly,
                                isDarkTheme = isDarkTheme,
                                onClick = {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    showYearlyAnalytics = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_tab_yearly")
                            )
                        }
                    }
                }

                if (!isNetworkOnline) {
                    item(key = "records_dashboard_shimmer") {
                        RecordsDashboardShimmerSkeleton(isDarkTheme = isDarkTheme)
                    }
                } else if (!showingYearly) {
                    // KPI Row 1
                    item(key = "kpi_row_1") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardOpaqueStatCard(
                                title = stringResource(R.string.total_records),
                                value = "$totalCount",
                                icon = Icons.Default.People,
                                accentColor = accentCyan,
                                modifier = Modifier.weight(1f),
                                testTag = "stat_total_records",
                                darkTheme = isDarkTheme
                            )
                            DashboardOpaqueStatCard(
                                title = stringResource(R.string.top_striker),
                                value = topStriker?.let { "${it.strikeCount} (${it.fullName.take(6)})" } ?: "—",
                                icon = Icons.Default.Bolt,
                                accentColor = accentAmber,
                                modifier = Modifier.weight(1f),
                                testTag = "stat_top_striker",
                                darkTheme = isDarkTheme
                            )
                        }
                    }

                    // KPI Row 2
                    item(key = "kpi_row_2") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardOpaqueStatCard(
                                title = stringResource(R.string.highest_boost),
                                value = highestBoost?.let { "${it.boost}" } ?: "—",
                                icon = Icons.Default.Speed,
                                accentColor = accentEmerald,
                                modifier = Modifier.weight(1f),
                                testTag = "stat_highest_boost",
                                darkTheme = isDarkTheme
                            )
                            DashboardOpaqueStatCard(
                                title = stringResource(R.string.avg_size),
                                value = "$avgSize",
                                icon = Icons.Default.FitnessCenter,
                                accentColor = accentViolet,
                                modifier = Modifier.weight(1f),
                                testTag = "stat_avg_size",
                                darkTheme = isDarkTheme
                            )
                        }
                    }

                    // Redesigned Professional Champions Podium
                    if (topThree.isNotEmpty()) {
                        item(key = "top_three_podium") {
                            TopThreePodiumCard(
                                leaders = topThree,
                                isDarkTheme = isDarkTheme,
                                isAr = isAr,
                                playerBackgrounds = topThreeBackgrounds,
                                luxuryPhaseState = luxuryPhaseState,
                                onLeaderClick = { personId ->
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    onOpenStrikerDetail(personId)
                                }
                            )
                        }
                    }

                    // Type Distribution Stacked Bar
                    if (allList.isNotEmpty()) {
                        item(key = "type_distribution") {
                            TypeDistributionStackedBarCard(
                                allList = allList,
                                isDarkTheme = isDarkTheme,
                                isAr = isAr
                            )
                        }
                    }

                    // Yearly Strikes CTA Card
                    item(key = "yearly_strikes_cta") {
                        DashboardOpaqueCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    showYearlyAnalytics = true
                                }
                                .testTag("dashboard_yearly_strikes_card"),
                            shape = RoundedCornerShape(18.dp),
                            darkTheme = isDarkTheme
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
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(palette.sagePillBg)
                                            .border(1.dp, palette.cardBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Leaderboard,
                                            contentDescription = null,
                                            tint = accentEmerald,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = stringResource(R.string.yearly_dashboard_title),
                                            fontSize = 15.sp,
                                            fontFamily = PlayfairDisplay,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.inkPrimary
                                        )
                                        Text(
                                            text = if (isAr) {
                                                "إحصائيات السنوات ($allTimeStrikes ضربة) • اضغط للعرض"
                                            } else {
                                                "Yearly Analytics ($allTimeStrikes strikes) • Tap to view"
                                            },
                                            fontSize = 11.sp,
                                            fontFamily = PlusJakartaSans,
                                            color = accentEmerald
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(palette.ctaBackground)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (isAr) "عرض اللوحة" else "View Board",
                                        fontSize = 11.sp,
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.ctaContent
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Yearly Summary Banner Card
                    item(key = "yearly_summary_banner") {
                        DashboardOpaqueCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            darkTheme = isDarkTheme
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
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(palette.sagePillBg)
                                            .border(1.dp, palette.cardBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = accentEmerald,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = stringResource(R.string.yearly_analytics),
                                            fontSize = 15.sp,
                                            fontFamily = PlayfairDisplay,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.inkPrimary
                                        )
                                        Text(
                                            text = if (isAr) {
                                                "إحصائيات الضربات مجمّعة حسب كل سنة"
                                            } else {
                                                "Strike statistics grouped by year"
                                            },
                                            fontSize = 11.sp,
                                            fontFamily = PlusJakartaSans,
                                            color = accentEmerald
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "$allTimeStrikes",
                                        fontSize = 24.sp,
                                        fontFamily = PlayfairDisplay,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.inkPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.all_time_strikes),
                                        fontSize = 10.sp,
                                        fontFamily = PlusJakartaSans,
                                        color = palette.inkMuted
                                    )
                                }
                            }
                        }
                    }

                    if (yearlyStats.isEmpty()) {
                        item(key = "yearly_empty") {
                            DashboardOpaqueCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                darkTheme = isDarkTheme
                            ) {
                                Text(
                                    text = if (isAr) {
                                        "لا توجد ضربات مسجّلة بعد في قاعدة البيانات."
                                    } else {
                                        "No strikes recorded yet in the database."
                                    },
                                    color = palette.inkSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        item(key = "yearly_chart") {
                            YearlyDistributionBarChartCard(
                                yearlyStats = yearlyStats,
                                isDarkTheme = isDarkTheme,
                                isAr = isAr
                            )
                        }
                        items(
                            items = yearlyStats,
                            key = { "year_${it.year}" },
                            contentType = { "yearly_stat_card" }
                        ) { stat ->
                            YearlyStatCard(stat = stat, darkTheme = isDarkTheme, isAr = isAr)
                        }
                    }

                    item(key = "historical_log_header") {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isAr) "سجل الضربات التاريخي المفصّل" else "Detailed Historical Strike Log",
                                    fontSize = 15.sp,
                                    fontFamily = PlayfairDisplay,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "(${nf.format(allStrikeEvents.size)} / 10,000)",
                                    fontSize = 11.sp,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.inkMuted
                                )
                            }
                            Text(
                                text = stringResource(R.string.swipe_to_delete_hint),
                                fontSize = 11.sp,
                                color = palette.crimsonAccent,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    items(
                        items = allStrikeEvents,
                        key = { "yearly_hist_${it.id}" },
                        contentType = { "historical_strike_log" }
                    ) { event ->
                        SwipeableStrikeLogItem(
                            event = event,
                            onRequestDelete = { target -> pendingDeleteEvent = target },
                            darkTheme = isDarkTheme,
                            forceOpaque = true
                        )
                    }
                }
            }
        }

        // Top frosted fade-in liquid glass veil behind the floating top bar
        TopFrostedLiquidGlassVeil(
            height = scaffoldPadding.calculateTopPadding() + 30.dp,
            isDarkTheme = isDarkTheme,
            testTag = "records_dashboard_top_frosted_veil"
        )
    }

    pendingDeleteEvent?.let { targetEvent ->
        BiometricDeleteStrikeDialog(
            event = targetEvent,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onDismiss = { pendingDeleteEvent = null },
            onConfirmDelete = { confirmedEvent ->
                viewModel.deleteStrikeEvent(confirmedEvent)
                pendingDeleteEvent = null
            }
        )
    }
}

@Composable
private fun DashboardSegmentChip(
    label: String,
    selected: Boolean,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .background(
                if (selected) {
                    if (isDarkTheme) {
                        Brush.horizontalGradient(listOf(palette.ctaBackground.copy(alpha = 0.28f), palette.verifiedEmerald.copy(alpha = 0.20f)))
                    } else {
                        Brush.horizontalGradient(listOf(Color.White, palette.sagePillBg))
                    }
                } else {
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) palette.sagePillText.copy(alpha = 0.40f) else Color.Transparent,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontFamily = PlusJakartaSans,
            color = if (selected) palette.inkPrimary else palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
