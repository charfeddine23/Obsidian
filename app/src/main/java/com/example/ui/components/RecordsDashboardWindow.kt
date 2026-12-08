package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Individual
import com.example.ui.screens.SwipeableStrikeLogItem
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.ui.viewmodel.YearlyStrikeStat

/**
 * Downward-expanding Dashboard panel triggered from the Dashboard button next to Filter.
 * Uses 100% solid opaque surfaces in both Light and Dark modes (zero transparency).
 */
@Composable
fun RecordsDashboardExpandablePanel(
    visible: Boolean,
    viewModel: IndividualViewModel,
    allList: List<Individual>,
    currentLang: String,
    onDismiss: () -> Unit,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val isAr = currentLang == "ar"
    val totalCount = allList.size
    val topStriker = allList.maxByOrNull { it.strikeCount }
    val highestBoost = allList.maxByOrNull { it.boost }
    val avgSize = if (allList.isNotEmpty()) {
        (allList.map { it.size }.average() * 10.0).toLong() / 10.0
    } else 0.0

    val yearlyStats by viewModel.yearlyStrikeStats.collectAsStateWithLifecycle()
    val allTimeStrikes by viewModel.allTimeStrikesCount.collectAsStateWithLifecycle()

    var showYearlyAnalytics by remember { mutableStateOf(false) }
    var pendingDeleteEvent by remember { mutableStateOf<com.example.data.model.StrikeEvent?>(null) }

    LaunchedEffect(visible) {
        if (!visible) {
            showYearlyAnalytics = false
            pendingDeleteEvent = null
        }
    }

    BackHandler(enabled = visible) {
        if (showYearlyAnalytics) {
            showYearlyAnalytics = false
        } else {
            onDismiss()
        }
    }

    val dialogBg = if (isDarkTheme) Color(0xFF0B1324) else Color(0xFFF8FAFC)
    val cardBg = if (isDarkTheme) Color(0xFF111C33) else Color(0xFFFFFFFF)
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentEmerald = if (isDarkTheme) NeonEmerald else DayEmerald
    val accentAmber = if (isDarkTheme) NeonAmber else DayOrange
    val accentViolet = if (isDarkTheme) NeonViolet else DayPurple
    val dialogBorder = if (isDarkTheme) lerp(dialogBg, accentCyan, 0.50f) else Color(0xFFCBD5E1)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val availableHeight = maxHeight
        // Subtle scrim below the banner; tapping outside collapses the panel upward
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(160)),
            label = "dashboard_scrim_anim"
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDarkTheme) 0.42f else 0.22f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        // Panel expanding downwards directly below the TopBar and bounded above BottomBar (100% opaque)
        val scaffoldPadding = LocalScaffoldContentPadding.current
        val topBarClearance = scaffoldPadding.calculateTopPadding()
        val bottomBarClearance = scaffoldPadding.calculateBottomPadding()
        val maxPanelHeight = (availableHeight - topBarClearance - bottomBarClearance - 14.dp).coerceAtLeast(240.dp)
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(180)) + expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            ),
            exit = fadeOut(animationSpec = tween(150)) + shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing)
            ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topBarClearance, bottom = bottomBarClearance + 10.dp),
            label = "dashboard_dropdown_expand"
        ) {
            val panelShape = RoundedCornerShape(22.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .widthIn(max = 560.dp)
                    .heightIn(max = maxPanelHeight)
                    .shadow(
                        elevation = if (isDarkTheme) 18.dp else 12.dp,
                        shape = panelShape,
                        ambientColor = accentCyan.copy(alpha = 0.22f),
                        spotColor = accentViolet.copy(alpha = 0.2f)
                    )
                    .clip(panelShape)
                    .background(dialogBg)
                    .border(1.3.dp, dialogBorder, panelShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(16.dp)
                    .testTag("records_dashboard_dialog")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (showYearlyAnalytics) {
                            IconButton(
                                onClick = { showYearlyAnalytics = false },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("dashboard_yearly_back_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(lerp(dialogBg, accentEmerald, if (isDarkTheme) 0.20f else 0.14f))
                                        .border(1.dp, lerp(dialogBg, accentEmerald, 0.65f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.cancel),
                                        tint = accentEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(lerp(dialogBg, accentCyan, if (isDarkTheme) 0.20f else 0.14f))
                                    .border(1.dp, lerp(dialogBg, accentCyan, 0.65f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Dashboard,
                                    contentDescription = null,
                                    tint = accentCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (showYearlyAnalytics) {
                                    stringResource(R.string.yearly_dashboard_title)
                                } else {
                                    stringResource(R.string.records_dashboard_window_title)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = PlusJakartaSans,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (showYearlyAnalytics) {
                                    stringResource(R.string.yearly_analytics)
                                } else {
                                    stringResource(R.string.records_dashboard_banner_subtitle)
                                },
                                fontSize = 11.sp,
                                color = if (showYearlyAnalytics) accentEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_dashboard_dialog_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (isDarkTheme) Color(0xFF1A2742) else Color(0xFFE2E8F0))
                                .border(1.dp, if (isDarkTheme) Color(0xFF2B3E63) else Color(0xFFCBD5E1), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedContent(
                    targetState = showYearlyAnalytics,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                    },
                    label = "dashboard_modal_page_switch"
                ) { showingYearly ->
                    if (!showingYearly) {
                        // Dashboard Overview Page
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Telemetry Row 1: Total Records & Top Striker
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

                            // Telemetry Row 2: Highest BOOST & Avg Size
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

                            // Type Distribution Stacked Bar (M / G / TS / FG)
                            if (allList.isNotEmpty()) {
                                TypeDistributionStackedBarCard(
                                    allList = allList,
                                    isDarkTheme = isDarkTheme,
                                    isAr = isAr
                                )
                            }

                            // Top-3 Leaderboard Podium
                            val topThree = remember(allList) {
                                allList.sortedWith(
                                    compareByDescending<Individual> { it.totalScore }
                                        .thenByDescending { it.strikeCount }
                                ).take(3)
                            }
                            if (topThree.isNotEmpty()) {
                                TopThreePodiumCard(
                                    leaders = topThree,
                                    isDarkTheme = isDarkTheme,
                                    isAr = isAr
                                )
                            }

                            // Yearly Strikes Dashboard Card -> opens complete Yearly Analytics inside Dashboard
                            DashboardOpaqueCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { showYearlyAnalytics = true }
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
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(lerp(cardBg, accentEmerald, if (isDarkTheme) 0.22f else 0.16f))
                                                .border(1.dp, accentEmerald, RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Leaderboard,
                                                contentDescription = null,
                                                tint = accentEmerald,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = stringResource(R.string.yearly_dashboard_title),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (isAr) {
                                                    "إحصائيات السنوات ($allTimeStrikes ضربة) • اضغط للعرض"
                                                } else {
                                                    "Yearly Analytics ($allTimeStrikes strikes) • Tap to view"
                                                },
                                                fontSize = 11.sp,
                                                color = accentEmerald
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(lerp(cardBg, accentCyan, if (isDarkTheme) 0.22f else 0.14f))
                                            .border(1.dp, accentCyan, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = if (isAr) "عرض اللوحة" else "View Board",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentCyan
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val allStrikeEvents by viewModel.allStrikeEvents.collectAsStateWithLifecycle()
                        val nf = remember { java.text.NumberFormat.getNumberInstance(java.util.Locale.US) }

                        // Complete Yearly Strikes Dashboard (Moved Yearly Analytics from StrikeScreen)
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = (maxPanelHeight - 86.dp).coerceAtLeast(180.dp))
                                .testTag("dashboard_yearly_analytics_list"),
                            contentPadding = PaddingValues(bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Summary Banner Card
                            item {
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
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(lerp(cardBg, accentEmerald, if (isDarkTheme) 0.22f else 0.16f))
                                                    .border(1.dp, accentEmerald, RoundedCornerShape(12.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CalendarMonth,
                                                    contentDescription = null,
                                                    tint = accentEmerald,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = stringResource(R.string.yearly_analytics),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = if (isAr) {
                                                        "إحصائيات الضربات مجمّعة حسب كل سنة"
                                                    } else {
                                                        "Strike statistics grouped by year"
                                                    },
                                                    fontSize = 11.sp,
                                                    color = accentEmerald
                                                )
                                            }
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "$allTimeStrikes",
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.Black,
                                                color = accentEmerald
                                            )
                                            Text(
                                                text = stringResource(R.string.all_time_strikes),
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // Yearly Breakdown Cards
                            if (yearlyStats.isEmpty()) {
                                item {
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
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            } else {
                                item {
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

                            // Detailed Historical Strike Log List (up to 10,000 strikes)
                            item {
                                Spacer(modifier = Modifier.height(6.dp))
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
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "(${nf.format(allStrikeEvents.size)} / 10,000)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentCyan
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.swipe_to_delete_hint),
                                        fontSize = 11.sp,
                                        color = NeonRose,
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
                }
            }
        }
    }

    pendingDeleteEvent?.let { targetEvent ->
        com.example.ui.screens.BiometricDeleteStrikeDialog(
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

/**
 * Formats a yearly winner name so long names are capped and suffixed with exactly two dots "..".
 */
fun formatYearlyWinnerName(rawName: String, maxChars: Int = 12): String {
    val trimmed = rawName.trim()
    if (trimmed.length <= maxChars) return trimmed
    return trimmed.take((maxChars - 2).coerceAtLeast(1)).trimEnd() + ".."
}

@Composable
fun YearlyStatCard(
    stat: YearlyStrikeStat,
    darkTheme: Boolean = LocalAppDarkTheme.current,
    isAr: Boolean = true
) {
    val cardBg = if (darkTheme) Color(0xFF111C33) else Color(0xFFFFFFFF)
    val yearBadgeBg = if (darkTheme) Color(0xFF0F2537) else lerp(cardBg, DayCyan, 0.14f)
    val yearBadgeBorder = if (darkTheme) NeonCyan else DayCyan
    val yearTextColor = if (darkTheme) NeonCyan else DayCyan

    val topBadgeColor = if (darkTheme) NeonAmber else DayOrange
    val topBadgeBg = lerp(cardBg, topBadgeColor, if (darkTheme) 0.20f else 0.14f)
    val topBadgeBorder = if (darkTheme) NeonAmber else lerp(cardBg, DayOrange, 0.60f)

    val trackColor = if (darkTheme) Color(0xFF1E293B) else Color(0xFFE2E8F0)
    val progressBrush = if (darkTheme) {
        Brush.horizontalGradient(listOf(NeonCyan, NeonEmerald))
    } else {
        Brush.horizontalGradient(listOf(DayCyan, DayEmerald))
    }

    DashboardOpaqueCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        darkTheme = darkTheme
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(yearBadgeBg)
                            .border(1.5.dp, yearBadgeBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${stat.year}",
                            fontWeight = FontWeight.Black,
                            fontFamily = PlusJakartaSans,
                            fontSize = 16.sp,
                            color = yearTextColor
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isAr) "${stat.totalStrikes} ضربة" else "${stat.totalStrikes} strikes",
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PlusJakartaSans,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Fixed-size winner container: never changes size; truncates long names with ".."
                var winnerCharLimit by remember(stat.topIndividualName) { mutableIntStateOf(12) }
                val winnerDisplayText = remember(stat.topIndividualName, winnerCharLimit) {
                    formatYearlyWinnerName(stat.topIndividualName, maxChars = winnerCharLimit)
                }

                Box(
                    modifier = Modifier
                        .width(128.dp)
                        .height(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(topBadgeBg)
                        .border(1.dp, topBadgeBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = topBadgeColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = winnerDisplayText,
                            fontSize = 11.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            color = topBadgeColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            onTextLayout = { layoutResult ->
                                if (layoutResult.hasVisualOverflow && winnerCharLimit > 4) {
                                    winnerCharLimit -= 1
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Glowing Progress Bar for the year proportion
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(trackColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(stat.percentageOfAllTime)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(progressBrush)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isAr) {
                        "الحصة من الإجمالي: ${(stat.percentageOfAllTime * 100).toInt()}%"
                    } else {
                        "Share of total: ${(stat.percentageOfAllTime * 100).toInt()}%"
                    },
                    fontSize = 10.sp,
                    fontFamily = PlusJakartaSans,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (isAr) {
                        "المتصدر: ${stat.topIndividualStrikes} ضربة"
                    } else {
                        "Leader: ${stat.topIndividualStrikes} strikes"
                    },
                    fontSize = 10.sp,
                    fontFamily = PlusJakartaSans,
                    color = if (darkTheme) NeonEmerald else DayEmerald,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun TypeDistributionStackedBarCard(
    allList: List<Individual>,
    isDarkTheme: Boolean,
    isAr: Boolean
) {
    val total = allList.size.coerceAtLeast(1)
    val segments = listOf(
        Triple("M", allList.count { it.type == "M" }, if (isDarkTheme) NeonCyan else DayCyan),
        Triple("G", allList.count { it.type == "G" }, if (isDarkTheme) NeonViolet else DayPurple),
        Triple("TS", allList.count { it.type == "TS" }, if (isDarkTheme) NeonEmerald else DayEmerald),
        Triple("FG", allList.count { it.type == "FG" }, if (isDarkTheme) NeonAmber else DayOrange)
    )

    DashboardOpaqueCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_type_distribution_card"),
        shape = RoundedCornerShape(16.dp),
        darkTheme = isDarkTheme
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAr) "توزيع الأنواع" else "Type Distribution",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${allList.size}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = if (isDarkTheme) NeonCyan else DayCyan
                )
            }

            // Stacked horizontal bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFE2E8F0)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                segments.filter { it.second > 0 }.forEach { (_, count, color) ->
                    val weightFrac = (count.toFloat() / total.toFloat()).coerceAtLeast(0.04f)
                    Box(
                        modifier = Modifier
                            .weight(weightFrac)
                            .height(10.dp)
                            .background(color)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                segments.forEach { (label, count, color) ->
                    val pct = ((count * 100f) / total).toInt()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = "$label $count ($pct%)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopThreePodiumCard(
    leaders: List<Individual>,
    isDarkTheme: Boolean,
    isAr: Boolean
) {
    val rankColors = listOf(
        if (isDarkTheme) NeonAmber else DayOrange,
        if (isDarkTheme) NeonCyan else DayCyan,
        if (isDarkTheme) NeonEmerald else DayEmerald
    )

    val cardBg = if (isDarkTheme) Color(0xFF111C33) else Color(0xFFFFFFFF)
    DashboardOpaqueCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_top3_podium_card"),
        shape = RoundedCornerShape(16.dp),
        darkTheme = isDarkTheme
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = rankColors[0],
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isAr) "منصة المتصدرين Top 3" else "Top 3 Leaderboard Podium",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                leaders.forEachIndexed { idx, person ->
                    val color = rankColors.getOrElse(idx) { rankColors.last() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(lerp(cardBg, color, if (isDarkTheme) 0.16f else 0.10f))
                            .border(1.dp, lerp(cardBg, color, 0.55f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "#${idx + 1}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PlusJakartaSans,
                            color = color
                        )
                        Text(
                            text = person.fullName,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${person.totalScore.toInt()} pts • ${person.strikeCount}⚡",
                            fontSize = 9.5.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YearlyDistributionBarChartCard(
    yearlyStats: List<YearlyStrikeStat>,
    isDarkTheme: Boolean,
    isAr: Boolean
) {
    val chronological = remember(yearlyStats) { yearlyStats.sortedBy { it.year }.takeLast(7) }
    if (chronological.isEmpty()) return

    val maxVal = remember(chronological) { chronological.maxOf { it.totalStrikes }.coerceAtLeast(1) }
    val cyan = if (isDarkTheme) NeonCyan else DayCyan
    val emerald = if (isDarkTheme) NeonEmerald else DayEmerald

    DashboardOpaqueCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_yearly_chart_card"),
        shape = RoundedCornerShape(16.dp),
        darkTheme = isDarkTheme
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isAr) "المنحنى السنوي للضربات" else "Yearly Strikes Overview",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                val n = chronological.size
                val slotW = size.width / n.toFloat()
                val barW = (slotW * 0.46f).coerceIn(10.dp.toPx(), 28.dp.toPx())
                val chartH = size.height - 8.dp.toPx()

                drawLine(
                    color = if (isDarkTheme) Color(0xFF334155) else Color(0xFF94A3B8),
                    start = Offset(0f, chartH),
                    end = Offset(size.width, chartH),
                    strokeWidth = 1.dp.toPx()
                )

                chronological.forEachIndexed { idx, stat ->
                    val frac = stat.totalStrikes.toFloat() / maxVal.toFloat()
                    val h = (chartH * frac).coerceAtLeast(4.dp.toPx())
                    val left = slotW * idx + (slotW - barW) / 2f
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(cyan, emerald)),
                        topLeft = Offset(left, chartH - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                chronological.forEach { stat ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${stat.totalStrikes}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = PlusJakartaSans,
                            color = emerald
                        )
                        Text(
                            text = "${stat.year}",
                            fontSize = 9.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardOpaqueCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    darkTheme: Boolean = LocalAppDarkTheme.current,
    testTag: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val cardBg = if (darkTheme) Color(0xFF111C33) else Color(0xFFFFFFFF)
    val cardBorder = if (darkTheme) Color(0xFF233554) else Color(0xFFCBD5E1)
    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .shadow(
                elevation = if (darkTheme) 4.dp else 5.dp,
                shape = shape,
                clip = false,
                ambientColor = if (darkTheme) Color.Transparent else Color(0x140284C7),
                spotColor = if (darkTheme) Color.Transparent else Color(0x180F172A)
            )
            .clip(shape)
            .background(cardBg)
            .border(1.dp, cardBorder, shape)
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun DashboardOpaqueStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    darkTheme: Boolean = LocalAppDarkTheme.current
) {
    val cardBg = if (darkTheme) Color(0xFF111C33) else Color(0xFFFFFFFF)
    DashboardOpaqueCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        darkTheme = darkTheme,
        testTag = testTag
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(lerp(cardBg, accentColor, if (darkTheme) 0.22f else 0.16f))
                    .border(1.dp, lerp(cardBg, accentColor, 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = PlusJakartaSans,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

