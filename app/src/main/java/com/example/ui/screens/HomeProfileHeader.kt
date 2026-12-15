package com.example.ui.screens

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.profile.AvatarItem
import com.example.data.profile.TitleItem
import com.example.data.remote.CloudSyncStatus
import com.example.ui.components.getAvatarVector
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlusJakartaSans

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
internal fun rememberIsNetworkOnline(): Boolean {
    val context = LocalContext.current
    if (isRobolectricRuntime()) return true

    fun checkCurrentlyOnline(cm: ConnectivityManager?): Boolean {
        if (cm == null) return false
        return runCatching {
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    val cm = remember(context) {
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    var isOnline by remember(cm) { mutableStateOf(checkCurrentlyOnline(cm)) }

    DisposableEffect(cm) {
        if (cm == null) {
            onDispose { }
        } else {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    isOnline = true
                }

                override fun onLost(network: Network) {
                    isOnline = checkCurrentlyOnline(cm)
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    isOnline = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                }
            }
            val registered = runCatching {
                cm.registerDefaultNetworkCallback(callback)
                true
            }.getOrDefault(false)
            onDispose {
                if (registered) {
                    runCatching { cm.unregisterNetworkCallback(callback) }
                }
            }
        }
    }
    return isOnline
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
    modifier: Modifier = Modifier
) {
    val tealGlow = if (isDarkTheme) Color(0xFF2DD4BF) else Color(0xFF0D9488)
    val emeraldGlow = if (isDarkTheme) Color(0xFF14B88A) else Color(0xFF0E9B75)
    val cyanGlow = if (isDarkTheme) Color(0xFF22D3EE) else Color(0xFF0284C7)

    val syncVisualState = remember(cloudSyncStatus, isNetworkOnline) {
        resolveHomeCloudSyncVisualState(cloudSyncStatus, isNetworkOnline)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "home_header_ambient")
    val haloBreath by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "home_avatar_halo_breath"
    )
    val ringSweepDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "home_avatar_ring_sweep"
    )

    val avatarInteraction = remember { MutableInteractionSource() }
    val avatarPressed by avatarInteraction.collectIsPressedAsState()
    val avatarScale by animateFloatAsState(
        targetValue = if (avatarPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 540f),
        label = "home_avatar_press"
    )

    val roleSubtitle = remember(equippedTitle, isAr, isFr) {
        val roleTitle = if (equippedTitle.id == 0) {
            when {
                isAr -> "مشرف النظام"
                isFr -> "Administrateur"
                else -> "Administrator"
            }
        } else {
            equippedTitle.getLocalizedTitle(if (isAr) "ar" else if (isFr) "fr" else "en")
        }
        when {
            isAr -> "مستخدم نشط • $roleTitle"
            isFr -> "Utilisateur actif • $roleTitle"
            else -> "Active User • $roleTitle"
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp)
            .testTag("home_profile_header"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Centered Large Circular Liquid Glass Avatar (108.dp) with soft ambient halo
        Box(
            modifier = Modifier
                .size(108.dp)
                .graphicsLayer {
                    scaleX = avatarScale
                    scaleY = avatarScale
                }
                .drawBehind {
                    val haloRadius = (size.minDimension * 0.74f) * haloBreath
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tealGlow.copy(alpha = if (isDarkTheme) 0.28f else 0.18f),
                                emeraldGlow.copy(alpha = if (isDarkTheme) 0.10f else 0.06f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = haloRadius
                        ),
                        radius = haloRadius,
                        center = center
                    )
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
            Canvas(modifier = Modifier.size(108.dp)) {
                val strokePx = 2.dp.toPx()
                val radius = (size.minDimension / 2f) - strokePx
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            tealGlow.copy(alpha = 0.85f),
                            Color(0xFF0F172A).copy(alpha = if (isDarkTheme) 0.70f else 0.20f),
                            cyanGlow.copy(alpha = 0.55f),
                            emeraldGlow.copy(alpha = 0.88f),
                            tealGlow.copy(alpha = 0.85f)
                        ),
                        center = center
                    ),
                    radius = radius,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    alpha = 0.92f
                )
            }

            Box(
                modifier = Modifier
                    .size(98.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = if (isDarkTheme) {
                                listOf(Color(0xFF14242B), Color(0xFF0B1116))
                            } else {
                                listOf(Color(0xFFFFFFFF), Color(0xFFE6F0EC))
                            }
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (isDarkTheme) 0.24f else 0.95f),
                                tealGlow.copy(alpha = 0.26f),
                                Color(0xFF121C22).copy(alpha = if (isDarkTheme) 0.75f else 0.18f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .indication(
                        interactionSource = avatarInteraction,
                        indication = ripple()
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = getAvatarVector(equippedAvatar.badgeIconName),
                    contentDescription = userName,
                    tint = if (isDarkTheme) tealGlow else emeraldGlow,
                    modifier = Modifier
                        .size(44.dp)
                        .graphicsLayer {
                            rotationZ = (kotlin.math.sin(Math.toRadians(ringSweepDeg.toDouble())).toFloat()) * 2.5f
                        }
                )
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

        // 3. Subtle Role / Status Subtitle
        Text(
            text = roleSubtitle,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = PlusJakartaSans,
            color = if (isDarkTheme) Color(0xFF94A3B8) else palette.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .testTag("home_profile_subtitle")
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 4. Full-Width Compact Horizontal Level Progress Bar
        val trackBg = if (isDarkTheme) Color(0xCC121A20) else palette.dividerColor
        val trackBorder = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else palette.cardBorder
        val progressBrush = remember(isDarkTheme, tealGlow, emeraldGlow, cyanGlow) {
            Brush.horizontalGradient(
                colors = if (isDarkTheme) {
                    listOf(cyanGlow, emeraldGlow, tealGlow)
                } else {
                    listOf(Color(0xFF0D9488), emeraldGlow)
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
    val infiniteTransition = rememberInfiniteTransition(label = "cloud_sync_pulse")
    val syncPulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloud_sync_pulse_scale"
    )
    val syncPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloud_sync_pulse_alpha"
    )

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
                    if (syncVisualState == HomeCloudSyncVisualState.SYNCING) {
                        scaleX = syncPulseScale
                        scaleY = syncPulseScale
                        alpha = syncPulseAlpha
                    }
                }
                .drawBehind {
                    if (syncVisualState != HomeCloudSyncVisualState.OFFLINE) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tintColor.copy(alpha = 0.34f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.minDimension * 0.72f
                            ),
                            radius = size.minDimension * 0.72f,
                            center = center
                        )
                    }
                }
                .clip(CircleShape)
                .background(badgeBg)
                .border(0.8.dp, tintColor.copy(alpha = 0.42f), CircleShape),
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
