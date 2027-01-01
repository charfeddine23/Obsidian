package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.LuxuryGlassConfirmDialog
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayPurple
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper

private enum class FlameLogFilter {
    ALL,
    STRIKES,
    CALLS,
    INACTIVITY,
    CONTROLS,
    SIMULATOR
}

/**
 * Dedicated full page for "Flame Accrual & Deduction Rules".
 */
@Composable
fun FlameRulesScreen(
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    BackHandler {
        onNavigateBack()
    }

    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val scaffoldPadding = LocalScaffoldContentPadding.current

    val palette = rememberEditorialProfilePalette(isDarkTheme)

    val cyanAccent = if (isDarkTheme) NeonCyan else DayCyan
    val emeraldAccent = palette.verifiedEmerald
    val amberAccent = palette.amberAccent
    val roseAccent = palette.crimsonAccent
    val purpleAccent = if (isDarkTheme) Color(0xFFA855F7) else DayPurple

    val rules = listOf(
        Triple(
            Icons.Default.Schedule to cyanAccent,
            stringResource(R.string.rule_inactivity_title),
            stringResource(R.string.rule_inactivity_desc)
        ),
        Triple(
            Icons.Default.Call to emeraldAccent,
            stringResource(R.string.rule_call_title),
            stringResource(R.string.rule_call_desc)
        ),
        Triple(
            Icons.Default.AutoAwesome to purpleAccent,
            stringResource(R.string.rule_retroactive_title),
            stringResource(R.string.rule_retroactive_desc)
        ),
        Triple(
            Icons.Default.LocalFireDepartment to roseAccent,
            stringResource(R.string.rule_strike_title),
            stringResource(R.string.rule_strike_desc)
        ),
        Triple(
            Icons.Default.Bolt to amberAccent,
            stringResource(R.string.rule_double_strike_title),
            stringResource(R.string.rule_double_strike_desc)
        ),
        Triple(
            Icons.Default.LocalFireDepartment to roseAccent,
            stringResource(R.string.rule_multi_strike_title),
            stringResource(R.string.rule_multi_strike_desc)
        ),
        Triple(
            Icons.Default.Warning to amberAccent,
            stringResource(R.string.rule_extreme_overload_title),
            stringResource(R.string.rule_extreme_overload_desc)
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = scaffoldPadding.calculateTopPadding() + 4.dp)
            .testTag("flame_rules_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "rules_nav_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FlameSubScreenBackButton(
                        currentLang = currentLang,
                        accentColor = cyanAccent,
                        isDarkTheme = isDarkTheme,
                        isHapticEnabled = isHapticEnabled,
                        testTag = "flame_rules_back_btn",
                        onNavigateBack = onNavigateBack
                    )

                    EditorialPillBadge(
                        text = when {
                            isAr -> "${rules.size} قواعد"
                            isFr -> "${rules.size} règles"
                            else -> "${rules.size} Rules"
                        },
                        palette = palette,
                        dotColor = palette.verifiedEmerald
                    )
                }
            }

            item(key = "rules_hero_banner") {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = 18.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(palette.sagePillBg)
                                .border(1.dp, palette.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = palette.sagePillText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.flame_rules_title),
                                fontSize = 20.sp,
                                lineHeight = 24.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlayfairDisplay,
                                color = palette.inkPrimary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = when {
                                    isAr -> "آلية احتساب نقاط الشعلة والزيادات والخصومات التلقائية"
                                    isFr -> "Mécanismes de gain et de déduction du score Flamme"
                                    else -> "How Flame points accrue, scale, and deduct automatically"
                                },
                                fontSize = 12.sp,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkSecondary
                            )
                        }
                    }
                }
            }

            items(
                items = rules,
                key = { (_, title, _) -> title }
            ) { (iconSpec, title, desc) ->
                val (icon, accent) = iconSpec
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = if (isDarkTheme) 0.16f else 0.12f))
                                .border(1.dp, accent.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlayfairDisplay,
                                fontSize = 15.5.sp,
                                color = palette.inkPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = desc,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dedicated full page for "Flame Activity & Audit Log".
 */
@Composable
fun FlameActivityLogScreen(
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    BackHandler {
        onNavigateBack()
    }

    val context = LocalContext.current
    val view = LocalView.current
    val flameLogs by viewModel.flameLogs.collectAsStateWithLifecycle()
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val isAr = currentLang == "ar"
    val scaffoldPadding = LocalScaffoldContentPadding.current

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val amberAccent = palette.amberAccent
    val roseAccent = palette.crimsonAccent

    var selectedFilter by remember { mutableStateOf(FlameLogFilter.ALL) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    val filteredLogs = remember(flameLogs, selectedFilter) {
        when (selectedFilter) {
            FlameLogFilter.ALL -> flameLogs
            FlameLogFilter.STRIKES -> flameLogs.filter {
                it.reason in listOf(
                    "STRIKE_DEDUCTION",
                    "RETROACTIVE",
                    "STRIKE_DELETED_REFUND",
                    "STRIKE_RESTORED_UNDO",
                    "DOUBLE_STRIKE",
                    "MULTI_STRIKE_COMBO",
                    "EXTREME_OVERLOAD"
                )
            }
            FlameLogFilter.CALLS -> flameLogs.filter { it.reason == "CONTACT_CALL" }
            FlameLogFilter.INACTIVITY -> flameLogs.filter { it.reason in listOf("INACTIVITY", "STREAK_SHIELD") }
            FlameLogFilter.CONTROLS -> flameLogs.filter { it.reason in listOf("DEFLAME", "GIRL") }
            FlameLogFilter.SIMULATOR -> flameLogs.filter { it.reason == "SIMULATION" }
        }
    }

    if (showClearConfirmDialog) {
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.flame_clear_confirm_title),
            message = stringResource(R.string.flame_clear_confirm_msg),
            confirmLabel = stringResource(R.string.flame_clear_action),
            cancelLabel = stringResource(R.string.flame_cancel_action),
            icon = Icons.Default.DeleteOutline,
            accentColor = roseAccent,
            isDestructive = true,
            isDarkTheme = isDarkTheme,
            useDialogWindow = true,
            confirmTestTag = "flame_clear_confirm_btn",
            onConfirm = {
                viewModel.clearFlameLogs()
                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                showClearConfirmDialog = false
            },
            onDismiss = { showClearConfirmDialog = false }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = scaffoldPadding.calculateTopPadding() + 4.dp)
            .testTag("flame_activity_log_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("flame_audit_log_section"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "activity_nav_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FlameSubScreenBackButton(
                        currentLang = currentLang,
                        accentColor = amberAccent,
                        isDarkTheme = isDarkTheme,
                        isHapticEnabled = isHapticEnabled,
                        testTag = "flame_activity_log_back_btn",
                        onNavigateBack = onNavigateBack
                    )

                    if (flameLogs.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.cardBackground)
                                .border(1.dp, palette.cardBorder, CircleShape)
                                .clickable {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    showClearConfirmDialog = true
                                }
                                .testTag("flame_clear_logs_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = stringResource(R.string.flame_clear_history),
                                tint = roseAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            item(key = "activity_summary_card") {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = 18.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(palette.sagePillBg)
                                    .border(1.dp, palette.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = palette.sagePillText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.flame_activity_log_title),
                                    fontSize = 20.sp,
                                    lineHeight = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlayfairDisplay,
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isAr) {
                                        "${filteredLogs.size} من ${flameLogs.size} حدث"
                                    } else {
                                        "${filteredLogs.size} of ${flameLogs.size} events"
                                    },
                                    fontSize = 11.5.sp,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlameLogFilter.values().forEach { filter ->
                                val isSelected = selectedFilter == filter
                                val label = when (filter) {
                                    FlameLogFilter.ALL -> stringResource(R.string.flame_filter_all)
                                    FlameLogFilter.STRIKES -> stringResource(R.string.flame_filter_strikes)
                                    FlameLogFilter.CALLS -> stringResource(R.string.flame_filter_calls)
                                    FlameLogFilter.INACTIVITY -> stringResource(R.string.flame_filter_inactivity)
                                    FlameLogFilter.CONTROLS -> stringResource(R.string.flame_filter_controls)
                                    FlameLogFilter.SIMULATOR -> stringResource(R.string.flame_filter_simulator)
                                }
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .background(if (isSelected) palette.ctaBackground else palette.softSurface)
                                        .border(
                                            1.dp,
                                            if (isSelected) palette.ctaBackground else palette.cardBorder,
                                            RoundedCornerShape(50)
                                        )
                                        .clickable {
                                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                            view.playSoundEffect(SoundEffectConstants.CLICK)
                                            selectedFilter = filter
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("flame_log_filter_${filter.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        fontFamily = PlusJakartaSans,
                                        color = if (isSelected) palette.ctaContent else palette.inkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                item(key = "activity_empty") {
                    EditorialSectionCard(
                        palette = palette,
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        contentPadding = 24.dp
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.flame_activity_empty),
                                fontSize = 13.sp,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkMuted
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredLogs,
                    key = { entry -> "${entry.id}_${entry.timestamp}_${entry.reason}" }
                ) { entry ->
                    FlameAuditLogItemCard(
                        entry = entry,
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme
                    )
                }
            }
        }
    }
}
