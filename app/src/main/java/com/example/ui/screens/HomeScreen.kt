package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.profile.ProfileManager
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.TaskPools
import com.example.ui.components.HomeCardsShimmerSkeleton
import com.example.ui.components.LuxuryGlassConfirmDialog
import com.example.ui.map.MapStyleHelper
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: IndividualViewModel,
    onOpenHeatmap: () -> Unit,
    onOpenFlame: () -> Unit = {},
    onLongPressFlame: () -> Unit = {},
    onOpenDeviations: () -> Unit = {},
    onOpenComparison: () -> Unit = {},
    onOpenRecords: () -> Unit,
    onOpenAddStrike: () -> Unit,
    onOpenRoadmap: () -> Unit,
    onOpenKnowledgeGraph: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onReturnToWorkflows: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val context = LocalContext.current
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val flameScore by viewModel.flameScore.collectAsStateWithLifecycle()
    val totalXp by viewModel.totalXp.collectAsStateWithLifecycle()
    val allIndividuals by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val allStrikeEvents by viewModel.allStrikeEvents.collectAsStateWithLifecycle()
    val allTimeStrikesCount by viewModel.allTimeStrikesCount.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()

    val rawProfileName by ProfileManager.userName.collectAsStateWithLifecycle()
    val equippedAvatar by ProfileManager.equippedAvatar.collectAsStateWithLifecycle()
    val equippedTitle by ProfileManager.equippedTitle.collectAsStateWithLifecycle()
    val equippedFrameTitle by ProfileManager.equippedFrameTitle.collectAsStateWithLifecycle()
    val specialTitleStrikerNames by ProfileManager.specialTitleStrikerNames.collectAsStateWithLifecycle()
    val googlePhotoUrl by ProfileManager.googlePhotoUrl.collectAsStateWithLifecycle()
    val useGoogleAccountPhoto by ProfileManager.useGoogleAccountPhoto.collectAsStateWithLifecycle()

    var firebaseUser by remember {
        mutableStateOf<FirebaseUser?>(
            if (isRobolectricRuntime()) null else runCatching { Firebase.auth.currentUser }.getOrNull()
        )
    }
    if (!isRobolectricRuntime()) {
        DisposableEffect(Unit) {
            val authInstance = runCatching { Firebase.auth }.getOrNull()
            if (authInstance == null) {
                onDispose { }
            } else {
                val listener = FirebaseAuth.AuthStateListener { fa ->
                    firebaseUser = fa.currentUser
                }
                runCatching { authInstance.addAuthStateListener(listener) }
                onDispose {
                    runCatching { authInstance.removeAuthStateListener(listener) }
                }
            }
        }
    }
    androidx.compose.runtime.LaunchedEffect(firebaseUser?.photoUrl) {
        firebaseUser?.photoUrl?.toString()?.let { url ->
            ProfileManager.updateGooglePhotoUrl(context, url)
        }
    }

    val isNetworkOnline by viewModel.isNetworkOnline.collectAsStateWithLifecycle()
    val offlinePlaceholder = stringResource(R.string.offline_profile_placeholder)
    val displayUserName = remember(rawProfileName, firebaseUser, isNetworkOnline, offlinePlaceholder) {
        if (!isNetworkOnline) {
            offlinePlaceholder
        } else {
            ProfileManager.resolveDisplayName(
                rawProfileName = rawProfileName,
                googleDisplayName = firebaseUser?.displayName,
                googleEmail = firebaseUser?.email,
                fallback = "Obsidian User"
            )
        }
    }

    val totalAllTimeStrikes = maxOf(allTimeStrikesCount, allIndividuals.sumOf { it.strikeCount })
    val mappedPointsCount = remember(allIndividuals, allStrikeEvents) {
        MapStyleHelper.collectAllMappedPoints(allIndividuals, allStrikeEvents).size
    }

    val stageProgress = remember(totalXp) { RoadmapManager.getStageProgress(totalXp) }
    val totalStations = TaskPools.TOTAL_STATIONS_COUNT
    val safeStation = stageProgress.unlockedStationId.coerceIn(0, totalStations)
    val animatedProgress by animateFloatAsState(
        targetValue = stageProgress.progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "home_roadmap_xp_progress"
    )

    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }
    val safeXp = totalXp.coerceAtLeast(0L)
    val xpFormatted = remember(safeXp) { nf.format(safeXp) }
    val stageXpFormatted = remember(stageProgress) { nf.format(stageProgress.currentStageXp) }
    val stageReqFormatted = remember(stageProgress) { nf.format(stageProgress.nextStageRequiredXp) }
    val safeFlameScore = if (flameScore.isFinite()) flameScore.coerceAtLeast(0.0) else 0.0
    val flameFormatted = remember(safeFlameScore) { nf.format(safeFlameScore.toLong()) }

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val sageAccent = palette.sagePillText
    val emeraldAccent = palette.verifiedEmerald
    val amberAccent = palette.amberAccent
    val roseAccent = palette.crimsonAccent

    val scaffoldPadding = LocalScaffoldContentPadding.current
    var showHomeSignOutConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .testTag("home_lazy_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 8.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 0. CENTERED PROFILE HEADER & COMPACT LEVEL PROGRESS BAR
            item(key = "profile_header") {
                HomeProfileHeader(
                    userName = displayUserName,
                    equippedAvatar = equippedAvatar,
                    googlePhotoUrl = if (isNetworkOnline) googlePhotoUrl else null,
                    useGoogleAccountPhoto = isNetworkOnline && useGoogleAccountPhoto,
                    equippedTitle = equippedTitle,
                    equippedFrameTitle = equippedFrameTitle,
                    equippedTitleStrikerName = if (isNetworkOnline) specialTitleStrikerNames[equippedTitle.id] else null,
                    flameScore = safeFlameScore,
                    cloudSyncStatus = cloudSyncStatus,
                    isNetworkOnline = isNetworkOnline,
                    currentStation = safeStation,
                    stageXpFormatted = stageXpFormatted,
                    stageReqFormatted = stageReqFormatted,
                    totalXpFormatted = xpFormatted,
                    animatedProgress = animatedProgress,
                    isAr = isAr,
                    isFr = isFr,
                    isDarkTheme = isDarkTheme,
                    palette = palette,
                    onAvatarOrNameClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        onOpenProfile()
                    },
                    onCloudBadgeClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        viewModel.syncAllToCloud(silent = false)
                    },
                    onProgressBarClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        onOpenRoadmap()
                    },
                    onReturnToWorkflows = onReturnToWorkflows,
                    onSignOut = onSignOut?.let {
                        {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            showHomeSignOutConfirm = true
                        }
                    }
                )
            }

            if (!isNetworkOnline) {
                item(key = "home_offline_empty_banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.crimsonAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.09f))
                            .border(
                                width = 1.dp,
                                color = palette.crimsonAccent.copy(alpha = 0.42f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("home_offline_empty_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = stringResource(R.string.offline_cloud_mode_title),
                            tint = palette.crimsonAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.offline_cloud_mode_title),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlayfairDisplay,
                                color = palette.inkPrimary
                            )
                            Text(
                                text = stringResource(R.string.offline_cloud_mode_desc),
                                fontSize = 11.5.sp,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkSecondary
                            )
                        }
                    }
                }
            }

            // 1. ROW 1 (2-COLUMN GRID): Flame Core & DNA & Track (Shimmer Skeleton when offline)
            item(key = "hero_core_duo") {
                if (!isNetworkOnline) {
                    HomeCardsShimmerSkeleton(isDarkTheme = isDarkTheme)
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_flame_dna_row"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlameHeroTile(
                            flameScore = safeFlameScore,
                            flameFormatted = flameFormatted,
                            isAr = isAr,
                            isFr = isFr,
                            palette = palette,
                            isHapticEnabled = isHapticEnabled,
                            onOpenFlame = onOpenFlame,
                            onLongPressFlame = onLongPressFlame,
                            modifier = Modifier.weight(1f)
                        )

                        DnaHeroTile(
                            sageAccent = sageAccent,
                            isAr = isAr,
                            isFr = isFr,
                            palette = palette,
                            isHapticEnabled = isHapticEnabled,
                            onOpenDeviations = onOpenDeviations,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. ROW 2 (FULL-WIDTH CARD): Head-to-Head Comparison
            item(key = "comparison_banner") {
                HomeWideActionCard(
                    title = "Comparison",
                    subtitle = null,
                    leadingIcon = Icons.AutoMirrored.Filled.CompareArrows,
                    leadingDescription = "Comparison",
                    palette = palette,
                    leadingIconTint = sageAccent,
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        onOpenComparison()
                    },
                    modifier = Modifier.testTag("home_comparison_btn")
                )
            }

            // 3. ROW 3 (2-COLUMN GRID): Heatmap & Records
            item(key = "heatmap_records_split") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HomeCompactTile(
                        title = "Heatmap",
                        subtitle = when {
                            isAr -> "الخريطة الحرارية"
                            isFr -> "Carte thermique"
                            else -> "Thermal Strike Map"
                        },
                        metricLabel = when {
                            isAr -> "$mappedPointsCount موقع"
                            isFr -> "$mappedPointsCount pts"
                            else -> "$mappedPointsCount mapped"
                        },
                        icon = Icons.Default.Map,
                        iconDescription = "Heatmap",
                        metricIcon = Icons.Default.Whatshot,
                        metricIconTint = roseAccent,
                        palette = palette,
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            onOpenHeatmap()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_heatmap_card")
                    )

                    HomeCompactTile(
                        title = "Records",
                        subtitle = when {
                            isAr -> "سجلات الأفراد"
                            isFr -> "Registres complets"
                            else -> "Individuals & Logs"
                        },
                        metricLabel = when {
                            isAr -> "${allIndividuals.size} سجل"
                            isFr -> "${allIndividuals.size} fiches"
                            else -> "${allIndividuals.size} records"
                        },
                        icon = Icons.Default.FormatListNumbered,
                        iconDescription = "Records",
                        metricIcon = null,
                        metricIconTint = emeraldAccent,
                        palette = palette,
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            onOpenRecords()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_records_btn")
                    )
                }
            }

            // 4. ROW 4 (FULL-WIDTH CARD): Add Strike Console
            item(key = "add_strike_console") {
                HomeWideActionCard(
                    title = "Add Strike",
                    subtitle = when {
                        isAr -> "${nf.format(totalAllTimeStrikes)} ضربة"
                        isFr -> "${nf.format(totalAllTimeStrikes)} strikes au total"
                        else -> "${nf.format(totalAllTimeStrikes)} total strikes"
                    },
                    leadingIcon = Icons.Default.Bolt,
                    leadingDescription = "Add Strike",
                    palette = palette,
                    leadingIconTint = amberAccent,
                    isPrimaryCommand = true,
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        onOpenAddStrike()
                    },
                    modifier = Modifier.testTag("home_add_strike_btn")
                )
            }

            // 5. ROW 5 (FULL-WIDTH CARD): Knowledge Graph Explorer
            item(key = "knowledge_graph_entry") {
                HomeWideActionCard(
                    title = "Knowledge Graph",
                    subtitle = null,
                    leadingIcon = Icons.Default.Hub,
                    leadingDescription = "Knowledge Graph",
                    palette = palette,
                    leadingIconTint = emeraldAccent,
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        onOpenKnowledgeGraph()
                    },
                    modifier = Modifier.testTag("home_knowledge_graph_btn")
                )
            }
        }
    }

    if (showHomeSignOutConfirm && onSignOut != null) {
        val blockedOfflineMsg = stringResource(R.string.sign_out_blocked_offline)
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.sign_out_confirm_title),
            message = if (isNetworkOnline) {
                stringResource(R.string.sign_out_confirm_msg_wipe)
            } else {
                blockedOfflineMsg
            },
            confirmLabel = if (isNetworkOnline) {
                stringResource(R.string.sign_out_retry_sync_btn)
            } else {
                stringResource(R.string.offline_profile_placeholder)
            },
            cancelLabel = stringResource(R.string.cancel),
            icon = Icons.AutoMirrored.Filled.Logout,
            isDestructive = true,
            isDarkTheme = isDarkTheme,
            useDialogWindow = true,
            dialogTestTag = "home_sign_out_confirm_dialog",
            confirmTestTag = "home_confirm_sign_out_btn",
            cancelTestTag = "home_cancel_sign_out_btn",
            onConfirm = {
                if (!isNetworkOnline) {
                    viewModel.notifyMessage(blockedOfflineMsg)
                    return@LuxuryGlassConfirmDialog
                }
                showHomeSignOutConfirm = false
                onSignOut()
            },
            onDismiss = { showHomeSignOutConfirm = false }
        )
    }
}
