package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.deviations.DeviationsManager
import com.example.data.profile.AvatarItem
import com.example.data.profile.TitleItem
import com.example.data.remote.CloudSyncStatus
import com.example.ui.components.ObsidianAvatarMedia
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald

enum class HomeCloudSyncVisualState {
    SYNCED,
    SYNCING,
    OFFLINE
}

internal fun resolveHomeCloudSyncVisualState(
    status: CloudSyncStatus,
    isNetworkOnline: Boolean
): HomeCloudSyncVisualState = when (status) {
    is CloudSyncStatus.Syncing -> HomeCloudSyncVisualState.SYNCING
    is CloudSyncStatus.Error -> HomeCloudSyncVisualState.OFFLINE
    is CloudSyncStatus.Synced -> if (isNetworkOnline) {
        HomeCloudSyncVisualState.SYNCED
    } else {
        HomeCloudSyncVisualState.OFFLINE
    }
    is CloudSyncStatus.Idle -> HomeCloudSyncVisualState.OFFLINE
}

@Composable
internal fun HomeProfileHeader(
    userName: String,
    equippedAvatar: AvatarItem,
    equippedTitle: TitleItem,
    cloudSyncStatus: CloudSyncStatus,
    isNetworkOnline: Boolean,
    currentStation: Int,
    stageXpFormatted: String,
    stageReqFormatted: String,
    totalXpFormatted: String,
    animatedProgress: Float,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    onAvatarOrNameClick: () -> Unit,
    onCloudBadgeClick: () -> Unit,
    onProgressBarClick: () -> Unit,
    modifier: Modifier = Modifier,
    googlePhotoUrl: String? = null,
    useGoogleAccountPhoto: Boolean = true,
    equippedTitleStrikerName: String? = null,
    equippedFrameTitle: TitleItem = equippedTitle,
    flameScore: Double = 0.0,
    onReturnToWorkflows: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null
) {
    val tealGlow = if (isDarkTheme) NeonCyan else DayCyan
    val emeraldGlow = if (isDarkTheme) NeonEmerald else DayEmerald
    val cyanGlow = if (isDarkTheme) Color(0xFF22D3EE) else Color(0xFF0284C7)

    val syncVisualState = remember(cloudSyncStatus, isNetworkOnline) {
        resolveHomeCloudSyncVisualState(cloudSyncStatus, isNetworkOnline)
    }

    val avatarInteraction = remember { MutableInteractionSource() }
    val avatarPressed by avatarInteraction.collectIsPressedAsState()
    val avatarScale by animateFloatAsState(
        targetValue = if (avatarPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 540f),
        label = "home_avatar_press"
    )

    val roleSubtitle = remember(equippedTitle, isAr, isFr) {
        val lang = if (isAr) "ar" else if (isFr) "fr" else "en"
        if (equippedTitle.id == 0) {
            when {
                isAr -> "بدون لقب"
                isFr -> "Sans titre"
                else -> "No Title"
            }
        } else {
            equippedTitle.getLocalizedTitle(lang)
        }
    }

    val isDarkRankTrack = remember(flameScore) {
        DeviationsManager.isDarkTrack(flameScore)
    }
    val currentRankTitle = remember(flameScore, isAr) {
        val rankLang = if (isAr) "ar" else "en"
        if (DeviationsManager.isDarkTrack(flameScore)) {
            DeviationsManager.getDarkRank(flameScore, rankLang).title
        } else {
            DeviationsManager.getLightRank(flameScore, rankLang).title
        }
    }

    val outerRingColor = if (isDarkTheme) {
        Color.White.copy(alpha = 0.14f)
    } else {
        palette.cardBorder
    }
    val innerRimBrush = remember(isDarkTheme, palette) {
        Brush.verticalGradient(
            colors = if (isDarkTheme) {
                listOf(
                    Color.White.copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.05f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.95f),
                    palette.cardBorder
                )
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp)
            .testTag("home_profile_header"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Centered Large Circular Avatar (108.dp preserved) wrapped in active Title Avatar Frame
        //    with optional workflow door icon and red sign-out button stacked at physical top-left
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            if (onReturnToWorkflows != null || onSignOut != null) {
                Column(
                    modifier = Modifier
                        .align(AbsoluteAlignment.TopLeft)
                        .padding(start = 2.dp, top = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (onReturnToWorkflows != null) {
                        IconButton(
                            onClick = onReturnToWorkflows,
                            modifier = Modifier.testTag("home_return_to_workflows_door_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isDarkTheme) Color(0xCC141B22) else Color(0xE6FFFFFF)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isDarkTheme) Color(0xFFF59E0B).copy(alpha = 0.35f) else palette.cardBorder,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MeetingRoom,
                                    contentDescription = when {
                                        isAr -> "العودة إلى مساحات العمل"
                                        isFr -> "Retour aux workflows"
                                        else -> "Return to Workflows"
                                    },
                                    tint = if (isDarkTheme) Color(0xFFF59E0B) else Color(0xFFB45309),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (onSignOut != null) {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("home_sign_out_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        palette.crimsonAccent.copy(alpha = if (isDarkTheme) 0.18f else 0.10f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = palette.crimsonAccent.copy(alpha = if (isDarkTheme) 0.55f else 0.42f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = stringResource(R.string.sign_out_btn),
                                    tint = palette.crimsonAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(108.dp)
                    .graphicsLayer {
                        scaleX = avatarScale
                        scaleY = avatarScale
                    }
                    .clickable(
                        interactionSource = avatarInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onAvatarOrNameClick
                    )
                    .testTag("home_profile_avatar"),
                contentAlignment = Alignment.Center
            ) {
            com.example.ui.components.TitleAvatarFrame(
                title = equippedFrameTitle,
                size = 108.dp,
                isDarkTheme = isDarkTheme,
                wingSpreadFactor = 1.0f,
                tagPrefix = "home_hero_frame"
            ) { portraitSize ->
                Box(
                    modifier = Modifier
                        .size(portraitSize)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = if (isDarkTheme) {
                                    listOf(Color(0xFF151E26), Color(0xFF0C1116))
                                } else {
                                    listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F4))
                                }
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = innerRimBrush,
                            shape = CircleShape
                        )
                        .indication(
                            interactionSource = avatarInteraction,
                            indication = ripple()
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    ObsidianAvatarMedia(
                        avatar = equippedAvatar,
                        googlePhotoUrl = googlePhotoUrl,
                        useGoogleAccountPhoto = useGoogleAccountPhoto,
                        contentDescription = userName,
                        iconTint = if (isDarkTheme) tealGlow else emeraldGlow,
                        iconSize = portraitSize * 0.45f,
                        modifier = Modifier.fillMaxSize(),
                        photoTestTag = "home_profile_google_photo"
                    )
                }
            }
        }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Centered User Name + Compact Icon-Only Cloud Sync Status Indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Balance spacer so centered name stays visually aligned on screen
            Spacer(modifier = Modifier.width(48.dp))

            Text(
                text = userName,
                fontSize = 25.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = if (isDarkTheme) Color(0xFFF8FAFC) else palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onAvatarOrNameClick)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("home_profile_name")
            )

            CloudSyncStatusIconBadge(
                syncVisualState = syncVisualState,
                isDarkTheme = isDarkTheme,
                tealGlow = tealGlow,
                emeraldGlow = emeraldGlow,
                cyanGlow = cyanGlow,
                onClick = onCloudBadgeClick
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        if (!equippedTitleStrikerName.isNullOrBlank()) {
            com.example.ui.components.DynamicStrikerNameCrest(
                strikerName = equippedTitleStrikerName,
                title = equippedTitle,
                isDarkTheme = isDarkTheme,
                compact = false,
                testTag = "home_equipped_striker_crest"
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        // 3. Equipped Title & Current Rank Beside Each Other
        val rankAccent = if (isDarkRankTrack) palette.crimsonAccent else cyanGlow
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = roleSubtitle,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = PlusJakartaSans,
                color = if (equippedTitle.id != 0) {
                    equippedTitle.rarity.adaptiveColor(isDarkTheme)
                } else if (isDarkTheme) {
                    Color(0xFF94A3B8)
                } else {
                    palette.inkSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .testTag("home_profile_subtitle")
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(rankAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                    .border(
                        width = 0.8.dp,
                        color = rankAccent.copy(alpha = if (isDarkTheme) 0.40f else 0.32f),
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .semantics(mergeDescendants = true) {}
                    .testTag("home_profile_rank"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(rankAccent)
                )
                Text(
                    text = currentRankTitle,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = rankAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 4. Full-Width Compact Horizontal Level Progress Bar
        val trackBg = if (isDarkTheme) Color(0xCC121A20) else palette.dividerColor
        val trackBorder = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else palette.cardBorder
        val progressBrush = remember(isDarkTheme, tealGlow, emeraldGlow, cyanGlow) {
            Brush.horizontalGradient(
                colors = if (isDarkTheme) {
                    listOf(cyanGlow, emeraldGlow, tealGlow)
                } else {
                    listOf(DayCyan, emeraldGlow)
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(
                    role = Role.Button,
                    onClick = onProgressBarClick
                )
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .testTag("home_level_progress_bar"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LVL $currentStation • $stageXpFormatted / $stageReqFormatted XP",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = if (isDarkTheme) Color(0xFFE2E8F0) else palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_roadmap_level_badge")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$totalXpFormatted XP Total",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = tealGlow,
                    maxLines = 1,
                    modifier = Modifier.testTag("home_level_total_xp")
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(trackBg)
                    .border(0.5.dp, trackBorder, RoundedCornerShape(50))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceIn(0.03f, 1f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(progressBrush)
                )
            }
        }
    }
}

@Composable
private fun CloudSyncStatusIconBadge(
    syncVisualState: HomeCloudSyncVisualState,
    isDarkTheme: Boolean,
    tealGlow: Color,
    emeraldGlow: Color,
    cyanGlow: Color,
    onClick: () -> Unit
) {
    val isSyncing = syncVisualState == HomeCloudSyncVisualState.SYNCING
    val syncPulseScaleState = if (isSyncing) {
        val infiniteTransition = rememberInfiniteTransition(label = "cloud_sync_pulse")
        infiniteTransition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.10f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cloud_sync_pulse_scale"
        )
    } else {
        null
    }
    val syncPulseAlphaState = if (isSyncing) {
        val infiniteTransition = rememberInfiniteTransition(label = "cloud_sync_alpha")
        infiniteTransition.animateFloat(
            initialValue = 0.65f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cloud_sync_pulse_alpha"
        )
    } else {
        null
    }

    val (icon, tintColor, stateLabel) = when (syncVisualState) {
        HomeCloudSyncVisualState.SYNCED -> Triple(
            Icons.Rounded.CloudDone,
            emeraldGlow,
            "Synced"
        )
        HomeCloudSyncVisualState.SYNCING -> Triple(
            Icons.Rounded.CloudSync,
            cyanGlow,
            "Syncing"
        )
        HomeCloudSyncVisualState.OFFLINE -> Triple(
            Icons.Rounded.CloudOff,
            if (isDarkTheme) Color(0xFFD6A456) else Color(0xFF947449),
            "Offline"
        )
    }

    val badgeBg = when (syncVisualState) {
        HomeCloudSyncVisualState.SYNCED -> tealGlow.copy(alpha = if (isDarkTheme) 0.14f else 0.10f)
        HomeCloudSyncVisualState.SYNCING -> cyanGlow.copy(alpha = if (isDarkTheme) 0.16f else 0.12f)
        HomeCloudSyncVisualState.OFFLINE -> Color(0xFF64748B).copy(alpha = if (isDarkTheme) 0.14f else 0.10f)
    }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(30.dp)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                role = Role.Button
                contentDescription = stateLabel
                stateDescription = stateLabel
            }
            .testTag("home_cloud_sync_badge"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .graphicsLayer {
                    val s = syncPulseScaleState?.value
                    val a = syncPulseAlphaState?.value
                    if (s != null && a != null) {
                        scaleX = s
                        scaleY = s
                        alpha = a
                    }
                }
                .clip(CircleShape)
                .background(badgeBg)
                .border(0.8.dp, tintColor.copy(alpha = 0.36f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = stateLabel,
                tint = tintColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
