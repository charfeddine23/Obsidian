package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.R
import com.example.data.flame.FlameLogEntry
import com.example.ui.components.FLAME_MAX_SCALE_SCORE
import com.example.ui.components.FlameVisualStage
import com.example.ui.components.getFlameStage
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayPurple
import com.example.ui.theme.EditorialCapsuleButton
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.EditorialOutlinedCapsuleButton
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Dedicated Flame System Settings & Interactive Simulator Modal Bottom Sheet.
 * Opened whenever the user long-presses the Flame for 2 seconds.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FlameSettingsAndSimulatorSheet(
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
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentRose = palette.crimsonAccent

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
        containerColor = palette.cardBackground,
        scrimColor = Color.Black.copy(alpha = if (isDarkTheme) 0.70f else 0.45f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(palette.dividerColor)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
                .testTag("flame_settings_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(palette.sagePillBg)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = palette.sagePillText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.flame_settings_title),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = stringResource(R.string.flame_settings_subtitle),
                            fontSize = 11.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted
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
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.softSurface)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            EditorialSectionCard(
                palette = palette,
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                contentPadding = 16.dp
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
                                fontSize = 15.sp,
                                fontFamily = PlayfairDisplay,
                                color = palette.inkPrimary
                            )
                        }
                        Text(
                            text = if (isAr) {
                                "${String.format(Locale.US, "%.1f", currentScore)} نقطة"
                            } else {
                                "${String.format(Locale.US, "%.1f", currentScore)} pts"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            fontFamily = PlusJakartaSans,
                            color = stageBadgeColor
                        )
                    }

                    val restoredDisplay = String.format(Locale.US, "%.1f", preSimulationScore ?: currentScore)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.sagePillBg)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("sheet_simulator_restore_notice")
                    ) {
                        Text(
                            text = stringResource(R.string.flame_simulator_restore_notice, restoredDisplay),
                            fontSize = 11.5.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.sagePillText
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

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
                                    color = palette.inkMuted
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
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
                                focusedBorderColor = palette.ctaBackground,
                                unfocusedBorderColor = palette.cardBorder,
                                focusedLabelColor = palette.inkPrimary,
                                unfocusedLabelColor = palette.inkMuted,
                                focusedTextColor = palette.inkPrimary,
                                unfocusedTextColor = palette.inkPrimary,
                                cursorColor = palette.inkPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_flame_score_input")
                        )

                        EditorialCapsuleButton(
                            text = stringResource(R.string.flame_simulator_apply),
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
                            palette = palette,
                            testTag = "sheet_apply_score_btn"
                        )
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
                            inactiveTrackColor = palette.dividerColor
                        ),
                        modifier = Modifier.testTag("sheet_flame_score_slider")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { (label, value) ->
                            val isSelected = currentScore == value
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
                                        viewModel.previewFlameSimulation(value)
                                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                        view.playSoundEffect(SoundEffectConstants.CLICK)
                                        customScoreInput = value.toInt().toString()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlusJakartaSans,
                                    color = if (isSelected) palette.ctaContent else palette.inkPrimary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            EditorialSectionCard(
                palette = palette,
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                contentPadding = 16.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isAr) "تفضيلات النظام" else "System Preferences",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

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
                                tint = palette.sagePillText,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isAr) "الاهتزاز اللمسي التفاعلي" else "Tactile Haptic Feedback",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = if (isAr) "اهتزازات خفيفة عند الضغط على الأزرار وتبدّل المراحل" else "Vibrations on buttons and state transitions",
                                    fontSize = 10.5.sp,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkMuted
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
                                checkedThumbColor = palette.ctaContent,
                                checkedTrackColor = palette.ctaBackground
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    EditorialOutlinedCapsuleButton(
                        text = stringResource(R.string.flame_clear_history),
                        onClick = onClearLogs,
                        icon = Icons.Default.DeleteOutline,
                        contentColor = accentRose,
                        borderColor = accentRose.copy(alpha = 0.45f),
                        containerColor = accentRose.copy(alpha = if (isDarkTheme) 0.14f else 0.08f),
                        palette = palette,
                        modifier = Modifier.fillMaxWidth()
                    )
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
internal fun FlameLevelSeekBar(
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
                    val pulseRadius = trackHeight * 1.4f
                    if (pulseRadius >= 1f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.85f),
                                    stageBadgeColor.copy(alpha = 0.45f),
                                    Color.Transparent
                                ),
                                center = Offset(pulseX, centerY),
                                radius = pulseRadius
                            ),
                            radius = pulseRadius,
                            center = Offset(pulseX, centerY)
                        )
                    }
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
            val haloRadius = thumbRadius * 1.85f * breath
            if (haloRadius >= 1f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            stageBadgeColor.copy(alpha = 0.70f),
                            if (stage == FlameVisualStage.OBSIDIAN_PLASMA) Color(0xFF22D3EE).copy(alpha = 0.40f)
                            else Color(0xFF7DD3FC).copy(alpha = 0.25f),
                            Color.Transparent
                        ),
                        center = thumbCenter,
                        radius = haloRadius
                    ),
                    radius = haloRadius,
                    center = thumbCenter
                )
            }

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
            val coreThumbR = thumbRadius * 0.88f
            if (coreThumbR >= 1f) {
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
                        radius = coreThumbR
                    ),
                    radius = coreThumbR,
                    center = thumbCenter
                )
            }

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
 * Liquid Glass navigation card opening dedicated Flame sub-screens.
 */
@Composable
internal fun FlameSubScreenNavButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    isDarkTheme: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    EditorialSectionCard(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 68.dp)
            .testTag(testTag),
        cornerRadius = 22.dp,
        contentPadding = 16.dp,
        onClick = onClick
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
                        .background(accentColor.copy(alpha = if (isDarkTheme) 0.16f else 0.11f))
                        .border(1.dp, accentColor.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 11.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.softSurface)
                    .border(1.dp, palette.cardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = title,
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun FlameDockPillButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    isDarkTheme: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(palette.softSurface)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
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
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PlusJakartaSans,
            color = palette.inkPrimary,
            maxLines = 1
        )
    }
}

@Composable
internal fun FlameTrendSparklineCard(
    flameLogs: List<FlameLogEntry>,
    currentScore: Double,
    currentLang: String,
    accentCyan: Color,
    accentStage: Color,
    isDarkTheme: Boolean
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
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

    val titleLabel = when (currentLang) {
        "ar" -> "مسار تطور الشعلة"
        "fr" -> "Courbe d'évolution"
        else -> "Flame Trajectory"
    }

    EditorialInnerPanel(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("flame_trend_sparkline_card"),
        cornerRadius = 16.dp,
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = titleLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = palette.inkPrimary
            )
            Text(
                text = "${String.format(Locale.US, "%.0f", minVal)} — ${String.format(Locale.US, "%.0f", maxVal)}",
                fontSize = 11.sp,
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
