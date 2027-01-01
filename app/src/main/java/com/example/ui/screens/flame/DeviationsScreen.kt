package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.deviations.DeviationsManager
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LuxuryGlassConfirmDialog
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayRose
import com.example.ui.theme.DayTextSecondary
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
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs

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

    // Continuous 3D rotation (read strictly in Canvas draw phase)
    val ambientRotState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_rot"
    )

    // Breathing pulse for halos and hazard glow
    val haloPulseState = infiniteTransition.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )

    // Flowing phase for the internal particle system inside DNA tubes
    val particlePhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dna_particles"
    )

    // Glitch flicker phase for dark track
    val glitchPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glitch_phase"
    )

    // Warning bar strobe pulse
    val warningStrobeState = infiniteTransition.animateFloat(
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

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val cyanAccent = if (isDarkTheme) NeonCyan else DayCyan
    val roseAccent = palette.crimsonAccent
    val amberAccent = palette.amberAccent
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
                            val haloPulse = haloPulseState.value
                            val glitchPhase = glitchPhaseState.value
                            val particlePhase = particlePhaseState.value
                            val totalDnaAngle = ambientRotState.value + manualAngleOffset.value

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

                    val isSanctified = !isDarkTrack && flameScore >= 19990.0
                    val infoAccent = when {
                        isDarkTrack -> roseAccent
                        isSanctified -> if (isDarkTheme) Color(0xFFE0F2FE) else DayCyan
                        else -> cyanAccent
                    }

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
                                strobeProvider = { warningStrobeState.value },
                                isDarkTheme = isDarkTheme,
                                isAr = isAr
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, CircleShape)
                                .clickable {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    showInfoDialog = true
                                }
                                .testTag("deviations_info_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = if (isAr) "معلومات" else "Info",
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.softSurface)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                fontFamily = PlusJakartaSans,
                                color = palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isDarkTrack) darkRank.title else lightRank.title,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkTrack) roseAccent else cyanAccent,
                                fontFamily = PlayfairDisplay,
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
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = if (isDarkTrack) roseAccent else palette.inkPrimary
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Box(
                                modifier = Modifier
                                    .width(92.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.dividerColor)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (isDarkTrack) darkRank.gripProgress else lightRank.approachProgress)
                                        .height(5.dp)
                                        .background(if (isDarkTrack) roseAccent else cyanAccent)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val ladderAccent = if (isDarkTrack) roseAccent else cyanAccent
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.softSurface)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                showRankLadderSheet = true
                            }
                            .padding(horizontal = 16.dp)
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
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkPrimary
                            )
                        }
                        Text(
                            text = if (isDarkTrack) "#${darkRank.index}/20" else "#${lightRank.index}/20",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = ladderAccent
                        )
                    }
                }
            }
        }

        // 5. DYNAMIC BIOLOGICAL ENERGY GAUGE (ESTROGEN VS TESTOSTERONE)
        item {
            EditorialSectionCard(
                palette = palette,
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                contentPadding = 16.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAr) "مؤشر التوازن البيولوجي (الطاقة الحيوية)" else "Biological Energy Equilibrium Gauge",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        EditorialPillBadge(
                            text = stringResource(R.string.deviations_tier_label, bioTier.index),
                            palette = palette,
                            backgroundColor = amberAccent.copy(alpha = if (isDarkTheme) 0.16f else 0.11f),
                            textColor = amberAccent,
                            borderColor = amberAccent.copy(alpha = 0.35f)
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
                                .graphicsLayer {
                                    val s = haloPulseState.value
                                    scaleX = s
                                    scaleY = s
                                }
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
        BiologicalTiersModalSheet(
            bioTier = bioTier,
            isAr = isAr,
            palette = palette,
            onDismiss = { showAllTiersSheet = false }
        )
    }

    // 20-RANK DARK & LIGHT LADDER MODAL SHEET
    if (showRankLadderSheet) {
        DualTrackRankLadderSheet(
            isDarkTrack = isDarkTrack,
            flameScore = flameScore,
            currentLang = currentLang,
            isAr = isAr,
            darkRankIndex = darkRank.index,
            lightRankIndex = lightRank.index,
            roseAccent = roseAccent,
            palette = palette,
            onDismiss = { showRankLadderSheet = false }
        )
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
