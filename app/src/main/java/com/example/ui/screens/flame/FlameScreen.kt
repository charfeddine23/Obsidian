package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.DeflameAdjustmentDialog
import com.example.ui.components.FlameVisualStage
import com.example.ui.components.FlameVisualizer
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LuxuryGlassConfirmDialog
import com.example.ui.components.StreakStartDateDialog
import com.example.ui.components.getFlameColors
import com.example.ui.components.getFlameStage
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.sin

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
        StreakStartDateDialog(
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
                    Spacer(modifier = Modifier.height(22.dp))

                    // Animated Flame Canvas with 2-second hold detector to open settings
                    Box(
                        modifier = Modifier
                            .width(224.dp)
                            .height(236.dp)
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
            FlameManualControlsSection(
                flameScore = flameScore,
                pulseElixirUsesLeft = pulseElixirUsesLeft,
                girlDeductionPoints = girlDeductionPoints,
                isAr = isAr,
                isDarkTheme = isDarkTheme,
                palette = palette,
                onDeflameClick = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    showDeflameConfirmDialog = true
                },
                onGirlClick = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    showGirlConfirmDialog = true
                }
            )
        }

        // 4. Flame Analytics Summary Card
        item {
            FlameAnalyticsSummaryCard(
                flameScore = flameScore,
                peakScore = peakScore,
                totalGained = totalGained,
                totalExtinguished = totalExtinguished,
                flameLogs = flameLogs,
                currentLang = currentLang,
                isAr = isAr,
                isDarkTheme = isDarkTheme,
                palette = palette,
                cyanAccent = cyanAccent,
                amberAccent = amberAccent,
                roseAccent = roseAccent,
                stageBadgeColor = stageBadgeColor
            )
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
