package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import com.example.ui.components.DeflameAdjustmentDialog
import com.example.ui.components.FLAME_MAX_SCALE_SCORE
import com.example.ui.components.GlassButton
import com.example.ui.components.liquidGlassSurface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.flame.FlameLogEntry
import com.example.ui.components.FlameVisualStage
import com.example.ui.components.FlameVisualizer
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LuxuryGlassConfirmDialog
import com.example.ui.components.getFlameColors
import com.example.ui.components.getFlameStage
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.DayTextSecondary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlameScreen(
    viewModel: IndividualViewModel,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val context = LocalContext.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"

    val flameScore by viewModel.flameScore.collectAsStateWithLifecycle()
    val flameLogs by viewModel.flameLogs.collectAsStateWithLifecycle()
    val isStreakShieldActive by viewModel.isStreakShieldActive.collectAsStateWithLifecycle()
    val peakScore by viewModel.peakFlameScore.collectAsStateWithLifecycle()
    val totalGained by viewModel.totalPointsGained.collectAsStateWithLifecycle()
    val totalExtinguished by viewModel.totalPointsExtinguished.collectAsStateWithLifecycle()
    val girlDeductionPoints by viewModel.girlDeductionPoints.collectAsStateWithLifecycle()
    val pulseElixirUsesLeft by viewModel.pulseElixirUsesLeft.collectAsStateWithLifecycle()

    val stage = getFlameStage(flameScore)
    val colors = getFlameColors(flameScore)

    // Haptic state transition detection
    var previousStage by remember { mutableStateOf(stage) }
    LaunchedEffect(stage) {
        if (stage != previousStage) {
            HapticHelper.triggerStageTransitionHaptic(context, isHapticEnabled)
            previousStage = stage
        }
    }

    // Modal state for Settings & Interactive Simulator (opened on 2-second hold)
    var showSettingsModal by remember { mutableStateOf(false) }
    var showStartDateDialog by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var isHoldingFlame by remember { mutableStateOf(false) }

    var selectedFilter by remember { mutableStateOf(FlameLogFilter.ALL) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showGirlAdjustmentDialog by remember { mutableStateOf(false) }
    var showDeflameConfirmDialog by remember { mutableStateOf(false) }
    var showGirlConfirmDialog by remember { mutableStateOf(false) }
    val preSimulationScore by viewModel.preSimulationFlameScore.collectAsStateWithLifecycle()

    val animatedScore by animateFloatAsState(
        targetValue = flameScore.toFloat(),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f),
        label = "animated_score"
    )

    val stageSub = when (stage) {
        FlameVisualStage.FROZEN_STATIC -> stringResource(R.string.flame_stage_frozen_sub)
        FlameVisualStage.ICE_CRACKING -> stringResource(R.string.flame_stage_cracking_sub)
        FlameVisualStage.COLOR_GRADIENT -> stringResource(R.string.flame_stage_gradient_sub)
        FlameVisualStage.FULLY_IGNITED -> stringResource(R.string.flame_stage_ignited_sub)
        FlameVisualStage.SUPERNOVA_OVERLOAD -> stringResource(R.string.flame_stage_supernova_sub)
        FlameVisualStage.OBSIDIAN_PLASMA -> stringResource(R.string.flame_stage_obsidian_sub)
    }

    val stageBadgeColor = when (stage) {
        FlameVisualStage.FROZEN_STATIC -> if (isDarkTheme) Color(0xFF38BDF8) else DayCyan
        FlameVisualStage.ICE_CRACKING -> if (isDarkTheme) Color(0xFF00E5FF) else Color(0xFF0369A1)
        FlameVisualStage.COLOR_GRADIENT -> if (isDarkTheme) colors.second else DayOrange
        FlameVisualStage.FULLY_IGNITED -> if (isDarkTheme) Color(0xFFEF4444) else DayRose
        FlameVisualStage.SUPERNOVA_OVERLOAD -> if (isDarkTheme) Color(0xFFC084FC) else DayPurple
        FlameVisualStage.OBSIDIAN_PLASMA -> if (isDarkTheme) Color(0xFFE879F9) else Color(0xFF7E22CE)
    }
    val cyanAccent = if (isDarkTheme) NeonCyan else DayCyan
    val amberAccent = if (isDarkTheme) NeonAmber else DayOrange
    val roseAccent = if (isDarkTheme) NeonRose else DayRose

    // Filtered flame logs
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

    // Clear confirmation dialog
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

    // Deflame confirmation dialog
    if (showDeflameConfirmDialog) {
        val pulseBonus = if (pulseElixirUsesLeft > 0) 5.0 else 0.0
        val effectiveDeflame = 3.0 + pulseBonus
        val projectedScore = (flameScore - effectiveDeflame).coerceAtLeast(0.0)
        val deflameConfirmAccent = if (pulseBonus > 0.0) {
            if (isDarkTheme) NeonCyan else DayPurple
        } else {
            if (isDarkTheme) Color(0xFF38BDF8) else DayCyan
        }
        val ptsText = if (effectiveDeflame % 1.0 == 0.0) "${effectiveDeflame.toLong()}" else String.format(Locale.US, "%.1f", effectiveDeflame)
        val currentText = String.format(Locale.US, "%.1f", flameScore)
        val projectedText = String.format(Locale.US, "%.1f", projectedScore)
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.deflame_confirm_title),
            message = stringResource(R.string.deflame_confirm_msg, ptsText, currentText, projectedText),
            confirmLabel = stringResource(R.string.deflame_confirm_action),
            cancelLabel = stringResource(R.string.flame_cancel_action),
            icon = Icons.Default.AcUnit,
            accentColor = deflameConfirmAccent,
            isDestructive = false,
            isDarkTheme = isDarkTheme,
            useDialogWindow = true,
            dialogTestTag = "deflame_confirm_dialog",
            confirmTestTag = "deflame_confirm_btn",
            cancelTestTag = "deflame_cancel_btn",
            onConfirm = {
                viewModel.deflame(3.0)
                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                showDeflameConfirmDialog = false
            },
            onDismiss = { showDeflameConfirmDialog = false }
        )
    }

    // Girl Cooldown confirmation dialog
    if (showGirlConfirmDialog) {
        val effectiveGirl = girlDeductionPoints.coerceAtLeast(0.1)
        val projectedScore = (flameScore - effectiveGirl).coerceAtLeast(0.0)
        val girlConfirmAccent = if (isDarkTheme) Color(0xFFFB7185) else DayRose
        val ptsText = if (effectiveGirl % 1.0 == 0.0) "${effectiveGirl.toLong()}" else String.format(Locale.US, "%.1f", effectiveGirl)
        val currentText = String.format(Locale.US, "%.1f", flameScore)
        val projectedText = String.format(Locale.US, "%.1f", projectedScore)
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.girl_confirm_title),
            message = stringResource(R.string.girl_confirm_msg, ptsText, currentText, projectedText),
            confirmLabel = stringResource(R.string.girl_confirm_action),
            cancelLabel = stringResource(R.string.flame_cancel_action),
            icon = Icons.Default.Favorite,
            accentColor = girlConfirmAccent,
            isDestructive = false,
            isDarkTheme = isDarkTheme,
            useDialogWindow = true,
            dialogTestTag = "girl_confirm_dialog",
            confirmTestTag = "girl_confirm_btn",
            cancelTestTag = "girl_cancel_btn",
            onConfirm = {
                viewModel.girl()
                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                showGirlConfirmDialog = false
            },
            onDismiss = { showGirlConfirmDialog = false }
        )
    }

    // Flame Settings & Simulator Modal BottomSheet (opened via Simulator button)
    if (showSettingsModal) {
        FlameSettingsAndSimulatorSheet(
            viewModel = viewModel,
            currentScore = flameScore,
            preSimulationScore = preSimulationScore,
            stageBadgeColor = stageBadgeColor,
            isStreakShieldActive = isStreakShieldActive,
            isHapticEnabled = isHapticEnabled,
            isDarkTheme = isDarkTheme,
            currentLang = currentLang,
            onDismiss = {
                viewModel.endFlameSimulation()
                showSettingsModal = false
            },
            onClearLogs = { showClearConfirmDialog = true }
        )
    }

    // Streak Start Date Dialog (Launched by 2-second hold on the flame canvas)
    if (showStartDateDialog) {
        com.example.ui.components.StreakStartDateDialog(
            viewModel = viewModel,
            onDismiss = { showStartDateDialog = false },
            isDarkTheme = isDarkTheme
        )
    }

    // Girl Points Adjustment Dialog (Opened via Tune Girl button; saves points for subsequent taps)
    if (showGirlAdjustmentDialog) {
        DeflameAdjustmentDialog(
            currentFlameScore = flameScore,
            onDismiss = { showGirlAdjustmentDialog = false },
            onApply = { penaltyPoints ->
                viewModel.setGirlDeductionPoints(penaltyPoints)
            },
            isHapticEnabled = isHapticEnabled,
            isGirlMode = true,
            currentLang = currentLang,
            initialDeduction = girlDeductionPoints
        )
    }

    val scaffoldPadding = LocalScaffoldContentPadding.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("flame_lazy_column"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 16.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Flame Stage Card (Placed at the very top of the Flame Screen!)
        item {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("flame_hero_card"),
                shape = RoundedCornerShape(24.dp),
                darkTheme = isDarkTheme
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Animated Flame Canvas with 2-second hold detector to open settings
                    Box(
                        modifier = Modifier
                            .size(240.dp)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    var completed = false
                                    val holdJob = coroutineScope.launch {
                                        isHoldingFlame = true
                                        val totalDurationMs = 2000L
                                        val interval = 25L
                                        var elapsed = 0L
                                        while (elapsed < totalDurationMs) {
                                            delay(interval)
                                            elapsed += interval
                                            holdProgress = (elapsed.toFloat() / totalDurationMs).coerceIn(0f, 1f)
                                        }
                                        completed = true
                                        holdProgress = 1f
                                        HapticHelper.triggerStageTransitionHaptic(context, isHapticEnabled)
                                        view.playSoundEffect(SoundEffectConstants.CLICK)
                                        showStartDateDialog = true
                                        isHoldingFlame = false
                                        holdProgress = 0f
                                    }

                                    do {
                                        val event = awaitPointerEvent()
                                        val released = event.changes.any { !it.pressed }
                                        if (released) {
                                            holdJob.cancel()
                                            isHoldingFlame = false
                                            holdProgress = 0f
                                            break
                                        }
                                    } while (event.changes.any { it.pressed })

                                    if (!completed) {
                                        holdJob.cancel()
                                        isHoldingFlame = false
                                        holdProgress = 0f
                                    }
                                }
                            }
                            .testTag("flame_hero_canvas"),
                        contentAlignment = Alignment.Center
                    ) {
                        // Smooth dynamic energy aura & scaling effect during long press gesture (replaces circular ring)
                        if (isHoldingFlame && holdProgress > 0f) {
                            val auraPulse = (sin(holdProgress * 18f) + 1f) / 2f
                            val auraScale = 1f + holdProgress * 0.18f + auraPulse * 0.04f
                            Box(
                                modifier = Modifier
                                    .size(240.dp)
                                    .scale(auraScale)
                                    .drawBehind {
                                        val radius = (size.minDimension / 2f) * (0.82f + holdProgress * 0.38f)
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    NeonCyan.copy(alpha = 0.50f * holdProgress),
                                                    Color(0xFF8B5CF6).copy(alpha = 0.40f * holdProgress),
                                                    Color(0xFF38BDF8).copy(alpha = 0.20f * holdProgress),
                                                    Color.Transparent
                                                ),
                                                center = center,
                                                radius = radius
                                            ),
                                            radius = radius
                                        )
                                    }
                            )
                        }

                        FlameVisualizer(
                            score = animatedScore.toDouble(),
                            modifier = Modifier
                                .fillMaxSize()
                                .scale(if (isHoldingFlame) 1f + holdProgress * 0.12f else 1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Score Display
                    Text(
                        text = String.format(Locale.US, "%.1f", animatedScore),
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PlusJakartaSans,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-1).sp
                    )

                    Text(
                        text = stringResource(R.string.flame_total_points),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = stageSub,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = stageBadgeColor,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Dynamic SeekBar Scale (0 Ice -> 30,000 Obsidian Black Plasma Max Power)
                    FlameLevelSeekBar(
                        currentScore = flameScore,
                        animatedScore = animatedScore.toDouble(),
                        stageBadgeColor = stageBadgeColor,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Visible Quick Control Dock (discoverable shortcut for Simulator, Start Date, and Girl Deduction tuning)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("flame_control_dock"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FlameDockPillButton(
                            icon = Icons.Default.Bolt,
                            label = when (currentLang) {
                                "ar" -> "المحاكي"
                                "fr" -> "Simulateur"
                                else -> "Simulator"
                            },
                            accent = cyanAccent,
                            isDarkTheme = isDarkTheme,
                            testTag = "flame_dock_simulator_btn",
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                viewModel.startFlameSimulation()
                                showSettingsModal = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlameDockPillButton(
                            icon = Icons.Default.Schedule,
                            label = when (currentLang) {
                                "ar" -> "البداية"
                                "fr" -> "Début"
                                else -> "Start Date"
                            },
                            accent = amberAccent,
                            isDarkTheme = isDarkTheme,
                            testTag = "flame_dock_startdate_btn",
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                showStartDateDialog = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FlameDockPillButton(
                            icon = Icons.Default.Tune,
                            label = when (currentLang) {
                                "ar" -> "ضبط Girl"
                                "fr" -> "Ajuster"
                                else -> "Tune Girl"
                            },
                            accent = roseAccent,
                            isDarkTheme = isDarkTheme,
                            testTag = "flame_dock_girl_tune_btn",
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                showGirlAdjustmentDialog = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Manual Instant Control Buttons ("Deflame" & "Girl" - placed directly below the Flame!)
        item {
            val pulseBonus = if (pulseElixirUsesLeft > 0) 5.0 else 0.0
            val effectiveDeflamePoints = 3.0 + pulseBonus
            val effectiveGirlPoints = girlDeductionPoints.coerceAtLeast(0.1)

            fun formatControlPts(value: Double): String {
                return if (value % 1.0 == 0.0 && value <= Long.MAX_VALUE.toDouble()) {
                    "${value.toLong()}"
                } else {
                    String.format(Locale.US, "%.1f", value)
                }
            }

            val deflameFormatted = formatControlPts(effectiveDeflamePoints)
            val girlFormatted = formatControlPts(effectiveGirlPoints)

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.manual_controls_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // "Deflame" Button (Displays true effective points including active Pulse Elixir +5 bonus)
                    val deflameColor = if (isDarkTheme) Color(0xFF38BDF8) else DayCyan
                    val deflameBoostColor = if (isDarkTheme) NeonCyan else DayPurple
                    val girlColor = if (isDarkTheme) Color(0xFFFB7185) else DayRose
                    val useCustomGlass = com.example.ui.theme.LocalLiquidGlassConfig.current.customGlassEnabled
                    LiquidGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .then(if (useCustomGlass) Modifier else Modifier.clip(RoundedCornerShape(18.dp)))
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                showDeflameConfirmDialog = true
                            }
                            .testTag("btn_deflame"),
                        shape = RoundedCornerShape(18.dp),
                        darkTheme = isDarkTheme
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(deflameColor.copy(alpha = if (isDarkTheme) 0.20f else 0.14f))
                                    .border(1.5.dp, deflameColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AcUnit,
                                    contentDescription = "Deflame",
                                    tint = deflameColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.btn_deflame_title),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                fontFamily = PlusJakartaSans,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (pulseBonus > 0.0) deflameBoostColor.copy(alpha = 0.16f)
                                            else deflameColor.copy(alpha = 0.14f)
                                        )
                                        .border(
                                            width = if (pulseBonus > 0.0) 1.dp else 0.dp,
                                            color = if (pulseBonus > 0.0) deflameBoostColor.copy(alpha = 0.65f) else Color.Transparent,
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (isAr) "-$deflameFormatted نقطة" else "-$deflameFormatted PTS",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (pulseBonus > 0.0) deflameBoostColor else deflameColor,
                                        modifier = Modifier.testTag("deflame_points_badge")
                                    )
                                }
                                if (pulseBonus > 0.0) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = if (isAr) "معزز بإكسير النبض" else "Pulse Elixir Boosted",
                                        tint = deflameBoostColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    // "Girl" Button (Tap prompts confirmation before deducting configured points)
                    LiquidGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .then(if (useCustomGlass) Modifier else Modifier.clip(RoundedCornerShape(18.dp)))
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                showGirlConfirmDialog = true
                            }
                            .testTag("btn_girl"),
                        shape = RoundedCornerShape(18.dp),
                        darkTheme = isDarkTheme
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(girlColor.copy(alpha = if (isDarkTheme) 0.20f else 0.14f))
                                    .border(1.5.dp, girlColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = "Girl",
                                    tint = girlColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.btn_girl_title),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                fontFamily = PlusJakartaSans,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(girlColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isAr) "-$girlFormatted نقطة" else "-$girlFormatted PTS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = girlColor,
                                    modifier = Modifier.testTag("girl_points_badge")
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Flame Analytics Summary Card
        item {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("flame_analytics_summary_card"),
                shape = RoundedCornerShape(20.dp),
                darkTheme = isDarkTheme
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(cyanAccent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = cyanAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.flame_analytics_title),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                fontFamily = PlusJakartaSans,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Dynamic state badge across 0..30,000 scale
                        val statusText = when {
                            flameScore > 24_000.0 -> stringResource(R.string.flame_status_obsidian)
                            flameScore > 12_000.0 -> stringResource(R.string.flame_status_overload)
                            flameScore > 3_000.0 -> stringResource(R.string.flame_status_critical)
                            flameScore > 60.0 -> stringResource(R.string.flame_status_heating)
                            else -> stringResource(R.string.flame_status_stable)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(stageBadgeColor.copy(alpha = 0.18f))
                                .border(1.dp, stageBadgeColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = statusText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = stageBadgeColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val subCardBg = if (isDarkTheme) Color(0x181E293B) else Color(0xCCF1F5F9)
                    val analyticsUseCustomGlass = com.example.ui.theme.LocalLiquidGlassConfig.current.customGlassEnabled
                    // Key Stats Grid (Peak Flame, Total Accrued, Total Extinguished)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Peak Flame Card
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (analyticsUseCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = amberAccent,
                                            isDarkTheme = isDarkTheme,
                                            isInnerPanel = true,
                                            cornerRadiusOverrideDp = 12.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(subCardBg)
                                            .border(1.dp, amberAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    }
                                )
                                .padding(8.dp)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = amberAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.flame_analytics_peak),
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = String.format(Locale.US, "%.1f", peakScore),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PlusJakartaSans,
                                    color = amberAccent
                                )
                            }
                        }

                        // Total Accrued Card
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (analyticsUseCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = roseAccent,
                                            isDarkTheme = isDarkTheme,
                                            isInnerPanel = true,
                                            cornerRadiusOverrideDp = 12.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(subCardBg)
                                            .border(1.dp, roseAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    }
                                )
                                .padding(8.dp)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                        contentDescription = null,
                                        tint = roseAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.flame_analytics_gained),
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "+${String.format(Locale.US, "%.1f", totalGained)}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PlusJakartaSans,
                                    color = roseAccent
                                )
                            }
                        }

                        // Total Extinguished Card
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (analyticsUseCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = cyanAccent,
                                            isDarkTheme = isDarkTheme,
                                            isInnerPanel = true,
                                            cornerRadiusOverrideDp = 12.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(subCardBg)
                                            .border(1.dp, cyanAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    }
                                )
                                .padding(8.dp)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.TrendingDown,
                                        contentDescription = null,
                                        tint = cyanAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.flame_analytics_extinguished),
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "-${String.format(Locale.US, "%.1f", totalExtinguished)}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PlusJakartaSans,
                                    color = cyanAccent
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Extinguish Efficiency Bar
                    val totalActivity = (totalGained + totalExtinguished).coerceAtLeast(1.0)
                    val extRatio = (totalExtinguished / totalActivity).toFloat().coerceIn(0f, 1f)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.flame_analytics_efficiency),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isAr) "معدل السيطرة ${(extRatio * 100).toInt()}%" else "${(extRatio * 100).toInt()}% Control Rate",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = cyanAccent
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (isDarkTheme) Color(0x20FFFFFF) else Color(0x200F172A))
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(extRatio.coerceAtLeast(0.02f))
                                .height(6.dp)
                                .background(cyanAccent)
                        )
                        Box(
                            modifier = Modifier
                                .weight((1f - extRatio).coerceAtLeast(0.02f))
                                .height(6.dp)
                                .background(roseAccent)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    FlameTrendSparklineCard(
                        flameLogs = flameLogs,
                        currentScore = flameScore,
                        currentLang = currentLang,
                        accentCyan = cyanAccent,
                        accentStage = stageBadgeColor,
                        isDarkTheme = isDarkTheme
                    )
                }
            }
        }

        // 5. Calculation & Event Logic Rules Summary
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                darkTheme = isDarkTheme
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.flame_rules_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val rules = listOf(
                        Triple(
                            Icons.Default.Schedule,
                            stringResource(R.string.rule_inactivity_title),
                            stringResource(R.string.rule_inactivity_desc)
                        ),
                        Triple(
                            Icons.Default.Call,
                            stringResource(R.string.rule_call_title),
                            stringResource(R.string.rule_call_desc)
                        ),
                        Triple(
                            Icons.Default.AutoAwesome,
                            stringResource(R.string.rule_retroactive_title),
                            stringResource(R.string.rule_retroactive_desc)
                        ),
                        Triple(
                            Icons.Default.LocalFireDepartment,
                            stringResource(R.string.rule_strike_title),
                            stringResource(R.string.rule_strike_desc)
                        ),
                        Triple(
                            Icons.Default.Bolt,
                            stringResource(R.string.rule_double_strike_title),
                            stringResource(R.string.rule_double_strike_desc)
                        ),
                        Triple(
                            Icons.Default.LocalFireDepartment,
                            stringResource(R.string.rule_multi_strike_title),
                            stringResource(R.string.rule_multi_strike_desc)
                        ),
                        Triple(
                            Icons.Default.Warning,
                            stringResource(R.string.rule_extreme_overload_title),
                            stringResource(R.string.rule_extreme_overload_desc)
                        )
                    )

                    rules.forEach { (icon, title, desc) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x2038BDF8)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = cyanAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = desc,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Dedicated Flame Activity Log & Audit History Section
        item {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("flame_audit_log_section"),
                shape = RoundedCornerShape(20.dp),
                darkTheme = isDarkTheme
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val logSectionGlass = com.example.ui.theme.LocalLiquidGlassConfig.current.customGlassEnabled
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(amberAccent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = amberAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.flame_activity_log_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isAr) "${filteredLogs.size} من ${flameLogs.size} حدث" else "${filteredLogs.size} of ${flameLogs.size} events",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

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
                                        .size(34.dp)
                                        .then(
                                            if (logSectionGlass) {
                                                Modifier.liquidGlassSurface(
                                                    shape = CircleShape,
                                                    accentColor = roseAccent,
                                                    isDarkTheme = isDarkTheme,
                                                    isInnerPanel = true,
                                                    isButton = true,
                                                    cornerRadiusOverrideDp = 17.dp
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

                    Spacer(modifier = Modifier.height(12.dp))

                    // Filter Chips Bar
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
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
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

                    Spacer(modifier = Modifier.height(12.dp))

                    if (filteredLogs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (logSectionGlass) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = cyanAccent,
                                            isDarkTheme = isDarkTheme,
                                            isInnerPanel = true,
                                            cornerRadiusOverrideDp = 12.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isDarkTheme) Color(0x10FFFFFF) else Color(0xCCF1F5F9))
                                    }
                                )
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.flame_activity_empty),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            filteredLogs.forEach { entry ->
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
        }
    }
}

/**
 * Dedicated Flame System Settings & Interactive Simulator Modal Bottom Sheet.
 * Opened whenever the user long-presses the Flame for 2 seconds.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlameSettingsAndSimulatorSheet(
    viewModel: IndividualViewModel,
    currentScore: Double,
    preSimulationScore: Double?,
    stageBadgeColor: Color,
    isStreakShieldActive: Boolean,
    isHapticEnabled: Boolean,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    currentLang: String = "ar",
    onDismiss: () -> Unit,
    onClearLogs: () -> Unit
) {
    val isAr = currentLang == "ar"
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentRose = if (isDarkTheme) NeonRose else DayRose

    var customScoreInput by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.endFlameSimulation()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDarkTheme) Color(0xFF0B1324) else Color(0xFFF8FAFC),
        scrimColor = if (isDarkTheme) Color.Black.copy(alpha = 0.70f) else Color(0x660F172A),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (isDarkTheme) Color(0x55FFFFFF) else Color(0x40334155))
            )
        }
    ) {
        val sheetUseCustomGlass = com.example.ui.theme.LocalLiquidGlassConfig.current.customGlassEnabled
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
                .testTag("flame_settings_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accentCyan.copy(alpha = 0.2f))
                            .border(1.dp, accentCyan.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = accentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.flame_settings_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = PlusJakartaSans,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.flame_settings_subtitle),
                            fontSize = 11.sp,
                            color = accentCyan
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sheet_close_simulator_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .then(
                                if (sheetUseCustomGlass) {
                                    Modifier.liquidGlassSurface(
                                        shape = CircleShape,
                                        accentColor = accentCyan,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        isButton = true,
                                        cornerRadiusOverrideDp = 16.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(if (isDarkTheme) Color(0x15FFFFFF) else Color(0x140284C7))
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = if (isDarkTheme) Color.White else DayTextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // SECTION 1: Interactive Score Simulator (Moved here as requested!)
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                darkTheme = isDarkTheme
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = accentCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.flame_simulator_title),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = accentCyan
                            )
                        }
                        Text(
                            text = if (isAr) {
                                "${String.format(Locale.US, "%.1f", currentScore)} نقطة"
                            } else {
                                "${String.format(Locale.US, "%.1f", currentScore)} pts"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = stageBadgeColor
                        )
                    }

                    val restoredDisplay = String.format(Locale.US, "%.1f", preSimulationScore ?: currentScore)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .then(
                                if (sheetUseCustomGlass) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = accentCyan,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 10.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accentCyan.copy(alpha = if (isDarkTheme) 0.12f else 0.09f))
                                        .border(1.dp, accentCyan.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                }
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("sheet_simulator_restore_notice")
                    ) {
                        Text(
                            text = stringResource(R.string.flame_simulator_restore_notice, restoredDisplay),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentCyan
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Direct Numeric Input (Unlimited up to Infinity)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customScoreInput,
                            onValueChange = { input ->
                                if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d*$"""))) {
                                    customScoreInput = input
                                    inputError = null
                                }
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.flame_simulator_input_label),
                                    fontSize = 11.sp
                                )
                            },
                            placeholder = {
                                Text(
                                    text = "0 - ∞",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val num = customScoreInput.toDoubleOrNull()
                                    if (num != null && num.isFinite() && num >= 0.0) {
                                        viewModel.previewFlameSimulation(num)
                                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                        view.playSoundEffect(SoundEffectConstants.CLICK)
                                        focusManager.clearFocus()
                                        inputError = null
                                    } else {
                                        inputError = ">= 0"
                                    }
                                }
                            ),
                            isError = inputError != null,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentCyan,
                                unfocusedBorderColor = if (isDarkTheme) Color(0x4038BDF8) else Color(0xFFCBD5E1),
                                focusedLabelColor = accentCyan,
                                focusedTextColor = if (isDarkTheme) Color.White else DayTextPrimary,
                                unfocusedTextColor = if (isDarkTheme) Color.White else DayTextPrimary,
                                cursorColor = accentCyan
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_flame_score_input")
                        )

                        GlassButton(
                            onClick = {
                                val num = customScoreInput.toDoubleOrNull()
                                if (num != null && num.isFinite() && num >= 0.0) {
                                    viewModel.previewFlameSimulation(num)
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    focusManager.clearFocus()
                                    inputError = null
                                } else {
                                    inputError = ">= 0"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accentCyan),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("sheet_apply_score_btn")
                        ) {
                            val applyGlass = com.example.ui.theme.LocalLiquidGlassConfig.current.customGlassEnabled
                            Text(
                                text = stringResource(R.string.flame_simulator_apply),
                                fontWeight = FontWeight.Bold,
                                color = if (applyGlass) LocalContentColor.current else if (isDarkTheme) Color.Black else Color.White
                            )
                        }
                    }

                    if (inputError != null) {
                        Text(
                            text = if (isAr) "أدخل قيمة موجبة (0 فأكثر)" else "Enter any non-negative value (>= 0)",
                            fontSize = 11.sp,
                            color = accentRose,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Adaptive Continuous Slider (0..30,000 primary scale, expands dynamically beyond)
                    val sliderMax = remember(currentScore) {
                        val safe = currentScore.coerceIn(0.0, 1_000_000_000.0)
                        if (safe <= FLAME_MAX_SCALE_SCORE) FLAME_MAX_SCALE_SCORE.toFloat()
                        else (((safe / 10000.0).toLong() + 1L) * 10000f).coerceAtMost(1_000_000_000f)
                    }
                    Slider(
                        value = currentScore.toFloat().coerceIn(0f, sliderMax),
                        onValueChange = {
                            viewModel.previewFlameSimulation(it.toDouble())
                            customScoreInput = String.format(Locale.US, "%.0f", it)
                        },
                        valueRange = 0f..sliderMax,
                        colors = SliderDefaults.colors(
                            thumbColor = stageBadgeColor,
                            activeTrackColor = stageBadgeColor,
                            inactiveTrackColor = if (isDarkTheme) Color(0x33FFFFFF) else Color(0x330F172A)
                        ),
                        modifier = Modifier.testTag("sheet_flame_score_slider")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Presets spanning Ice 0 through Obsidian Plasma Max Power 30,000+
                    val presets = listOf(
                        Pair("0", 0.0),
                        Pair("45", 45.0),
                        Pair("1,500", 1500.0),
                        Pair("7,500", 7500.0),
                        Pair("18,000", 18000.0),
                        Pair("27,500", 27500.0),
                        Pair(if (isAr) "30,000 (الطاقة القصوى)" else "30,000 (Max Plasma)", 30000.0),
                        Pair("50,000", 50000.0),
                        Pair("100,000", 100000.0)
                    )

                    val presetUseCustomGlass = com.example.ui.theme.LocalLiquidGlassConfig.current.customGlassEnabled
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { (label, value) ->
                            val isSelected = currentScore == value
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .then(
                                        if (presetUseCustomGlass) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = accentCyan,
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
                                                    if (isSelected) accentCyan.copy(alpha = if (isDarkTheme) 0.25f else 0.16f)
                                                    else if (isDarkTheme) Color(0x221E293B) else Color.White
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isSelected) accentCyan else if (isDarkTheme) Color(0x4038BDF8) else Color(0xFFCBD5E1),
                                                    RoundedCornerShape(8.dp)
                                                )
                                        }
                                    )
                                    .clickable {
                                        viewModel.previewFlameSimulation(value)
                                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                        view.playSoundEffect(SoundEffectConstants.CLICK)
                                        customScoreInput = value.toInt().toString()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) accentCyan else if (isDarkTheme) Color.White else DayTextPrimary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // SECTION 2: Flame System Config (Streak Shield, Haptics, Logs)
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                darkTheme = isDarkTheme
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isAr) "تفضيلات النظام" else "System Preferences",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = accentCyan,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    // Haptics Feedback Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = null,
                                tint = accentCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isAr) "الاهتزاز اللمسي التفاعلي" else "Tactile Haptic Feedback",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isAr) "اهتزازات خفيفة عند الضغط على الأزرار وتبدّل المراحل" else "Vibrations on buttons and state transitions",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = isHapticEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setHapticFeedbackEnabled(enabled)
                                HapticHelper.triggerActionHaptic(context, enabled)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = accentCyan
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Clear Activity Log Action Button
                    GlassButton(
                        onClick = onClearLogs,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentRose.copy(alpha = if (isDarkTheme) 0.16f else 0.12f)
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, accentRose.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = accentRose,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.flame_clear_history),
                            color = accentRose,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

/**
 * Luxury Continuous Endless-Loop Flame Level SeekBar (0 Ice -> 30,000 Obsidian Black Plasma Max Power).
 * Smoothly fills as Flame rises and empties as Flame lowers, with Ice crystal stasis at 0
 * and Obsidian Plasma cosmic lightning energy waves at 30,000.
 */
@Composable
private fun FlameLevelSeekBar(
    currentScore: Double,
    animatedScore: Double,
    stageBadgeColor: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val stage = getFlameStage(currentScore)
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl

    // Single seamless endless-loop driver: integer harmonics of [0..2π] wrap with zero jump.
    val infiniteTransition = rememberInfiniteTransition(label = "flame_seekbar_endless_loop")
    val loopProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "seekbar_loop_progress"
    )

    val progress = (animatedScore / FLAME_MAX_SCALE_SCORE).toFloat().coerceIn(0f, 1f)
    val clampedDisplayScore = currentScore.coerceAtLeast(0.0)
    val pct = ((clampedDisplayScore / FLAME_MAX_SCALE_SCORE) * 100.0).coerceIn(0.0, 100.0).roundToInt()

    val stageLabelRes = when (stage) {
        FlameVisualStage.FROZEN_STATIC -> R.string.flame_stage_frozen
        FlameVisualStage.ICE_CRACKING -> R.string.flame_stage_cracking
        FlameVisualStage.COLOR_GRADIENT -> R.string.flame_stage_gradient
        FlameVisualStage.FULLY_IGNITED -> R.string.flame_stage_ignited
        FlameVisualStage.SUPERNOVA_OVERLOAD -> R.string.flame_stage_supernova
        FlameVisualStage.OBSIDIAN_PLASMA -> R.string.flame_stage_obsidian
    }

    val formattedScore = remember(clampedDisplayScore) {
        if (clampedDisplayScore % 1.0 == 0.0) {
            String.format(Locale.US, "%,.0f", clampedDisplayScore)
        } else {
            String.format(Locale.US, "%,.1f", clampedDisplayScore)
        }
    }

    val wavePath = remember { Path() }

    Column(modifier = modifier) {
        // Header Row: Stage Badge + Numeric 0..30,000 Readout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(stageBadgeColor.copy(alpha = 0.16f))
                    .border(1.dp, stageBadgeColor.copy(alpha = 0.48f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(stageBadgeColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(stageLabelRes),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PlusJakartaSans,
                        color = stageBadgeColor,
                        modifier = Modifier.testTag("flame_seekbar_stage_badge")
                    )
                }
            }

            Text(
                text = "$formattedScore / 30,000 ($pct%)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PlusJakartaSans,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("flame_seekbar_progress_text")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // SeekBar Track + Endless-Loop Energy Waves + Plasma/Ice Thumb Orb
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .testTag("flame_level_seekbar")
        ) {
            val w = size.width
            val h = size.height
            val centerY = h / 2f
            val thumbRadius = 11.dp.toPx()
            val trackHeight = 14.dp.toPx()
            val trackRadius = trackHeight / 2f
            val trackLeft = thumbRadius
            val trackRight = w - thumbRadius
            val trackWidth = (trackRight - trackLeft).coerceAtLeast(1f)
            val trackTop = centerY - trackHeight / 2f

            val startX = if (isRtl) trackRight else trackLeft
            val endX = if (isRtl) trackLeft else trackRight
            val thumbX = if (isRtl) trackRight - progress * trackWidth else trackLeft + progress * trackWidth

            val loopRad = loopProgress * 2f * PI.toFloat()

            // 1. Recessed Obsidian Glass Track
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = if (isDarkTheme) {
                        listOf(Color(0xFF060913), Color(0xFF10182C))
                    } else {
                        listOf(Color(0xFFE2E8F0), Color(0xFFF8FAFC))
                    }
                ),
                topLeft = Offset(trackLeft, trackTop),
                size = Size(trackWidth, trackHeight),
                cornerRadius = CornerRadius(trackRadius, trackRadius)
            )

            // Subtle frost glint sweeping gently along empty track in endless loop
            val frostSweepCenter = if (isRtl) {
                trackRight - ((loopProgress + 0.5f) % 1f) * trackWidth
            } else {
                trackLeft + ((loopProgress + 0.5f) % 1f) * trackWidth
            }
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF7DD3FC).copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    startX = frostSweepCenter - trackWidth * 0.22f,
                    endX = frostSweepCenter + trackWidth * 0.22f
                ),
                topLeft = Offset(trackLeft, trackTop),
                size = Size(trackWidth, trackHeight),
                cornerRadius = CornerRadius(trackRadius, trackRadius)
            )

            // Quarter tick notches (25%, 50%, 75%)
            for (q in 1..3) {
                val frac = q * 0.25f
                val tx = if (isRtl) trackRight - frac * trackWidth else trackLeft + frac * trackWidth
                drawLine(
                    color = Color.White.copy(alpha = if (progress >= frac) 0.38f else 0.16f),
                    start = Offset(tx, trackTop + 2.5.dp.toPx()),
                    end = Offset(tx, trackTop + trackHeight - 2.5.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // 2. Active Filled Spectrum Segment (Ice 0 -> Cyan -> Orange -> Violet -> Obsidian Black Plasma 30,000)
            val fillSpan = kotlin.math.abs(thumbX - startX)
            if (fillSpan > 1f) {
                val clipLeft = kotlin.math.min(startX, thumbX)
                val clipRight = kotlin.math.max(startX, thumbX)

                // Soft underglow beneath active portion of the SeekBar
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF38BDF8).copy(alpha = 0.30f),
                            Color(0xFFF97316).copy(alpha = 0.35f),
                            stageBadgeColor.copy(alpha = 0.45f)
                        ),
                        startX = startX,
                        endX = thumbX
                    ),
                    topLeft = Offset(clipLeft, trackTop - 3.dp.toPx()),
                    size = Size(fillSpan, trackHeight + 6.dp.toPx()),
                    cornerRadius = CornerRadius(trackRadius + 3.dp.toPx(), trackRadius + 3.dp.toPx())
                )

                clipRect(
                    left = clipLeft,
                    top = trackTop - 2.dp.toPx(),
                    right = clipRight,
                    bottom = trackTop + trackHeight + 2.dp.toPx()
                ) {
                    // Full 0..30k gradient mapped to track extremes so color intensifies continuously as fill grows
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            0.00f to Color(0xFFBAE6FD), // 0: Glacial Ice
                            0.12f to Color(0xFF00E5FF), // Arctic Cyan
                            0.28f to Color(0xFFA855F7), // Plasma Violet transition
                            0.50f to Color(0xFFF97316), // Blazing Furnace Orange
                            0.72f to Color(0xFFE11D48), // Crimson Core
                            0.86f to Color(0xFF9333EA), // Ultraviolet Supernova
                            0.94f to Color(0xFF2E1065), // Abyssal Violet
                            1.00f to Color(0xFF090514), // 30,000: Obsidian Black Plasma Core
                            startX = startX,
                            endX = endX
                        ),
                        topLeft = Offset(trackLeft, trackTop),
                        size = Size(trackWidth, trackHeight),
                        cornerRadius = CornerRadius(trackRadius, trackRadius)
                    )

                    // Seamless endless-loop sinusoidal plasma current flowing along the filled SeekBar
                    wavePath.reset()
                    val waveSteps = 32
                    for (i in 0..waveSteps) {
                        val t = i.toFloat() / waveSteps
                        val wx = trackLeft + t * trackWidth
                        val directionalPhase = if (isRtl) t else (1f - t)
                        val dy = sin(directionalPhase * 6f * PI.toFloat() + loopRad * 2f) * (trackHeight * 0.24f)
                        val wy = centerY + dy
                        if (i == 0) wavePath.moveTo(wx, wy) else wavePath.lineTo(wx, wy)
                    }
                    drawPath(
                        path = wavePath,
                        color = if (progress > 0.78f) Color(0xFFE879F9).copy(alpha = 0.75f)
                        else Color.White.copy(alpha = 0.55f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Second counter-harmonic cyan ribbon for Obsidian Plasma richness
                    if (progress > 0.35f) {
                        wavePath.reset()
                        for (i in 0..waveSteps) {
                            val t = i.toFloat() / waveSteps
                            val wx = trackLeft + t * trackWidth
                            val directionalPhase = if (isRtl) t else (1f - t)
                            val dy = cos(directionalPhase * 8f * PI.toFloat() + loopRad * 3f) * (trackHeight * 0.20f)
                            val wy = centerY + dy
                            if (i == 0) wavePath.moveTo(wx, wy) else wavePath.lineTo(wx, wy)
                        }
                        drawPath(
                            path = wavePath,
                            color = Color(0xFF22D3EE).copy(alpha = (progress * 0.65f).coerceIn(0.2f, 0.75f)),
                            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Endless sliding luminous energy pulse travelling from start -> thumb
                    val pulseX = if (isRtl) {
                        startX - loopProgress * fillSpan
                    } else {
                        startX + loopProgress * fillSpan
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.85f),
                                stageBadgeColor.copy(alpha = 0.45f),
                                Color.Transparent
                            ),
                            center = Offset(pulseX, centerY),
                            radius = trackHeight * 1.4f
                        ),
                        radius = trackHeight * 1.4f,
                        center = Offset(pulseX, centerY)
                    )
                }
            }

            // Track crystal border
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF7DD3FC).copy(alpha = 0.55f),
                        stageBadgeColor.copy(alpha = 0.65f),
                        Color(0xFFE879F9).copy(alpha = if (progress > 0.8f) 0.90f else 0.35f)
                    ),
                    startX = startX,
                    endX = endX
                ),
                topLeft = Offset(trackLeft, trackTop),
                size = Size(trackWidth, trackHeight),
                cornerRadius = CornerRadius(trackRadius, trackRadius),
                style = Stroke(width = 1.1.dp.toPx())
            )

            // Specular upper glass reflection across filled/unfilled track
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(trackLeft + trackRadius, trackTop + 2.dp.toPx()),
                end = Offset(trackRight - trackRadius, trackTop + 2.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round
            )

            // 3. SeekBar Thumb Orb (Ice Crystal at 0 -> Inferno -> Obsidian Black-Hole Singularity at 30,000)
            val thumbCenter = Offset(thumbX, centerY)
            val breath = 1f + sin(loopRad * 2f) * 0.10f

            // Outer ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        stageBadgeColor.copy(alpha = 0.70f),
                        if (stage == FlameVisualStage.OBSIDIAN_PLASMA) Color(0xFF22D3EE).copy(alpha = 0.40f)
                        else Color(0xFF7DD3FC).copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    center = thumbCenter,
                    radius = thumbRadius * 1.85f * breath
                ),
                radius = thumbRadius * 1.85f * breath,
                center = thumbCenter
            )

            // Rotating endless dual-orbit corona ring
            val orbitSize = Size(thumbRadius * 2.15f, thumbRadius * 2.15f)
            val orbitTopLeft = Offset(thumbCenter.x - orbitSize.width / 2f, thumbCenter.y - orbitSize.height / 2f)
            val spinDeg = loopProgress * 360f
            drawArc(
                color = if (stage == FlameVisualStage.OBSIDIAN_PLASMA) Color(0xFF22D3EE) else Color.White.copy(alpha = 0.92f),
                startAngle = spinDeg,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = orbitTopLeft,
                size = orbitSize,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = stageBadgeColor,
                startAngle = spinDeg + 180f,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = orbitTopLeft,
                size = orbitSize,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )

            // Core thumb sphere
            val isObsidianPhase = stage == FlameVisualStage.OBSIDIAN_PLASMA
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isObsidianPhase) {
                        listOf(
                            Color(0xFF030208), // Pitch-black obsidian void center
                            Color(0xFF1A0733),
                            Color(0xFFE879F9)
                        )
                    } else if (stage <= FlameVisualStage.ICE_CRACKING) {
                        listOf(
                            Color(0xFFFFFFFF),
                            Color(0xFF7DD3FC),
                            Color(0xFF0284C7)
                        )
                    } else {
                        listOf(
                            Color(0xFFFFFFFF),
                            stageBadgeColor,
                            Color(0xFF0F172A)
                        )
                    },
                    center = thumbCenter,
                    radius = thumbRadius * 0.88f
                ),
                radius = thumbRadius * 0.88f,
                center = thumbCenter
            )

            // Crisp rim + 3D specular glint
            drawCircle(
                color = if (isObsidianPhase) Color(0xFFFDE047) else Color.White.copy(alpha = 0.92f),
                radius = thumbRadius * 0.88f,
                center = thumbCenter,
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = if (isObsidianPhase) 0.55f else 0.9f),
                radius = thumbRadius * 0.24f,
                center = Offset(thumbCenter.x - thumbRadius * 0.30f, thumbCenter.y - thumbRadius * 0.30f)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Scale Milestones Row (0 .. 7.5K .. 15K .. 22.5K .. 30,000)
        val milestones = listOf(
            0.0 to "0",
            7_500.0 to "7.5K",
            15_000.0 to "15K",
            22_500.0 to "22.5K",
            30_000.0 to "30,000"
        )
        val icePoleColor = if (isDarkTheme) Color(0xFF7DD3FC) else DayCyan
        val obsidianPoleColor = if (isDarkTheme) Color(0xFFE879F9) else DayPurple
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            milestones.forEach { (threshold, label) ->
                val reached = currentScore >= threshold
                Text(
                    text = label,
                    fontSize = 9.sp,
                    fontWeight = if (reached) FontWeight.ExtraBold else FontWeight.Medium,
                    fontFamily = PlusJakartaSans,
                    color = when {
                        threshold == 0.0 -> icePoleColor
                        threshold == 30_000.0 && reached -> obsidianPoleColor
                        reached -> stageBadgeColor
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Ice (0) <-> Obsidian Black Plasma Max Power (30,000) Poles Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AcUnit,
                    contentDescription = null,
                    tint = icePoleColor,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.flame_seekbar_ice_pole),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = icePoleColor
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.flame_seekbar_obsidian_pole),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = obsidianPoleColor
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = obsidianPoleColor,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

/**
 * Liquid Glass audit card for each recorded Flame event
 */
@Composable
private fun FlameAuditLogItemCard(
    entry: FlameLogEntry,
    currentLang: String = "ar",
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val isAr = currentLang == "ar"
    val timeFormat = remember { SimpleDateFormat("yyyy-MM-dd • HH:mm:ss", Locale.getDefault()) }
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

    val itemUseCustomGlass = com.example.ui.theme.LocalLiquidGlassConfig.current.customGlassEnabled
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

@Composable
private fun FlameDockPillButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    isDarkTheme: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glassConfig = com.example.ui.theme.LocalLiquidGlassConfig.current
    Row(
        modifier = modifier
            .height(48.dp)
            .then(
                if (glassConfig.customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = accent,
                        isDarkTheme = isDarkTheme,
                        isButton = true,
                        cornerRadiusOverrideDp = 14.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                        .border(1.dp, accent.copy(alpha = if (isDarkTheme) 0.45f else 0.35f), RoundedCornerShape(14.dp))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = PlusJakartaSans,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun FlameTrendSparklineCard(
    flameLogs: List<FlameLogEntry>,
    currentScore: Double,
    currentLang: String,
    accentCyan: Color,
    accentStage: Color,
    isDarkTheme: Boolean
) {
    val scores = remember(flameLogs, currentScore) {
        val logScores = flameLogs.take(20).reversed().map { it.resultingScore }
        when {
            logScores.size >= 2 -> logScores
            logScores.size == 1 -> listOf(logScores.first(), currentScore)
            else -> listOf(currentScore, currentScore)
        }
    }
    val minVal = remember(scores) { scores.minOrNull() ?: 0.0 }
    val maxVal = remember(scores) { scores.maxOrNull() ?: 0.0 }

    val sparkBg = if (isDarkTheme) Color(0x160F172A) else Color(0xFFF1F5F9)
    val sparkBorder = if (isDarkTheme) accentCyan.copy(alpha = 0.25f) else Color(0xFFCBD5E1)
    val titleLabel = when (currentLang) {
        "ar" -> "مسار تطور الشعلة"
        "fr" -> "Courbe d'évolution"
        else -> "Flame Trajectory"
    }

    val sparkUseCustomGlass = com.example.ui.theme.LocalLiquidGlassConfig.current.customGlassEnabled
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (sparkUseCustomGlass) {
                    Modifier.liquidGlassSurface(
                        accentColor = accentCyan,
                        secondaryColor = accentStage,
                        isDarkTheme = isDarkTheme,
                        isInnerPanel = true,
                        cornerRadiusOverrideDp = 14.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(sparkBg)
                        .border(1.dp, sparkBorder, RoundedCornerShape(14.dp))
                }
            )
            .padding(10.dp)
            .testTag("flame_trend_sparkline_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = titleLabel,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${String.format(Locale.US, "%.0f", minVal)} — ${String.format(Locale.US, "%.0f", maxVal)}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = accentStage
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
        ) {
            val w = size.width
            val h = size.height
            val padX = 6.dp.toPx()
            val padY = 8.dp.toPx()
            val usableW = (w - padX * 2f).coerceAtLeast(1f)
            val usableH = (h - padY * 2f).coerceAtLeast(1f)
            val span = (maxVal - minVal).coerceAtLeast(1.0)

            // Subtle baseline grid lines
            for (g in 0..2) {
                val gy = padY + (g / 2f) * usableH
                drawLine(
                    color = (if (isDarkTheme) Color.White else Color.Black).copy(alpha = 0.08f),
                    start = Offset(padX, gy),
                    end = Offset(w - padX, gy),
                    strokeWidth = 1f
                )
            }

            val pts = scores.mapIndexed { index, value ->
                val x = if (scores.size <= 1) padX + usableW / 2f
                else padX + (index.toFloat() / (scores.size - 1)) * usableW
                val normY = if (maxVal - minVal < 0.5) 0.5f else ((value - minVal) / span).toFloat()
                val y = padY + (1f - normY) * usableH
                Offset(x, y)
            }

            val linePath = Path()
            val fillPath = Path()
            pts.forEachIndexed { idx, pt ->
                if (idx == 0) {
                    linePath.moveTo(pt.x, pt.y)
                    fillPath.moveTo(pt.x, h - padY)
                    fillPath.lineTo(pt.x, pt.y)
                } else {
                    val prev = pts[idx - 1]
                    val midX = (prev.x + pt.x) / 2f
                    linePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                    fillPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                }
            }
            fillPath.lineTo(pts.last().x, h - padY)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accentStage.copy(alpha = 0.34f),
                        accentCyan.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                )
            )
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(listOf(accentCyan, accentStage)),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )

            // End marker dot
            val last = pts.last()
            drawCircle(
                color = accentStage.copy(alpha = 0.30f),
                radius = 7.dp.toPx(),
                center = last
            )
            drawCircle(
                color = accentStage,
                radius = 3.5.dp.toPx(),
                center = last
            )
        }
    }
}

