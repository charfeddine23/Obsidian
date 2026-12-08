package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.deviations.DeviationsManager
import com.example.ui.components.GlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LuxuryGlassConfirmDialog
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.CaveatHandwriting
import com.example.ui.theme.DayCyan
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
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * AAA-Quality Cinematic Jetpack Compose Implementation of "Deviations" in StrikePulse:
 * - 3D Volumetric Neon DNA Structure: Thick glowing volumetric 3D tubes rendered via multi-pass bloom,
 *   with an internal particle system of flowing energy dots and hydrogen-bond orbital rings.
 * - 60-90 FPS Drag-to-rotate with velocity spring physics and haptic milestones.
 * - Dynamic Cyber-Shadow Entity (The "Devil/Shadow" Overhaul): Menacing biomechanical claws physically
 *   wrapping around and squeezing the DNA based on "Shadow Grip" percentage, with glitch scanlines,
 *   blood-red ambient glow, and Baphomet horned demon silhouette at score 0.
 * - Dynamic Cyber-Angel Entity: Majestic luminous archangel wings, dual rotating sacred halos,
 *   and divine diamond lightning transmuting the DNA to pure white at score 10,000 (Gabriel).
 * - Pulsing Cyber Warning Bar: Intense alert bar reflecting real-time threat or celestial resonance.
 * - Dynamic Biological Energy Gauge & 50-Tier Biological Rank System.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviationsScreen(
    viewModel: IndividualViewModel,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled

    val flameScore by viewModel.flameScore.collectAsStateWithLifecycle()
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"

    var showInfoDialog by remember { mutableStateOf(false) }
    var showAllTiersSheet by remember { mutableStateOf(false) }
    var showRankLadderSheet by remember { mutableStateOf(false) }

    // Spring-reactive rotation angle for 3D DNA with velocity
    val manualAngleOffset = remember { Animatable(0f) }
    var lastHapticAngle by remember { mutableFloatStateOf(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "deviations_ambient")

    // Continuous 3D rotation
    val ambientRot by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_rot"
    )

    // Breathing pulse for halos and hazard glow
    val haloPulse by infiniteTransition.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )

    // Flowing phase for the internal particle system inside DNA tubes
    val particlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dna_particles"
    )

    // Glitch flicker phase for dark track
    val glitchPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glitch_phase"
    )

    // Warning bar strobe pulse
    val warningStrobe by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "warning_strobe"
    )

    // Derived Deviations Models
    val isDarkTrack = DeviationsManager.isDarkTrack(flameScore)
    val darkRank = remember(flameScore, currentLang) { DeviationsManager.getDarkRank(flameScore, currentLang) }
    val lightRank = remember(flameScore, currentLang) { DeviationsManager.getLightRank(flameScore, currentLang) }
    val bioTier = remember(flameScore, currentLang) { DeviationsManager.getBiologicalTier(flameScore, currentLang) }

    // Smooth animated flame score for fluid gauges and entities
    val animatedScore by animateFloatAsState(
        targetValue = flameScore.toFloat(),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "anim_score"
    )

    val totalDnaAngle = ambientRot + manualAngleOffset.value
    val cyanAccent = if (isDarkTheme) NeonCyan else DayCyan
    val roseAccent = if (isDarkTheme) NeonRose else DayRose
    val amberAccent = if (isDarkTheme) NeonAmber else DayOrange
    val scaffoldPadding = LocalScaffoldContentPadding.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("deviations_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 8.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. CENTRAL 3D VOLUMETRIC DNA CANVAS & MENACING CYBER-SHADOW / ANGEL HERO CARD
        item {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dna_hero_card"),
                shape = RoundedCornerShape(24.dp),
                darkTheme = isDarkTheme
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // THE MAJESTIC 3D VOLUMETRIC CANVAS
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(370.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .testTag("deviations_dna_canvas")
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        if (isDarkTrack) Color(0xFF1A060C) else Color(0xFF071228),
                                        if (isDarkTrack) Color(0xFF0A0205) else Color(0xFF040A18)
                                    )
                                )
                            )
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { /* Started drag */ },
                                    onDragEnd = {
                                        coroutineScope.launch {
                                            manualAngleOffset.animateTo(
                                                targetValue = manualAngleOffset.value,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessLow
                                                )
                                            )
                                        }
                                    },
                                    onDragCancel = { },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val delta = dragAmount.x * 0.016f
                                        val newAngle = manualAngleOffset.value + delta
                                        coroutineScope.launch {
                                            manualAngleOffset.snapTo(newAngle)
                                        }
                                        // Haptic tick on rotational milestone
                                        if (abs(newAngle - lastHapticAngle) > 0.6f) {
                                            lastHapticAngle = newAngle
                                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val centerX = w / 2f
                            val centerY = h / 2f

                            val currentScore = animatedScore.toDouble()

                            // Background Cyber-Grid
                            drawCyberGrid(w, h, isDarkTrack, haloPulse)

                            // 1. RENDER BACKGROUND ENTITY (Demonic Claws & Wings OR Angelic Ethereal Wings)
                            if (currentScore <= DeviationsManager.DARK_THRESHOLD) {
                                // CYBER-SHADOW ENTITY & CLAWS WRAPPING DNA
                                val grip = darkRank.gripProgress
                                drawCyberShadowClawsAndDemon(
                                    grip = grip,
                                    centerX = centerX,
                                    centerY = centerY,
                                    width = w,
                                    height = h,
                                    pulse = haloPulse,
                                    glitch = glitchPhase
                                )
                            } else {
                                // CYBER-ANGEL ENTITY WITH RADIANT WINGS & HALO
                                val approach = lightRank.approachProgress
                                val isPureWhiteTouch = currentScore >= 19990.0
                                drawCyberAngelEntity(
                                    approach = approach,
                                    isPureWhite = isPureWhiteTouch,
                                    centerX = centerX,
                                    centerY = centerY,
                                    width = w,
                                    height = h,
                                    pulse = haloPulse
                                )
                            }

                            // 2. RENDER 3D VOLUMETRIC NEON DNA STRUCTURE
                            val isPureWhite = currentScore >= 19990.0
                            val isShadowGripped = currentScore <= 50.0
                            val gripProgress = if (currentScore <= DeviationsManager.DARK_THRESHOLD) darkRank.gripProgress else 0f

                            drawVolumetricNeonDnaStructure(
                                rotationAngle = totalDnaAngle,
                                centerX = centerX,
                                centerY = centerY,
                                width = w,
                                height = h,
                                isPureWhite = isPureWhite,
                                isShadowGripped = isShadowGripped,
                                isDarkTrack = isDarkTrack,
                                haloPulse = haloPulse,
                                particlePhase = particlePhase,
                                gripProgress = gripProgress,
                                glitchPhase = if (isDarkTrack) glitchPhase else 0f
                            )
                        }

                        // Hint overlay at bottom of canvas
                        Text(
                            text = stringResource(R.string.deviations_dna_rotate_hint),
                            fontSize = 10.sp,
                            color = Color(0x9994A3B8),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // LUXURY CELESTIAL / SHADOW TRANSMISSION BAR + INFO BUTTON (below 3D DNA)
                    val isSanctified = !isDarkTrack && flameScore >= 19990.0
                    val infoAccent = when {
                        isDarkTrack -> roseAccent
                        isSanctified -> if (isDarkTheme) Color(0xFFE0F2FE) else DayCyan
                        else -> cyanAccent
                    }
                    val infoSecondaryAccent = if (isDarkTrack) amberAccent else if (isDarkTheme) NeonViolet else DayPurple
                    val infoBtnShape = RoundedCornerShape(16.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            PulsingCyberWarningBar(
                                isDarkTrack = isDarkTrack,
                                flameScore = flameScore,
                                darkRankTitle = darkRank.title,
                                lightRankTitle = lightRank.title,
                                gripProgress = darkRank.gripProgress,
                                approachProgress = lightRank.approachProgress,
                                strobe = warningStrobe,
                                isDarkTheme = isDarkTheme,
                                isAr = isAr
                            )
                        }

                        // Luxury Glass Info Action Button
                        val useCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .minimumInteractiveComponentSize()
                                .then(
                                    if (useCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            shape = infoBtnShape,
                                            accentColor = infoAccent,
                                            secondaryColor = infoSecondaryAccent,
                                            isDarkTheme = isDarkTheme,
                                            isButton = true,
                                            cornerRadiusOverrideDp = 18.dp
                                        )
                                    } else {
                                        Modifier
                                            .shadow(
                                                elevation = if (isDarkTheme) 10.dp else 4.dp,
                                                shape = infoBtnShape,
                                                ambientColor = infoAccent.copy(alpha = 0.35f),
                                                spotColor = infoSecondaryAccent.copy(alpha = 0.3f)
                                            )
                                            .clip(infoBtnShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        if (isDarkTheme) Color(0xE60B1528) else Color(0xFAFFFFFF),
                                                        infoAccent.copy(alpha = if (isDarkTheme) 0.22f else 0.14f)
                                                    )
                                                )
                                            )
                                            .border(
                                                width = 1.3.dp,
                                                brush = Brush.linearGradient(
                                                    listOf(
                                                        infoAccent.copy(alpha = 0.90f),
                                                        infoSecondaryAccent.copy(alpha = 0.72f),
                                                        infoAccent.copy(alpha = 0.45f)
                                                    )
                                                ),
                                                shape = infoBtnShape
                                            )
                                    }
                                )
                                .clickable {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    showInfoDialog = true
                                }
                                .testTag("deviations_info_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .then(
                                        if (useCustomGlass) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = infoAccent,
                                                isDarkTheme = isDarkTheme,
                                                isInnerPanel = true,
                                                cornerRadiusOverrideDp = 10.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(infoAccent.copy(alpha = if (isDarkTheme) 0.18f else 0.12f))
                                                .border(0.8.dp, infoAccent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = if (isAr) "معلومات" else "Info",
                                    tint = if (isDarkTheme && isSanctified) Color(0xFFFFFFFF) else infoAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // ENTITY & RANK STATUS BADGE
                    val statusUseCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (statusUseCustomGlass) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = if (isDarkTrack) roseAccent else cyanAccent,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 14.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isDarkTheme) Color(0x221E293B) else Color(0xFFF1F5F9))
                                        .border(
                                            1.dp,
                                            if (isDarkTheme) Color(0x3338BDF8) else Color(0x380284C7),
                                            RoundedCornerShape(14.dp)
                                        )
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        ) {
                            Text(
                                text = if (isDarkTrack) {
                                    if (isAr) "الرتبة المظلمة الحالية:" else "Current Dark Rank:"
                                } else {
                                    if (isAr) "الرتبة الملائكية الحالية:" else "Current Light Rank:"
                                },
                                fontSize = 11.sp,
                                color = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isDarkTrack) darkRank.title else lightRank.title,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = if (isDarkTrack) roseAccent else cyanAccent,
                                fontFamily = PlusJakartaSans,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isDarkTrack) {
                                    stringResource(R.string.deviations_grip_status, (darkRank.gripProgress * 100).toInt())
                                } else {
                                    stringResource(R.string.deviations_angel_status, (lightRank.approachProgress * 100).toInt())
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDarkTrack) roseAccent else if (isDarkTheme) Color.White else DayTextPrimary
                            )

                            // Small Grip Progress Bar
                            Box(
                                modifier = Modifier
                                    .width(90.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (isDarkTheme) Color(0x331E293B) else Color(0xFFCBD5E1))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (isDarkTrack) darkRank.gripProgress else lightRank.approachProgress)
                                        .height(4.dp)
                                        .background(if (isDarkTrack) roseAccent else cyanAccent)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 20-Rank Dark & Light Ladder Quick Trigger
                    val ladderAccent = if (isDarkTrack) roseAccent else cyanAccent
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .then(
                                if (statusUseCustomGlass) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = ladderAccent,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        isButton = true,
                                        cornerRadiusOverrideDp = 14.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ladderAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                                        .border(1.dp, ladderAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                }
                            )
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                showRankLadderSheet = true
                            }
                            .padding(horizontal = 14.dp)
                            .testTag("deviations_20_rank_ladder_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isDarkTrack) Icons.Default.LocalFireDepartment else Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = ladderAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when (currentLang) {
                                    "ar" -> "سلم الرتب الـ 20 (الظلال والنور)"
                                    "fr" -> "Échelle des 20 rangs (Ombre & Lumière)"
                                    else -> "20-Rank Dark & Light Ladder"
                                },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = PlusJakartaSans,
                                color = if (isDarkTheme) Color.White else DayTextPrimary
                            )
                        }
                        Text(
                            text = if (isDarkTrack) "#${darkRank.index}/20" else "#${lightRank.index}/20",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PlusJakartaSans,
                            color = ladderAccent
                        )
                    }
                }
            }
        }

        // 5. DYNAMIC BIOLOGICAL ENERGY GAUGE (ESTROGEN VS TESTOSTERONE)
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                darkTheme = isDarkTheme
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAr) "مؤشر التوازن البيولوجي (الطاقة الحيوية)" else "Biological Energy Equilibrium Gauge",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (isDarkTheme) Color.White else DayTextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        Text(
                            text = stringResource(R.string.deviations_tier_label, bioTier.index),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = amberAccent,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val tPercent = bioTier.testosteronePercent
                    val ePercent = bioTier.estrogenPercent

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0F172A))
                            .border(1.2.dp, Color(0x4038BDF8), RoundedCornerShape(14.dp))
                    ) {
                        val needleSize = 24.dp
                        val trackHorizontalMargin = 2.dp
                        val usableTravel = (maxWidth - needleSize - (trackHorizontalMargin * 2)).coerceAtLeast(0.dp)

                        // Background Dual-Pole Gradient
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFFF43F5E), // Estrogen Pink
                                            Color(0xFF8B5CF6), // Purple Equilibrium
                                            Color(0xFF06B6D4), // Cyan
                                            Color(0xFFF59E0B)  // Testosterone Amber
                                        )
                                    )
                                )
                        )

                        // Center Equilibrium Line
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .width(2.dp)
                                .height(28.dp)
                                .background(Color.White.copy(alpha = 0.7f))
                        )

                        // Animated Laser Needle / Marker
                        val animatedFraction by animateFloatAsState(
                            targetValue = tPercent.coerceIn(0f, 1f),
                            animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f),
                            label = "needle_pos"
                        )

                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = trackHorizontalMargin + (usableTravel * animatedFraction))
                                .size(needleSize)
                                .scale(haloPulse)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(2.5.dp, Color(0xFF0F172A), CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Percentage Readout Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isAr) "${(ePercent * 100).toInt()}% إستروجين" else "${(ePercent * 100).toInt()}% Estrogen",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color(0xFFFB7185) else DayRose
                        )
                        Text(
                            text = if (isAr) "نقطة التوازن: 50% / 50%" else "Equilibrium: 50% / 50%",
                            fontSize = 10.sp,
                            color = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary
                        )
                        Text(
                            text = if (isAr) "${(tPercent * 100).toInt()}% تيستوستيرون" else "${(tPercent * 100).toInt()}% Testosterone",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = cyanAccent
                        )
                    }
                }
            }
        }

        // 6. 50-TIER BIOLOGICAL PROGRESSION LUXURY CYBER-FRAME
        item {
            LuxuryCyberRankFrame(
                tier = bioTier,
                currentScore = flameScore,
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                onInspectAllTiers = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    showAllTiersSheet = true
                }
            )
        }
    }

    // ALL 50 TIERS INSPECTION MODAL BOTTOM SHEET
    if (showAllTiersSheet) {
        val tiersSheetCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
        ModalBottomSheet(
            onDismissRequest = { showAllTiersSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = when {
                tiersSheetCustomGlass && isDarkTheme -> Color(0xEA081122)
                tiersSheetCustomGlass -> Color(0xEBF1F6FD)
                isDarkTheme -> Color(0xFF0F172A)
                else -> Color(0xFFF8FAFC)
            },
            tonalElevation = 12.dp,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .testTag("deviations_all_tiers_sheet")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.deviations_inspect_tiers),
                            fontWeight = FontWeight.Black,
                            fontFamily = PlusJakartaSans,
                            fontSize = 18.sp,
                            color = if (isDarkTheme) Color.White else DayTextPrimary
                        )
                        Text(
                            text = if (isAr) {
                                "تدرّج المستويات البيولوجية من الأنثى المطلقة (1) إلى هرقل (50)"
                            } else {
                                "Progression from Absolute Feminine (1) to Hercules (50)"
                            },
                            fontSize = 11.sp,
                            color = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary
                        )
                    }

                    IconButton(
                        onClick = { showAllTiersSheet = false },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isAr) "إغلاق" else "Close",
                            tint = if (isDarkTheme) Color.Gray else DayTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val listState = rememberLazyListState(initialFirstVisibleItemIndex = (bioTier.index - 3).coerceAtLeast(0))
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tierList = if (isAr) DeviationsManager.BIOLOGICAL_50_TIERS else DeviationsManager.BIOLOGICAL_50_TIERS_EN
                    itemsIndexed(tierList) { idx, name ->
                        val tierNum = idx + 1
                        val isCurrent = tierNum == bioTier.index
                        val step = DeviationsManager.MAX_FLAME / 50.0
                        val minSc = (idx * step).toInt()
                        val maxSc = ((idx + 1) * step).toInt()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (tiersSheetCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = cyanAccent,
                                            isDarkTheme = isDarkTheme,
                                            selected = isCurrent,
                                            isInnerPanel = !isCurrent,
                                            cornerRadiusOverrideDp = 12.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isCurrent) cyanAccent.copy(alpha = if (isDarkTheme) 0.22f else 0.14f)
                                                else if (isDarkTheme) Color(0x221E293B) else Color.White
                                            )
                                            .border(
                                                1.dp,
                                                if (isCurrent) cyanAccent else if (isDarkTheme) Color(0x15FFFFFF) else Color(0xFFCBD5E1),
                                                RoundedCornerShape(12.dp)
                                            )
                                    }
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isCurrent) cyanAccent
                                            else if (isDarkTheme) Color(0x22FFFFFF) else Color(0xFFE2E8F0)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$tierNum",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isCurrent) {
                                            if (isDarkTheme) Color.Black else Color.White
                                        } else {
                                            if (isDarkTheme) Color.White else DayTextPrimary
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (isCurrent) cyanAccent else if (isDarkTheme) Color.White else DayTextPrimary
                                    )
                                    Text(
                                        text = if (isAr) "$minSc - $maxSc نقطة" else "$minSc - $maxSc PTS",
                                        fontSize = 10.sp,
                                        color = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary
                                    )
                                }
                            }

                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(cyanAccent.copy(alpha = 0.20f))
                                        .border(1.dp, cyanAccent, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (isAr) "المستوى الحالي" else "Current Tier",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = cyanAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 20-RANK DARK & LIGHT LADDER MODAL SHEET
    if (showRankLadderSheet) {
        val ladderUseCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
        ModalBottomSheet(
            onDismissRequest = { showRankLadderSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = when {
                ladderUseCustomGlass && isDarkTheme -> Color(0xEA081122)
                ladderUseCustomGlass -> Color(0xEBF1F6FD)
                isDarkTheme -> Color(0xFF0F172A)
                else -> Color(0xFFF8FAFC)
            },
            tonalElevation = 12.dp,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            var showDarkTrackTab by remember(isDarkTrack) { mutableStateOf(isDarkTrack) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .testTag("deviations_rank_ladder_sheet")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (currentLang) {
                                "ar" -> "سلم الرتب المزدوج (20 + 20)"
                                "fr" -> "Hiérarchie double (20 + 20)"
                                else -> "Dual Track 20-Rank Ladder"
                            },
                            fontWeight = FontWeight.Black,
                            fontFamily = PlusJakartaSans,
                            fontSize = 18.sp,
                            color = if (isDarkTheme) Color.White else DayTextPrimary
                        )
                        Text(
                            text = when (currentLang) {
                                "ar" -> "نقاطك الحالية: ${flameScore.toInt()} • الفارق والرتبة القادمة"
                                "fr" -> "Score actuel : ${flameScore.toInt()} • Prochain palier"
                                else -> "Current Score: ${flameScore.toInt()} • Track threshold & delta"
                            },
                            fontSize = 11.sp,
                            color = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary
                        )
                    }
                    IconButton(
                        onClick = { showRankLadderSheet = false },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isAr) "إغلاق" else "Close",
                            tint = if (isDarkTheme) Color.Gray else DayTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val darkBtnBg = if (showDarkTrackTab) roseAccent.copy(alpha = 0.22f)
                    else if (isDarkTheme) Color(0x1E1E293B) else Color(0xFFF1F5F9)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .then(
                                if (ladderUseCustomGlass) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = roseAccent,
                                        isDarkTheme = isDarkTheme,
                                        selected = showDarkTrackTab,
                                        isButton = true,
                                        cornerRadiusOverrideDp = 14.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(darkBtnBg)
                                        .border(
                                            1.dp,
                                            if (showDarkTrackTab) roseAccent else Color(0x3364748B),
                                            RoundedCornerShape(14.dp)
                                        )
                                }
                            )
                            .clickable { showDarkTrackTab = true }
                            .testTag("ladder_tab_dark"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (currentLang) {
                                "ar" -> "مسار الظلال (0 - 2K)"
                                "fr" -> "Ombre (0 - 2K)"
                                else -> "Shadow (0 - 2K)"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (showDarkTrackTab) roseAccent else if (isDarkTheme) Color(0xFFCBD5E1) else DayTextPrimary
                        )
                    }

                    val lightBtnBg = if (!showDarkTrackTab) cyanAccent.copy(alpha = 0.22f)
                    else if (isDarkTheme) Color(0x1E1E293B) else Color(0xFFF1F5F9)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .then(
                                if (ladderUseCustomGlass) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = cyanAccent,
                                        isDarkTheme = isDarkTheme,
                                        selected = !showDarkTrackTab,
                                        isButton = true,
                                        cornerRadiusOverrideDp = 14.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(lightBtnBg)
                                        .border(
                                            1.dp,
                                            if (!showDarkTrackTab) cyanAccent else Color(0x3364748B),
                                            RoundedCornerShape(14.dp)
                                        )
                                }
                            )
                            .clickable { showDarkTrackTab = false }
                            .testTag("ladder_tab_light"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (currentLang) {
                                "ar" -> "مسار النور (2K - 20K)"
                                "fr" -> "Lumière (2K - 20K)"
                                else -> "Light (2K - 20K)"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (!showDarkTrackTab) cyanAccent else if (isDarkTheme) Color(0xFFCBD5E1) else DayTextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(440.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showDarkTrackTab) {
                        val darkTitles = if (isAr) DeviationsManager.DARK_RANKS else DeviationsManager.DARK_RANKS_EN
                        val step = DeviationsManager.DARK_THRESHOLD / 20.0
                        itemsIndexed(darkTitles) { idx, title ->
                            val rankNum = idx + 1
                            val minSc = (DeviationsManager.DARK_THRESHOLD - (idx + 1) * step).coerceAtLeast(0.0).toInt()
                            val maxSc = (DeviationsManager.DARK_THRESHOLD - idx * step).toInt()
                            val isCurrent = isDarkTrack && rankNum == darkRank.index
                            val rowAccent = roseAccent
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (ladderUseCustomGlass) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = rowAccent,
                                                isDarkTheme = isDarkTheme,
                                                selected = isCurrent,
                                                isInnerPanel = !isCurrent,
                                                cornerRadiusOverrideDp = 12.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (isCurrent) rowAccent.copy(alpha = if (isDarkTheme) 0.22f else 0.14f)
                                                    else if (isDarkTheme) Color(0x221E293B) else Color.White
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isCurrent) rowAccent else if (isDarkTheme) Color(0x18FFFFFF) else Color(0xFFCBD5E1),
                                                    RoundedCornerShape(12.dp)
                                                )
                                        }
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (isCurrent) rowAccent else if (isDarkTheme) Color(0x22FFFFFF) else Color(0xFFE2E8F0)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$rankNum",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (isCurrent) Color.White else if (isDarkTheme) Color.White else DayTextPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (isCurrent) rowAccent else if (isDarkTheme) Color.White else DayTextPrimary
                                        )
                                        Text(
                                            text = if (isAr) "$minSc - $maxSc نقطة" else "$minSc - $maxSc PTS",
                                            fontSize = 10.sp,
                                            color = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary
                                        )
                                    }
                                }
                                val ptsDelta = (flameScore - maxSc).toInt()
                                Text(
                                    text = when {
                                        isCurrent -> if (isAr) "الحالي" else "Active"
                                        isDarkTrack && flameScore > maxSc -> if (isAr) "-$ptsDelta نقطة" else "-$ptsDelta pts"
                                        else -> if (isAr) "تم تجاوزه" else "Passed"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) rowAccent else if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary
                                )
                            }
                        }
                    } else {
                        val lightTitles = if (isAr) DeviationsManager.LIGHT_RANKS else DeviationsManager.LIGHT_RANKS_EN
                        val step = (DeviationsManager.MAX_FLAME - 2001.0) / 20.0
                        itemsIndexed(lightTitles) { idx, title ->
                            val rankNum = idx + 1
                            val minSc = (2001.0 + idx * step).toInt()
                            val maxSc = (2001.0 + (idx + 1) * step).toInt()
                            val isCurrent = !isDarkTrack && rankNum == lightRank.index
                            val rowAccent = cyanAccent
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (ladderUseCustomGlass) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = rowAccent,
                                                isDarkTheme = isDarkTheme,
                                                selected = isCurrent,
                                                isInnerPanel = !isCurrent,
                                                cornerRadiusOverrideDp = 12.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (isCurrent) rowAccent.copy(alpha = if (isDarkTheme) 0.22f else 0.14f)
                                                    else if (isDarkTheme) Color(0x221E293B) else Color.White
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isCurrent) rowAccent else if (isDarkTheme) Color(0x18FFFFFF) else Color(0xFFCBD5E1),
                                                    RoundedCornerShape(12.dp)
                                                )
                                        }
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (isCurrent) rowAccent else if (isDarkTheme) Color(0x22FFFFFF) else Color(0xFFE2E8F0)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$rankNum",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (isCurrent) {
                                                if (isDarkTheme) Color.Black else Color.White
                                            } else if (isDarkTheme) {
                                                Color.White
                                            } else {
                                                DayTextPrimary
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (isCurrent) rowAccent else if (isDarkTheme) Color.White else DayTextPrimary
                                        )
                                        Text(
                                            text = if (isAr) "$minSc - $maxSc نقطة" else "$minSc - $maxSc PTS",
                                            fontSize = 10.sp,
                                            color = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary
                                        )
                                    }
                                }
                                val needPts = (minSc - flameScore).toInt().coerceAtLeast(0)
                                Text(
                                    text = when {
                                        isCurrent -> if (isAr) "الحالي" else "Active"
                                        flameScore < minSc -> if (isAr) "+$needPts نقطة" else "+$needPts pts"
                                        else -> "✓"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) rowAccent else if (flameScore >= minSc) NeonEmerald else if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // INFO EXPLANATION DIALOG
    if (showInfoDialog) {
        val infoMsg = if (isAr) {
            "1. مسار الظلال (0 - 2000 نقطة): يقترب كيان الظل السيبراني كلما انخفضت النقاط نحو الصفر حتى يمسك بالـ DNA بالكامل مع 20 رتبة مظلمة تنتهي بـ «بافوميت».\n\n" +
                "2. مسار النور الملائكي (2001 - 20000 نقطة): يقترب الملاك السيبراني بأجنحته النورانية ويتحوّل الـ DNA إلى الأبيض الخالص عند بلوغ 20,000 نقطة مع 20 رتبة تنتهي بـ «جبريل».\n\n" +
                "3. مقياس الطاقة البيولوجية و50 مستوى: يتأرجح بين الإستروجين والتيستوستيرون من «الأنثى المطلقة» إلى «هرقل»."
        } else {
            "1. Shadow Track (0 - 2,000 pts): The cyber-shadow entity closes in as your score drops toward 0 across 20 dark ranks ending with Baphomet.\n\n" +
                "2. Angelic Light Track (2,001 - 20,000 pts): The cyber-angel approaches with radiant wings across 20 light ranks ending with Gabriel.\n\n" +
                "3. Biological Energy & 50 Tiers: Shifts between Estrogen and Testosterone across 50 tiers from Absolute Feminine to Hercules."
        }
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.deviations_title),
            message = infoMsg,
            confirmLabel = if (isAr) "حسناً" else "OK",
            icon = Icons.Default.Info,
            accentColor = cyanAccent,
            isDestructive = false,
            isDarkTheme = isDarkTheme,
            useDialogWindow = true,
            onConfirm = { showInfoDialog = false },
            onDismiss = { showInfoDialog = false }
        )
    }
}

/**
 * Pulsing Cyber Warning Bar: Reflects immediate system hazard or celestial resonance
 */
@Composable
fun PulsingCyberWarningBar(
    isDarkTrack: Boolean,
    flameScore: Double,
    darkRankTitle: String,
    lightRankTitle: String,
    gripProgress: Float,
    approachProgress: Float,
    strobe: Float,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    isAr: Boolean = false
) {
    val isSanctified = !isDarkTrack && flameScore >= 19990.0
    val isOverload = isDarkTrack && flameScore <= 0.0

    val primaryAccent = when {
        isDarkTrack -> if (isDarkTheme) NeonRose else DayRose
        isSanctified -> if (isDarkTheme) Color(0xFFE0F2FE) else DayCyan
        else -> if (isDarkTheme) NeonCyan else DayCyan
    }
    val secondaryAccent = when {
        isDarkTrack -> if (isDarkTheme) NeonAmber else DayOrange
        isSanctified -> if (isDarkTheme) NeonCyan else DayPurple
        else -> if (isDarkTheme) NeonViolet else DayPurple
    }

    val statusTag = when {
        isOverload -> if (isAr) "تجاوز حرج" else "SYSTEM OVERLOAD"
        isDarkTrack -> if (isAr) "تحذير الظلال" else "SHADOW HAZARD"
        isSanctified -> if (isAr) "نور ماسي خالص" else "PURE DIAMOND LIGHT"
        else -> if (isAr) "رنين سماوي" else "CELESTIAL HARMONY"
    }

    val warningText = when {
        isOverload -> stringResource(R.string.deviations_baphomet_overload)
        isDarkTrack -> stringResource(
            R.string.deviations_warning_shadow_hazard,
            (gripProgress * 100).toInt(),
            darkRankTitle
        )
        isSanctified -> stringResource(R.string.deviations_gabriel_ascension)
        else -> stringResource(
            R.string.deviations_harmonic_resonance,
            (approachProgress * 100).toInt(),
            lightRankTitle
        )
    }

    val barShape = RoundedCornerShape(18.dp)
    val cardBaseColor = if (isDarkTheme) {
        when {
            isDarkTrack -> Color(0xEB1B070E)
            isSanctified -> Color(0xEB0A182D)
            else -> Color(0xEB091426)
        }
    } else {
        Color(0xFAFFFFFF)
    }

    val borderBrush = remember(isDarkTrack, isSanctified, strobe, isDarkTheme) {
        Brush.linearGradient(
            colors = listOf(
                primaryAccent.copy(alpha = (0.55f + 0.45f * strobe).coerceIn(0f, 1f)),
                secondaryAccent.copy(alpha = (0.45f + 0.40f * strobe).coerceIn(0f, 1f)),
                primaryAccent.copy(alpha = 0.78f)
            )
        )
    }

    val barUseCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (barUseCustomGlass) {
                    Modifier.liquidGlassSurface(
                        shape = barShape,
                        accentColor = primaryAccent,
                        secondaryColor = secondaryAccent,
                        isDarkTheme = isDarkTheme,
                        cornerRadiusOverrideDp = 18.dp
                    )
                } else {
                    Modifier
                        .shadow(
                            elevation = if (isDarkTheme) 12.dp else 5.dp,
                            shape = barShape,
                            ambientColor = primaryAccent.copy(alpha = 0.30f),
                            spotColor = secondaryAccent.copy(alpha = 0.25f)
                        )
                        .clip(barShape)
                        .background(cardBaseColor)
                        .drawWithCache {
                            val glowCenter = Offset(size.width * 0.18f, size.height * 0.35f)
                            val glowRadius = size.width * 0.78f
                            val ambientGlow = if (size.minDimension >= 2f && glowRadius >= 1f) {
                                Brush.radialGradient(
                                    colors = listOf(
                                        primaryAccent.copy(alpha = if (isSanctified) 0.22f else 0.16f),
                                        secondaryAccent.copy(alpha = 0.08f),
                                        Color.Transparent
                                    ),
                                    center = glowCenter,
                                    radius = glowRadius
                                )
                            } else {
                                null
                            }
                            val topHighlight = if (isDarkTheme) Color(0x55FFFFFF) else Color(0x99FFFFFF)
                            val inset = 14.dp.toPx()
                            val lineY = 1.dp.toPx()
                            val lineWidth = 1.2.dp.toPx()
                            onDrawBehind {
                                if (ambientGlow != null) {
                                    drawCircle(brush = ambientGlow, radius = glowRadius, center = glowCenter)
                                }
                                drawLine(
                                    color = topHighlight,
                                    start = Offset(inset, lineY),
                                    end = Offset(size.width - inset, lineY),
                                    strokeWidth = lineWidth
                                )
                            }
                        }
                        .border(
                            width = if (isSanctified || (isDarkTrack && gripProgress > 0.8f)) 1.5.dp else 1.2.dp,
                            brush = borderBrush,
                            shape = barShape
                        )
                }
            )
            .padding(horizontal = 13.dp, vertical = 11.dp)
            .testTag("deviations_warning_bar")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Jeweled Crest Emblem
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                primaryAccent.copy(alpha = 0.28f * strobe + 0.10f),
                                secondaryAccent.copy(alpha = 0.22f)
                            )
                        )
                    )
                    .border(
                        1.1.dp,
                        primaryAccent.copy(alpha = 0.75f),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDarkTrack) Icons.Default.Warning else Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = if (isDarkTheme && isSanctified) Color.White else primaryAccent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = statusTag,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PlusJakartaSans,
                    letterSpacing = 1.1.sp,
                    color = primaryAccent
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = warningText,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = if (isDarkTheme) {
                        when {
                            isSanctified -> Color(0xFFF8FAFC)
                            isDarkTrack -> Color(0xFFFFF1F2)
                            else -> Color(0xFFF0FDF4)
                        }
                    } else {
                        DayTextPrimary
                    },
                    letterSpacing = 0.15.sp
                )
            }
        }
    }
}

/**
 * Draws Cyber-Grid and ambient background lighting
 */
fun DrawScope.drawCyberGrid(width: Float, height: Float, isDarkTrack: Boolean, pulse: Float) {
    val gridColor = if (isDarkTrack) Color(0x18EF4444) else Color(0x1438BDF8)
    val horizonY = height * 0.85f

    // Horizontal grid lines
    var y = horizonY
    var step = 8f
    while (y < height) {
        drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(width, y),
            strokeWidth = 1f
        )
        y += step
        step *= 1.35f
    }

    // Perspective lines
    val vanishingX = width / 2f
    val vanishingY = horizonY - 40f
    val lineCount = 9
    for (i in 0..lineCount) {
        val bottomX = (width / lineCount) * i
        drawLine(
            color = gridColor,
            start = Offset(vanishingX, vanishingY),
            end = Offset(bottomX, height),
            strokeWidth = 1f
        )
    }

    // Dynamic ambient glow sphere
    val glowColor = if (isDarkTrack) Color(0x35EF4444) else Color(0x2838BDF8)
    val glowRadius = width * 0.55f * pulse
    if (glowRadius >= 1f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor, Color.Transparent),
                center = Offset(width / 2f, height / 2f),
                radius = glowRadius
            ),
            radius = glowRadius
        )
    }
}

/**
 * Draws the Menacing Cyber-Shadow Entity (Score 0 to 1000):
 * - Bio-mechanical demonic claws reaching from flanks and wrapping tightly around DNA rungs
 * - Menacing horned silhouette with glowing red eyes and cybernetic wings
 * - Glitch lines & chromatic distortion as grip approaches 1.0 (Baphomet at 0)
 */
fun DrawScope.drawCyberShadowClawsAndDemon(
    grip: Float, // 0.0 at 1000 to 1.0 at 0
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float,
    pulse: Float,
    glitch: Float
) {
    val scale = 0.65f + grip * 0.55f
    val entityAlpha = (0.25f + grip * 0.72f).coerceIn(0.15f, 0.98f)

    // Dark void background core
    val voidRadius = width * (0.60f * scale * pulse)
    if (voidRadius >= 1f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x99450A0A).copy(alpha = entityAlpha * 0.65f),
                    Color(0x66180505).copy(alpha = entityAlpha * 0.45f),
                    Color.Transparent
                ),
                center = Offset(centerX, centerY - 20f),
                radius = voidRadius
            ),
            radius = voidRadius
        )
    }

    // Menacing Demonic Wings
    val wingSpan = width * (0.42f + grip * 0.22f)
    val wingHeight = height * (0.35f + grip * 0.15f)

    val leftWing = Path().apply {
        moveTo(centerX - 10f, centerY - 40f)
        cubicTo(
            centerX - wingSpan * 0.5f, centerY - wingHeight * 0.8f,
            centerX - wingSpan, centerY - wingHeight * 0.4f,
            centerX - wingSpan * 0.95f, centerY + 20f
        )
        cubicTo(
            centerX - wingSpan * 0.6f, centerY + 80f,
            centerX - 40f, centerY + 20f,
            centerX - 10f, centerY - 20f
        )
        close()
    }

    val rightWing = Path().apply {
        moveTo(centerX + 10f, centerY - 40f)
        cubicTo(
            centerX + wingSpan * 0.5f, centerY - wingHeight * 0.8f,
            centerX + wingSpan, centerY - wingHeight * 0.4f,
            centerX + wingSpan * 0.95f, centerY + 20f
        )
        cubicTo(
            centerX + wingSpan * 0.6f, centerY + 80f,
            centerX + 40f, centerY + 20f,
            centerX + 10f, centerY - 20f
        )
        close()
    }

    drawPath(leftWing, color = Color(0x331E050B).copy(alpha = entityAlpha))
    drawPath(leftWing, color = Color(0xFFEF4444).copy(alpha = entityAlpha * 0.7f), style = Stroke(width = 2.2f * scale))
    drawPath(rightWing, color = Color(0x331E050B).copy(alpha = entityAlpha))
    drawPath(rightWing, color = Color(0xFFEF4444).copy(alpha = entityAlpha * 0.7f), style = Stroke(width = 2.2f * scale))

    // Horned Demonic Head (Baphomet Silhouette)
    val headPath = Path().apply {
        moveTo(centerX - 35f * scale, centerY - 65f * scale)
        cubicTo(
            centerX - 75f * scale, centerY - 120f * scale,
            centerX - 65f * scale, centerY - 170f * scale,
            centerX - 20f * scale, centerY - 135f * scale
        )
        lineTo(centerX, centerY - 95f * scale)
        lineTo(centerX + 20f * scale, centerY - 135f * scale)
        cubicTo(
            centerX + 65f * scale, centerY - 170f * scale,
            centerX + 75f * scale, centerY - 120f * scale,
            centerX + 35f * scale, centerY - 65f * scale
        )
        lineTo(centerX + 18f * scale, centerY - 30f * scale)
        lineTo(centerX, centerY - 18f * scale)
        lineTo(centerX - 18f * scale, centerY - 30f * scale)
        close()
    }

    drawPath(headPath, color = Color(0xFF140306).copy(alpha = entityAlpha))
    drawPath(headPath, color = Color(0xFFEF4444).copy(alpha = entityAlpha * 0.9f), style = Stroke(width = 2.5f * scale))

    // Forehead Runic Pentagram Node
    drawCircle(
        color = Color(0xFFEF4444).copy(alpha = entityAlpha),
        radius = 4f * scale * pulse,
        center = Offset(centerX, centerY - 80f * scale)
    )

    // Piercing Crimson Eyes with Laser Trails
    val eyeY = centerY - 60f * scale
    val eyeGlowRadius = 5.5f * scale * pulse
    drawCircle(color = Color(0xFFFF0055), radius = eyeGlowRadius, center = Offset(centerX - 15f * scale, eyeY))
    drawCircle(color = Color.White, radius = eyeGlowRadius * 0.45f, center = Offset(centerX - 15f * scale, eyeY))
    drawCircle(color = Color(0xFFFF0055), radius = eyeGlowRadius, center = Offset(centerX + 15f * scale, eyeY))
    drawCircle(color = Color.White, radius = eyeGlowRadius * 0.45f, center = Offset(centerX + 15f * scale, eyeY))

    // BIOMECHANICAL CLAWS WRAPPING TIGHTLY AROUND THE DNA
    val clawReach = grip * (width * 0.42f)
    if (grip > 0.08f) {
        val clawCenterY = centerY + 15f
        // Left Robotic Arm & Claws reaching inward
        val leftArmStart = Offset(centerX - width * 0.48f, clawCenterY - 30f)
        val leftJoint = Offset(centerX - width * 0.48f + clawReach * 0.6f, clawCenterY - 15f)
        val leftPalm = Offset(centerX - width * 0.48f + clawReach, clawCenterY)

        // Draw arm segments
        drawLine(color = Color(0xFFEF4444).copy(alpha = entityAlpha), start = leftArmStart, end = leftJoint, strokeWidth = 5f * scale, cap = StrokeCap.Round)
        drawLine(color = Color(0xFFEF4444).copy(alpha = entityAlpha), start = leftJoint, end = leftPalm, strokeWidth = 4f * scale, cap = StrokeCap.Round)
        drawCircle(color = Color.White, radius = 3.5f * scale, center = leftJoint)

        // 3 curved talons gripping the DNA
        for (f in -1..1) {
            val talonTip = Offset(leftPalm.x + 24f * grip, leftPalm.y + f * 14f * scale + sin(pulse) * 4f)
            val talonPath = Path().apply {
                moveTo(leftPalm.x, leftPalm.y + f * 8f)
                cubicTo(leftPalm.x + 12f, leftPalm.y + f * 16f, leftPalm.x + 20f, leftPalm.y + f * 12f, talonTip.x, talonTip.y)
            }
            drawPath(talonPath, color = Color(0xFFEF4444).copy(alpha = entityAlpha), style = Stroke(width = 3f * scale, cap = StrokeCap.Round))
            // Electric clench sparks when tightly gripping
            if (grip > 0.75f) {
                drawCircle(color = Color.White, radius = 2.5f * pulse, center = talonTip)
            }
        }

        // Right Robotic Arm & Claws reaching inward
        val rightArmStart = Offset(centerX + width * 0.48f, clawCenterY + 30f)
        val rightJoint = Offset(centerX + width * 0.48f - clawReach * 0.6f, clawCenterY + 15f)
        val rightPalm = Offset(centerX + width * 0.48f - clawReach, clawCenterY)

        drawLine(color = Color(0xFFEF4444).copy(alpha = entityAlpha), start = rightArmStart, end = rightJoint, strokeWidth = 5f * scale, cap = StrokeCap.Round)
        drawLine(color = Color(0xFFEF4444).copy(alpha = entityAlpha), start = rightJoint, end = rightPalm, strokeWidth = 4f * scale, cap = StrokeCap.Round)
        drawCircle(color = Color.White, radius = 3.5f * scale, center = rightJoint)

        for (f in -1..1) {
            val talonTip = Offset(rightPalm.x - 24f * grip, rightPalm.y + f * 14f * scale - sin(pulse) * 4f)
            val talonPath = Path().apply {
                moveTo(rightPalm.x, rightPalm.y + f * 8f)
                cubicTo(rightPalm.x - 12f, rightPalm.y + f * 16f, rightPalm.x - 20f, rightPalm.y + f * 12f, talonTip.x, talonTip.y)
            }
            drawPath(talonPath, color = Color(0xFFEF4444).copy(alpha = entityAlpha), style = Stroke(width = 3f * scale, cap = StrokeCap.Round))
            if (grip > 0.75f) {
                drawCircle(color = Color.White, radius = 2.5f * pulse, center = talonTip)
            }
        }
    }

    // Glitch Scanlines & Distortion at High Grip
    if (grip > 0.65f) {
        val glitchOffset = sin(glitch * PI.toFloat() * 6f) * 12f
        drawLine(
            color = Color(0xFFFF0055).copy(alpha = 0.4f),
            start = Offset(centerX - width * 0.35f + glitchOffset, centerY - 40f),
            end = Offset(centerX + width * 0.35f + glitchOffset, centerY - 40f),
            strokeWidth = 2f
        )
        drawLine(
            color = Color(0xFF38BDF8).copy(alpha = 0.3f),
            start = Offset(centerX - width * 0.4f - glitchOffset, centerY + 30f),
            end = Offset(centerX + width * 0.4f - glitchOffset, centerY + 30f),
            strokeWidth = 1.5f
        )
    }
}

/**
 * Draws the Majestic Cyber-Angel Entity (Score 1001 to 10000):
 * - Multi-layered ethereal luminous wings
 * - Sacred geometric halo rings
 * - Celestial hands touching DNA at score 10,000 (Gabriel)
 */
fun DrawScope.drawCyberAngelEntity(
    approach: Float, // 0.0 at 1001 to 1.0 at 10000
    isPureWhite: Boolean,
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float,
    pulse: Float
) {
    val scale = 0.70f + approach * 0.45f
    val angelAlpha = (0.30f + approach * 0.68f).coerceIn(0.2f, 0.98f)

    val primaryAngelColor = if (isPureWhite) Color.White else Color(0xFF38BDF8)
    val haloColor = if (isPureWhite) Color(0xFFFFFFFF) else Color(0xFFFCD34D) // Gold or Diamond White

    // Celestial Starlight Radial Aura
    val auraRadius = width * (0.65f * scale * pulse)
    if (auraRadius >= 1f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryAngelColor.copy(alpha = angelAlpha * 0.50f),
                    haloColor.copy(alpha = angelAlpha * 0.25f),
                    Color.Transparent
                ),
                center = Offset(centerX, centerY - 50f),
                radius = auraRadius
            ),
            radius = auraRadius
        )
    }

    // Sacred Concentric Geometric Halo Rings
    drawCircle(
        color = haloColor.copy(alpha = angelAlpha * 0.85f),
        radius = 42f * scale * pulse,
        center = Offset(centerX, centerY - 105f * scale),
        style = Stroke(width = 2.4f)
    )
    drawCircle(
        color = primaryAngelColor.copy(alpha = angelAlpha * 0.55f),
        radius = 52f * scale * pulse,
        center = Offset(centerX, centerY - 105f * scale),
        style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
    )

    // Multi-Layered Luminous Archangel Wings
    val wingSpan = width * (0.42f + approach * 0.18f)
    val wingHeight = height * (0.40f + approach * 0.15f)

    val leftWingOuter = Path().apply {
        moveTo(centerX, centerY - 65f * scale)
        cubicTo(
            centerX - wingSpan * 0.55f, centerY - wingHeight * 0.85f,
            centerX - wingSpan, centerY - wingHeight * 0.45f,
            centerX - wingSpan * 0.85f, centerY + 10f
        )
        cubicTo(
            centerX - wingSpan * 0.5f, centerY + 50f * scale,
            centerX - 25f * scale, centerY - 20f * scale,
            centerX, centerY - 35f * scale
        )
        close()
    }

    val rightWingOuter = Path().apply {
        moveTo(centerX, centerY - 65f * scale)
        cubicTo(
            centerX + wingSpan * 0.55f, centerY - wingHeight * 0.85f,
            centerX + wingSpan, centerY - wingHeight * 0.45f,
            centerX + wingSpan * 0.85f, centerY + 10f
        )
        cubicTo(
            centerX + wingSpan * 0.5f, centerY + 50f * scale,
            centerX + 25f * scale, centerY - 20f * scale,
            centerX, centerY - 35f * scale
        )
        close()
    }

    drawPath(leftWingOuter, color = primaryAngelColor.copy(alpha = angelAlpha * 0.30f))
    drawPath(leftWingOuter, color = haloColor.copy(alpha = angelAlpha * 0.85f), style = Stroke(width = 2.2f))
    drawPath(rightWingOuter, color = primaryAngelColor.copy(alpha = angelAlpha * 0.30f))
    drawPath(rightWingOuter, color = haloColor.copy(alpha = angelAlpha * 0.85f), style = Stroke(width = 2.2f))

    // Celestial Hands Touching DNA at 10000
    if (approach > 0.82f) {
        val touchReach = ((approach - 0.82f) / 0.18f).coerceIn(0f, 1f)
        val handY = centerY + 25f * scale

        // Pure white divine plasma bursts
        drawCircle(color = Color.White.copy(alpha = touchReach), radius = 8f * pulse, center = Offset(centerX - 42f * (1f - touchReach * 0.25f), handY))
        drawCircle(color = Color.White.copy(alpha = touchReach), radius = 8f * pulse, center = Offset(centerX + 42f * (1f - touchReach * 0.25f), handY))

        // Lightning arc connecting hands to DNA
        drawLine(
            color = Color.White.copy(alpha = touchReach * 0.9f),
            start = Offset(centerX - 35f, handY),
            end = Offset(centerX + 35f, handY),
            strokeWidth = 3f * touchReach,
            cap = StrokeCap.Round
        )
    }
}

/**
 * 3D Volumetric Neon DNA Structure Rendered via Multi-Pass Bloom & Internal Particle System:
 * - 28 Rungs with 3D Z-sorting
 * - Continuous connected volumetric neon tubes for Strand A & Strand B
 * - Internal flowing energy dots (particle system)
 * - Hydrogen bond orbital particle rings in central rungs
 * - Pure white diamond lightning transformation at score 10,000
 */
fun DrawScope.drawVolumetricNeonDnaStructure(
    rotationAngle: Float,
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float,
    isPureWhite: Boolean,
    isShadowGripped: Boolean,
    isDarkTrack: Boolean,
    haloPulse: Float,
    particlePhase: Float,
    gripProgress: Float,
    glitchPhase: Float
) {
    val rungsCount = 28
    val radiusX = width * 0.27f
    val dnaHeight = height * 0.84f
    val topY = centerY - dnaHeight / 2f

    // Dynamic Strand Colors
    val strandAColor = when {
        isPureWhite -> Color.White
        isShadowGripped -> Color(0xFFFF0055)
        isDarkTrack -> Color(0xFFF43F5E)
        else -> NeonCyan
    }

    val strandBColor = when {
        isPureWhite -> Color(0xFFF0F9FF)
        isShadowGripped -> Color(0xFF991B1B)
        isDarkTrack -> Color(0xFFC084FC)
        else -> Color(0xFF38BDF8)
    }

    val rungBaseColor = when {
        isPureWhite -> Color.White
        isShadowGripped -> Color(0xFFFF0055)
        isDarkTrack -> Color(0xFFF87171)
        else -> Color(0xFFFCD34D) // Radiant Gold
    }

    val strandANodes = mutableListOf<DnaNode3D>()
    val strandBNodes = mutableListOf<DnaNode3D>()

    for (i in 0 until rungsCount) {
        val y = topY + (i.toFloat() / (rungsCount - 1)) * dnaHeight
        val phase = rotationAngle + (i * 0.38f)

        val sinA = sin(phase)
        val cosA = cos(phase)

        // Subtle glitch offset when dark track has high grip
        val glitchX = if (isDarkTrack && gripProgress > 0.6f && (i % 5 == 0)) {
            sin(glitchPhase * PI.toFloat() * 4f + i) * (gripProgress * 8f)
        } else 0f

        val x1 = centerX + radiusX * cosA + glitchX
        val x2 = centerX - radiusX * cosA - glitchX

        val z1 = sinA // -1 (back) to +1 (front)
        val z2 = -sinA

        val depth1 = (z1 + 1f) / 2f // 0f (back) to 1f (front)
        val depth2 = (z2 + 1f) / 2f

        strandANodes.add(DnaNode3D(x1, y, z1, depth1))
        strandBNodes.add(DnaNode3D(x2, y, z2, depth2))
    }

    // 1. DRAW REAR VOLUMETRIC TUBE SEGMENTS & NODES (Z < 0)
    drawTubeSegments(strandANodes, strandAColor, isPureWhite, onlyRear = true)
    drawTubeSegments(strandBNodes, strandBColor, isPureWhite, onlyRear = true)

    // 2. DRAW BASE PAIR RUNGS & HYDROGEN BOND ORBITALS
    for (i in 0 until rungsCount) {
        val nA = strandANodes[i]
        val nB = strandBNodes[i]

        val rungAlpha = (0.28f + (1f - abs(nA.z)) * 0.68f).coerceIn(0.18f, 1f)
        val rungWidth = if (isPureWhite) 3.5f else 2.2f

        // Outer glow on rung
        drawLine(
            color = rungBaseColor.copy(alpha = rungAlpha * 0.35f),
            start = Offset(nA.x, nA.y),
            end = Offset(nB.x, nB.y),
            strokeWidth = rungWidth * 3.2f,
            cap = StrokeCap.Round
        )

        // Core solid rung
        drawLine(
            color = rungBaseColor.copy(alpha = rungAlpha * 0.95f),
            start = Offset(nA.x, nA.y),
            end = Offset(nB.x, nB.y),
            strokeWidth = rungWidth,
            cap = StrokeCap.Round
        )

        // Center Hydrogen Bond orbital nodes
        val bondAlpha = if (isPureWhite) 1f else 0.85f
        drawCircle(
            color = Color.White.copy(alpha = bondAlpha),
            radius = if (isPureWhite) 3.8f else 2.4f,
            center = Offset(centerX, nA.y)
        )

        // Orbital particle rings on every 3rd rung
        if (i % 3 == 0) {
            val ringRadius = (12f * (1f - abs(nA.z) * 0.5f)).coerceAtLeast(4f)
            drawCircle(
                color = rungBaseColor.copy(alpha = rungAlpha * 0.6f),
                radius = ringRadius,
                center = Offset(centerX, nA.y),
                style = Stroke(width = 1.2f)
            )
        }
    }

    // 3. DRAW FRONT VOLUMETRIC TUBE SEGMENTS (Z >= 0)
    drawTubeSegments(strandANodes, strandAColor, isPureWhite, onlyRear = false)
    drawTubeSegments(strandBNodes, strandBColor, isPureWhite, onlyRear = false)

    // 4. DRAW 3D SPHERICAL NODES WITH MULTI-PASS SPECULAR BLOOM
    for (i in 0 until rungsCount) {
        val nA = strandANodes[i]
        val nB = strandBNodes[i]

        drawVolumetricNode(nA.x, nA.y, nA.depth, strandAColor, isPureWhite)
        drawVolumetricNode(nB.x, nB.y, nB.depth, strandBColor, isPureWhite)
    }

    // 5. INTERNAL ENERGY PARTICLE SYSTEM FLOWING INSIDE THE DNA
    val particleCount = 32
    for (p in 0 until particleCount) {
        val t = ((particlePhase + (p.toFloat() / particleCount)) % 1f)
        val continuousIdx = t * (rungsCount - 1)
        val idxFloor = continuousIdx.toInt().coerceIn(0, rungsCount - 2)
        val fraction = continuousIdx - idxFloor

        // Alternate particle between Strand A and Strand B
        val nodes = if (p % 2 == 0) strandANodes else strandBNodes
        val color = if (p % 2 == 0) strandAColor else strandBColor

        val n1 = nodes[idxFloor]
        val n2 = nodes[idxFloor + 1]

        val px = n1.x + (n2.x - n1.x) * fraction
        val py = n1.y + (n2.y - n1.y) * fraction
        val pDepth = n1.depth + (n2.depth - n1.depth) * fraction

        val pRadius = (2f + pDepth * 3.5f) * (if (isPureWhite) 1.3f else 1f)
        val pAlpha = (0.45f + pDepth * 0.55f).coerceIn(0.2f, 1f)

        // Outer glow
        drawCircle(
            color = color.copy(alpha = pAlpha * 0.5f),
            radius = pRadius * 2.2f,
            center = Offset(px, py)
        )
        // White-hot core
        drawCircle(
            color = Color.White.copy(alpha = pAlpha * 0.95f),
            radius = pRadius,
            center = Offset(px, py)
        )
    }
}

/**
 * Helper to represent 3D coordinates for depth sorting
 */
data class DnaNode3D(val x: Float, val y: Float, val z: Float, val depth: Float)

/**
 * Draws continuous volumetric cylindrical tubes between consecutive 3D nodes
 */
private fun DrawScope.drawTubeSegments(
    nodes: List<DnaNode3D>,
    color: Color,
    isPureWhite: Boolean,
    onlyRear: Boolean
) {
    for (i in 0 until nodes.size - 1) {
        val n1 = nodes[i]
        val n2 = nodes[i + 1]
        val avgZ = (n1.z + n2.z) / 2f

        if (onlyRear && avgZ >= 0f) continue
        if (!onlyRear && avgZ < 0f) continue

        val avgDepth = (n1.depth + n2.depth) / 2f
        val tubeAlpha = (0.35f + avgDepth * 0.65f).coerceIn(0.25f, 1f)

        val baseWidth = (4.5f + avgDepth * 4.5f) * (if (isPureWhite) 1.25f else 1f)

        // 1. Diffuse Glow Pass
        drawLine(
            color = color.copy(alpha = tubeAlpha * 0.30f),
            start = Offset(n1.x, n1.y),
            end = Offset(n2.x, n2.y),
            strokeWidth = baseWidth * 2.8f,
            cap = StrokeCap.Round
        )

        // 2. Volumetric Tube Core
        drawLine(
            color = color.copy(alpha = tubeAlpha * 0.90f),
            start = Offset(n1.x, n1.y),
            end = Offset(n2.x, n2.y),
            strokeWidth = baseWidth,
            cap = StrokeCap.Round
        )

        // 3. Specular Highlight Core
        if (avgDepth > 0.45f || isPureWhite) {
            drawLine(
                color = Color.White.copy(alpha = tubeAlpha * 0.85f),
                start = Offset(n1.x, n1.y),
                end = Offset(n2.x, n2.y),
                strokeWidth = baseWidth * 0.38f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Draws a 3D spherical volumetric node with multi-pass specular glint
 */
private fun DrawScope.drawVolumetricNode(
    x: Float,
    y: Float,
    depth: Float,
    color: Color,
    isPureWhite: Boolean
) {
    val radius = (4.5f + depth * 5f) * (if (isPureWhite) 1.25f else 1f)
    val alpha = (0.40f + depth * 0.60f).coerceIn(0.25f, 1f)

    // Outer diffuse halo
    drawCircle(
        color = color.copy(alpha = alpha * 0.35f),
        radius = radius * 2.4f,
        center = Offset(x, y)
    )

    // Saturated neon body
    drawCircle(
        color = color.copy(alpha = alpha),
        radius = radius,
        center = Offset(x, y)
    )

    // Specular highlight gleam
    if (depth > 0.4f || isPureWhite) {
        val glintOffset = Offset(x - radius * 0.28f, y - radius * 0.28f)
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.95f),
            radius = radius * 0.42f,
            center = glintOffset
        )
    }
}

/**
 * Luxury Cyber-Frame HUD for 50-Tier Biological System
 */
@Composable
fun LuxuryCyberRankFrame(
    tier: com.example.data.deviations.BiologicalTier,
    currentScore: Double,
    currentLang: String = "ar",
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onInspectAllTiers: () -> Unit
) {
    val isAr = currentLang == "ar"
    val cyanAccent = if (isDarkTheme) NeonCyan else DayCyan
    val purpleAccent = if (isDarkTheme) Color(0xFFC084FC) else DayPurple
    val useCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (useCustomGlass) {
                    Modifier.liquidGlassSurface(
                        accentColor = cyanAccent,
                        isDarkTheme = isDarkTheme,
                        cornerRadiusOverrideDp = 22.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (isDarkTheme) Color(0xD90B132B) else Color(0xFAFFFFFF))
                        .border(
                            1.5.dp,
                            Brush.horizontalGradient(
                                listOf(
                                    cyanAccent,
                                    if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF4F46E5),
                                    purpleAccent,
                                    cyanAccent
                                )
                            ),
                            RoundedCornerShape(22.dp)
                        )
                }
            )
            .padding(18.dp)
            .testTag("cyber_rank_frame")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Tier Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(cyanAccent.copy(alpha = 0.16f))
                        .border(1.dp, cyanAccent, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isAr) "المستوى ${tier.index} / 50" else "TIER ${tier.index} / 50",
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = cyanAccent,
                        letterSpacing = 1.sp
                    )
                }

                GlassButton(
                    onClick = onInspectAllTiers,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDarkTheme) Color(0x331E293B) else cyanAccent.copy(alpha = 0.12f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    val btnTint = if (useCustomGlass) LocalContentColor.current else cyanAccent
                    Icon(imageVector = Icons.Default.Visibility, contentDescription = null, tint = btnTint, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isAr) "كافة المستويات" else "All Tiers",
                        fontSize = 11.sp,
                        color = btnTint,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Large Majestic Rank Title
            Text(
                text = tier.title,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                fontFamily = CaveatHandwriting,
                color = if (isDarkTheme) Color.White else DayTextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Score Range
            val nextScore = tier.maxScore
            val ptsToNext = (nextScore - currentScore).coerceAtLeast(0.0)
            Text(
                text = if (ptsToNext > 0) {
                    if (isAr) "المستوى التالي بعد ${ptsToNext.toInt()} نقطة" else "Next tier in ${ptsToNext.toInt()} pts"
                } else {
                    if (isAr) "وصلت إلى القمة المطلقة!" else "Absolute peak reached!"
                },
                fontSize = 11.sp,
                color = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Tier Progress Bar
            val tierProgress = ((currentScore - tier.minScore) / (tier.maxScore - tier.minScore)).toFloat().coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (isDarkTheme) Color(0x331E293B) else Color(0xFFE2E8F0))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(tierProgress)
                        .height(6.dp)
                        .background(
                            Brush.horizontalGradient(listOf(cyanAccent, purpleAccent))
                        )
                )
            }
        }
    }
}
