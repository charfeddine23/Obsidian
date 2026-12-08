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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.flame.FlameLogEntry
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LuxuryGlassConfirmDialog
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class FlameLogFilter {
    ALL,
    STRIKES,
    CALLS,
    INACTIVITY,
    CONTROLS,
    SIMULATOR
}

@Composable
private fun FlameSubScreenBackButton(
    currentLang: String,
    accentColor: Color,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    testTag: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val glassConfig = LocalLiquidGlassConfig.current
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .then(
                if (glassConfig.customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        isButton = true,
                        cornerRadiusOverrideDp = 14.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDarkTheme) Color(0x281E293B) else Color(0xECFFFFFF))
                        .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                }
            )
            .clickable {
                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                view.playSoundEffect(SoundEffectConstants.CLICK)
                onNavigateBack()
            }
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = when {
                isAr -> "رجوع"
                isFr -> "Retour"
                else -> "Back"
            },
            tint = accentColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = when {
                isAr -> "الشعلة"
                isFr -> "Flamme"
                else -> "Flame"
            },
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PlusJakartaSans,
            color = accentColor
        )
    }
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

    val cyanAccent = if (isDarkTheme) NeonCyan else DayCyan
    val emeraldAccent = if (isDarkTheme) NeonEmerald else DayEmerald
    val amberAccent = if (isDarkTheme) NeonAmber else DayOrange
    val roseAccent = if (isDarkTheme) NeonRose else DayRose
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
            .padding(
                top = scaffoldPadding.calculateTopPadding() + 4.dp,
                bottom = scaffoldPadding.calculateBottomPadding()
            )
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
                bottom = 28.dp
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

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(cyanAccent.copy(alpha = if (isDarkTheme) 0.16f else 0.12f))
                            .border(1.dp, cyanAccent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = when {
                                isAr -> "${rules.size} قواعد"
                                isFr -> "${rules.size} règles"
                                else -> "${rules.size} Rules"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = PlusJakartaSans,
                            color = cyanAccent
                        )
                    }
                }
            }

            item(key = "rules_hero_banner") {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    darkTheme = isDarkTheme
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(cyanAccent.copy(alpha = if (isDarkTheme) 0.20f else 0.14f))
                                .border(1.dp, cyanAccent.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = cyanAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.flame_rules_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = PlusJakartaSans,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = when {
                                    isAr -> "آلية احتساب نقاط الشعلة والزيادات والخصومات التلقائية"
                                    isFr -> "Mécanismes de gain et de déduction du score Flamme"
                                    else -> "How Flame points accrue, scale, and deduct automatically"
                                },
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    darkTheme = isDarkTheme
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = if (isDarkTheme) 0.18f else 0.14f))
                                .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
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
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = PlusJakartaSans,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = desc,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

    val cyanAccent = if (isDarkTheme) NeonCyan else DayCyan
    val amberAccent = if (isDarkTheme) NeonAmber else DayOrange
    val roseAccent = if (isDarkTheme) NeonRose else DayRose
    val logSectionGlass = LocalLiquidGlassConfig.current.customGlassEnabled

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
            .padding(
                top = scaffoldPadding.calculateTopPadding() + 4.dp,
                bottom = scaffoldPadding.calculateBottomPadding()
            )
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
                bottom = 28.dp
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
                        IconButton(
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                showClearConfirmDialog = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("flame_clear_logs_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .then(
                                        if (logSectionGlass) {
                                            Modifier.liquidGlassSurface(
                                                shape = CircleShape,
                                                accentColor = roseAccent,
                                                isDarkTheme = isDarkTheme,
                                                isInnerPanel = true,
                                                isButton = true,
                                                cornerRadiusOverrideDp = 18.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(CircleShape)
                                                .background(if (isDarkTheme) Color(0x15FFFFFF) else roseAccent.copy(alpha = 0.12f))
                                                .border(1.dp, if (isDarkTheme) Color(0x33FFFFFF) else roseAccent.copy(alpha = 0.35f), CircleShape)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = stringResource(R.string.flame_clear_history),
                                    tint = roseAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "activity_summary_card") {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    darkTheme = isDarkTheme
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(amberAccent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = amberAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.flame_activity_log_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = PlusJakartaSans,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isAr) {
                                        "${filteredLogs.size} من ${flameLogs.size} حدث"
                                    } else {
                                        "${filteredLogs.size} of ${flameLogs.size} events"
                                    },
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                        .then(
                                            if (logSectionGlass) {
                                                Modifier.liquidGlassSurface(
                                                    accentColor = cyanAccent,
                                                    isDarkTheme = isDarkTheme,
                                                    selected = isSelected,
                                                    isButton = true,
                                                    isInnerPanel = true,
                                                    cornerRadiusOverrideDp = 10.dp
                                                )
                                            } else {
                                                Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        if (isSelected) cyanAccent.copy(alpha = if (isDarkTheme) 0.25f else 0.16f)
                                                        else if (isDarkTheme) Color(0x15FFFFFF) else Color(0xFFF1F5F9)
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (isSelected) cyanAccent else if (isDarkTheme) Color(0x25FFFFFF) else Color(0xFFCBD5E1),
                                                        RoundedCornerShape(8.dp)
                                                    )
                                            }
                                        )
                                        .clickable {
                                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                            view.playSoundEffect(SoundEffectConstants.CLICK)
                                            selectedFilter = filter
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("flame_log_filter_${filter.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (isSelected) cyanAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                item(key = "activity_empty") {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        darkTheme = isDarkTheme
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.flame_activity_empty),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

/**
 * Liquid Glass audit card for each recorded Flame event
 */
@Composable
internal fun FlameAuditLogItemCard(
    entry: FlameLogEntry,
    currentLang: String = "ar",
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val isAr = currentLang == "ar"
    val timeFormat = remember { SimpleDateFormat("yyyy-MM-dd • HH:mm:ss", Locale.US) }
    val timeStr = remember(entry.timestamp) { timeFormat.format(Date(entry.timestamp)) }

    val cyanAccent = if (isDarkTheme) NeonCyan else DayCyan
    val emeraldAccent = if (isDarkTheme) NeonEmerald else DayEmerald
    val roseAccent = if (isDarkTheme) NeonRose else DayRose
    val amberAccent = if (isDarkTheme) NeonAmber else DayOrange
    val purpleAccent = if (isDarkTheme) Color(0xFFA855F7) else DayPurple

    val icon: ImageVector
    val iconColor: Color
    val iconBgColor: Color

    when (entry.reason) {
        "INACTIVITY" -> {
            icon = Icons.Default.Schedule
            iconColor = cyanAccent
            iconBgColor = cyanAccent.copy(alpha = 0.16f)
        }
        "STREAK_SHIELD" -> {
            icon = Icons.Default.Shield
            iconColor = emeraldAccent
            iconBgColor = emeraldAccent.copy(alpha = 0.16f)
        }
        "CONTACT_CALL" -> {
            icon = Icons.Default.Call
            iconColor = emeraldAccent
            iconBgColor = emeraldAccent.copy(alpha = 0.16f)
        }
        "STRIKE_DEDUCTION" -> {
            icon = Icons.Default.LocalFireDepartment
            iconColor = roseAccent
            iconBgColor = roseAccent.copy(alpha = 0.16f)
        }
        "RETROACTIVE" -> {
            icon = Icons.Default.Shield
            iconColor = purpleAccent
            iconBgColor = purpleAccent.copy(alpha = 0.16f)
        }
        "DEFLAME" -> {
            icon = Icons.Default.AcUnit
            iconColor = cyanAccent
            iconBgColor = cyanAccent.copy(alpha = 0.16f)
        }
        "GIRL" -> {
            icon = Icons.Default.Favorite
            iconColor = roseAccent
            iconBgColor = roseAccent.copy(alpha = 0.16f)
        }
        "STRIKE_DELETED_REFUND", "STRIKE_RESTORED_UNDO" -> {
            icon = Icons.AutoMirrored.Filled.Undo
            iconColor = amberAccent
            iconBgColor = amberAccent.copy(alpha = 0.16f)
        }
        "DOUBLE_STRIKE" -> {
            icon = Icons.Default.Bolt
            iconColor = amberAccent
            iconBgColor = amberAccent.copy(alpha = 0.16f)
        }
        "MULTI_STRIKE_COMBO" -> {
            icon = Icons.Default.LocalFireDepartment
            iconColor = if (isDarkTheme) Color(0xFFF472B6) else Color(0xFFBE185D)
            iconBgColor = (if (isDarkTheme) Color(0xFFEC4899) else Color(0xFFBE185D)).copy(alpha = 0.16f)
        }
        "EXTREME_OVERLOAD" -> {
            icon = Icons.Default.Warning
            iconColor = roseAccent
            iconBgColor = roseAccent.copy(alpha = 0.16f)
        }
        else -> {
            icon = Icons.Default.Tune
            iconColor = cyanAccent
            iconBgColor = cyanAccent.copy(alpha = 0.16f)
        }
    }

    val isPositive = entry.change > 0
    val isZero = entry.change == 0.0
    val deltaColor = if (isPositive) amberAccent else if (entry.change < 0) cyanAccent else purpleAccent
    val deltaSign = if (isPositive) "+" else ""

    val itemUseCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (itemUseCustomGlass) {
                    Modifier.liquidGlassSurface(
                        accentColor = iconColor,
                        isDarkTheme = isDarkTheme,
                        isInnerPanel = true,
                        cornerRadiusOverrideDp = 14.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDarkTheme) Color(0x181E293B) else Color(0xF5FFFFFF))
                        .border(
                            1.dp,
                            if (isDarkTheme) Color(0x2238BDF8) else Color(0x380284C7),
                            RoundedCornerShape(14.dp)
                        )
                }
            )
            .padding(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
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
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(iconBgColor)
                            .border(1.dp, iconColor.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = entry.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = timeStr,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Variation Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(deltaColor.copy(alpha = 0.16f))
                        .border(1.dp, deltaColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (isZero) {
                            if (isAr) "0.0 محمي" else "0.0 PROTECTED"
                        } else {
                            if (isAr) "$deltaSign${String.format(Locale.US, "%.1f", entry.change)} نقطة"
                            else "$deltaSign${String.format(Locale.US, "%.1f", entry.change)} PTS"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PlusJakartaSans,
                        color = deltaColor
                    )
                }
            }

            // Secondary Row: Details + Resulting Score Pill
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (entry.details.isNotBlank()) {
                    Text(
                        text = entry.details,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                // Resulting Total Score badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isDarkTheme) Color(0x221E293B) else Color(0xFFE2E8F0))
                        .border(
                            1.dp,
                            if (isDarkTheme) Color(0x33FFFFFF) else Color(0xFFCBD5E1),
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isAr) {
                            "الإجمالي: ${String.format(Locale.US, "%.1f", entry.resultingScore)} نقطة"
                        } else {
                            "Total: ${String.format(Locale.US, "%.1f", entry.resultingScore)} pts"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDarkTheme) Color(0xFFE2E8F0) else DayTextPrimary
                    )
                }
            }
        }
    }
}
