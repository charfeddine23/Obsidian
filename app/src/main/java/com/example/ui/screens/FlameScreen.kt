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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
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
import androidx.compose.ui.draw.alpha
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
import com.example.ui.theme.EditorialCapsuleButton
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.EditorialOutlinedCapsuleButton
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlameScreen(
    viewModel: IndividualViewModel,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onOpenRules: () -> Unit = {},
    onOpenActivityLog: () -> Unit = {}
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
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val cyanAccent = if (isDarkTheme) NeonCyan else DayCyan
    val amberAccent = palette.amberAccent
    val roseAccent = palette.crimsonAccent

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
            top = scaffoldPadding.calculateTopPadding() + 12.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            .size(200.dp)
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
                                    .size(200.dp)
                                    .scale(auraScale)
                                    .drawBehind {
                                        val radius = (size.minDimension / 2f) * (0.82f + holdProgress * 0.38f)
                                        if (size.minDimension >= 2f && radius >= 1f) {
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

                    Spacer(modifier = Modifier.height(6.dp))

                    // Score Display
                    Text(
                        text = String.format(Locale.US, "%.1f", animatedScore),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary,
                        letterSpacing = (-0.5).sp
                    )

                    Text(
                        text = stringResource(R.string.flame_total_points),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkMuted
                    )

                    Text(
                        text = stageSub,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = stageBadgeColor,
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Dynamic SeekBar Scale (0 Ice -> 30,000 Obsidian Black Plasma Max Power)
                    FlameLevelSeekBar(
                        currentScore = flameScore,
                        animatedScore = animatedScore.toDouble(),
                        stageBadgeColor = stageBadgeColor,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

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
                    fontSize = 18.sp,
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkPrimary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val deflameColor = if (isDarkTheme) Color(0xFF38BDF8) else DayCyan
                    val deflameBoostColor = if (isDarkTheme) NeonCyan else DayPurple
                    val girlColor = palette.crimsonAccent
                    val canCoolFlame = flameScore > 0.0
                    EditorialSectionCard(
                        palette = palette,
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (canCoolFlame) 1f else 0.45f)
                            .testTag("btn_deflame"),
                        cornerRadius = 22.dp,
                        contentPadding = 14.dp,
                        onClick = if (canCoolFlame) {
                            {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                showDeflameConfirmDialog = true
                            }
                        } else null
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(deflameColor.copy(alpha = if (isDarkTheme) 0.16f else 0.11f))
                                    .border(1.dp, deflameColor.copy(alpha = 0.40f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AcUnit,
                                    contentDescription = "Deflame",
                                    tint = deflameColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.btn_deflame_title),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                fontFamily = PlayfairDisplay,
                                color = palette.inkPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (pulseBonus > 0.0) deflameBoostColor.copy(alpha = 0.14f)
                                            else deflameColor.copy(alpha = 0.12f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = (if (pulseBonus > 0.0) deflameBoostColor else deflameColor).copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(50)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (isAr) "-$deflameFormatted نقطة" else "-$deflameFormatted PTS",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlusJakartaSans,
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

                    EditorialSectionCard(
                        palette = palette,
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (canCoolFlame) 1f else 0.45f)
                            .testTag("btn_girl"),
                        cornerRadius = 22.dp,
                        contentPadding = 14.dp,
                        onClick = if (canCoolFlame) {
                            {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                showGirlConfirmDialog = true
                            }
                        } else null
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(girlColor.copy(alpha = if (isDarkTheme) 0.16f else 0.11f))
                                    .border(1.dp, girlColor.copy(alpha = 0.40f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = "Girl",
                                    tint = girlColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.btn_girl_title),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                fontFamily = PlayfairDisplay,
                                color = palette.inkPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(girlColor.copy(alpha = 0.12f))
                                    .border(1.dp, girlColor.copy(alpha = 0.35f), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (isAr) "-$girlFormatted نقطة" else "-$girlFormatted PTS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlusJakartaSans,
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
            EditorialSectionCard(
                palette = palette,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("flame_analytics_summary_card"),
                cornerRadius = 24.dp,
                contentPadding = 16.dp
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
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(palette.sagePillBg)
                                    .border(1.dp, palette.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.sagePillText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.flame_analytics_title),
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                fontFamily = PlayfairDisplay,
                                color = palette.inkPrimary
                            )
                        }

                        val statusText = when {
                            flameScore > 24_000.0 -> stringResource(R.string.flame_status_obsidian)
                            flameScore > 12_000.0 -> stringResource(R.string.flame_status_overload)
                            flameScore > 3_000.0 -> stringResource(R.string.flame_status_critical)
                            flameScore > 60.0 -> stringResource(R.string.flame_status_heating)
                            flameScore > 30.0 -> stringResource(R.string.flame_status_cracking)
                            else -> stringResource(R.string.flame_status_stable)
                        }
                        EditorialPillBadge(
                            text = statusText,
                            palette = palette,
                            backgroundColor = stageBadgeColor.copy(alpha = if (isDarkTheme) 0.16f else 0.11f),
                            textColor = stageBadgeColor,
                            borderColor = stageBadgeColor.copy(alpha = 0.35f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EditorialInnerPanel(
                            palette = palette,
                            modifier = Modifier.weight(1f),
                            cornerRadius = 16.dp,
                            contentPadding = 10.dp
                        ) {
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
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f", peakScore),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = amberAccent
                            )
                        }

                        EditorialInnerPanel(
                            palette = palette,
                            modifier = Modifier.weight(1f),
                            cornerRadius = 16.dp,
                            contentPadding = 10.dp
                        ) {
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
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "+${String.format(Locale.US, "%.1f", totalGained)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = roseAccent
                            )
                        }

                        EditorialInnerPanel(
                            palette = palette,
                            modifier = Modifier.weight(1f),
                            cornerRadius = 16.dp,
                            contentPadding = 10.dp
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingDown,
                                    contentDescription = null,
                                    tint = palette.verifiedEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.flame_analytics_extinguished),
                                    fontSize = 10.sp,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "-${String.format(Locale.US, "%.1f", totalExtinguished)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.verifiedEmerald
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val totalActivity = (totalGained + totalExtinguished).coerceAtLeast(1.0)
                    val extRatio = (totalExtinguished / totalActivity).toFloat().coerceIn(0f, 1f)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.flame_analytics_efficiency),
                            fontSize = 11.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary
                        )
                        Text(
                            text = if (isAr) "معدل السيطرة ${(extRatio * 100).toInt()}%" else "${(extRatio * 100).toInt()}% Control Rate",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.verifiedEmerald
                        )
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.dividerColor)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(extRatio.coerceAtLeast(0.02f))
                                .height(7.dp)
                                .background(palette.verifiedEmerald)
                        )
                        Box(
                            modifier = Modifier
                                .weight((1f - extRatio).coerceAtLeast(0.02f))
                                .height(7.dp)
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

        // 5. Navigation Button for Dedicated Flame Rules Sub-Screen
        item(key = "flame_rules_nav_item") {
            FlameSubScreenNavButton(
                title = stringResource(R.string.flame_rules_title),
                subtitle = when (currentLang) {
                    "ar" -> "عرض تفاصيل قواعد الاحتساب والخصم (7 قواعد)"
                    "fr" -> "Afficher les règles de calcul et déduction (7)"
                    else -> "View accrual & deduction rules (7 rules)"
                },
                icon = Icons.Default.Info,
                accentColor = cyanAccent,
                isDarkTheme = isDarkTheme,
                testTag = "flame_rules_nav_btn",
                onClick = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    onOpenRules()
                }
            )
        }

        // 6. Navigation Button for Dedicated Flame Activity & Audit Log Sub-Screen
        item(key = "flame_activity_log_nav_item") {
            FlameSubScreenNavButton(
                title = stringResource(R.string.flame_activity_log_title),
                subtitle = when (currentLang) {
                    "ar" -> "${flameLogs.size} حدث مسجل • فتح سجل التدقيق والتصفية"
                    "fr" -> "${flameLogs.size} événements • Ouvrir le journal d'audit"
                    else -> "${flameLogs.size} recorded events • Open full audit log"
                },
                icon = Icons.Default.History,
                accentColor = amberAccent,
                isDarkTheme = isDarkTheme,
                testTag = "flame_activity_log_nav_btn",
                onClick = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    onOpenActivityLog()
                }
            )
        }
    }
}
