package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette

/**
 * Shared Obsidian-Glass diagonal shimmer brush used across the entire app
 * whenever network connectivity is unavailable in Cloud-only mode.
 */
@Composable
fun rememberOfflineShimmerBrush(
    isDarkTheme: Boolean = LocalAppDarkTheme.current
): Brush {
    val transition = rememberInfiniteTransition(label = "offline_shimmer_transition")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "offline_shimmer_offset"
    )

    val colors = if (isDarkTheme) {
        listOf(
            Color(0xFF141B24),
            Color(0xFF1E2936),
            Color(0xFF2B3C4E),
            Color(0xFF1E2936),
            Color(0xFF141B24)
        )
    } else {
        listOf(
            Color(0xFFE3E8EF),
            Color(0xFFEEF2F6),
            Color(0xFFF9FBFD),
            Color(0xFFEEF2F6),
            Color(0xFFE3E8EF)
        )
    }

    val startX = -450f + progress * 1550f
    val startY = -220f + progress * 720f
    return Brush.linearGradient(
        colors = colors,
        start = Offset(startX, startY),
        end = Offset(startX + 420f, startY + 260f)
    )
}

@Composable
fun ShimmerBlock(
    modifier: Modifier = Modifier,
    brush: Brush = rememberOfflineShimmerBrush(),
    shape: Shape = RoundedCornerShape(10.dp)
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun ShimmerCircle(
    size: Dp,
    modifier: Modifier = Modifier,
    brush: Brush = rememberOfflineShimmerBrush()
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(brush)
    )
}

@Composable
fun ShimmerGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    contentPadding: Dp = 14.dp,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    content: @Composable () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.cardBackground.copy(alpha = if (isDarkTheme) 0.72f else 0.88f))
            .border(1.dp, palette.cardBorder, shape)
            .padding(contentPadding)
    ) {
        content()
    }
}

@Composable
fun OfflineShimmerStatusBanner(
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    modifier: Modifier = Modifier,
    testTag: String = "offline_shimmer_banner"
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val pulseTransition = rememberInfiniteTransition(label = "offline_dot_pulse")
    val dotAlphaState = pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offline_dot_alpha"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.crimsonAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.09f))
            .border(
                width = 1.dp,
                color = palette.crimsonAccent.copy(alpha = 0.38f),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.CloudOff,
            contentDescription = stringResource(R.string.offline_cloud_mode_title),
            tint = palette.crimsonAccent,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.offline_cloud_mode_title),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlayfairDisplay,
                color = palette.inkPrimary
            )
            Text(
                text = stringResource(R.string.offline_cloud_mode_desc),
                fontSize = 11.sp,
                fontFamily = PlusJakartaSans,
                color = palette.inkSecondary
            )
        }
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .graphicsLayer { alpha = dotAlphaState.value }
                .background(palette.crimsonAccent)
        )
    }
}

/**
 * Compact directory skeleton cards rendered below the offline empty banner
 * in DashboardScreen (Records) so the list looks visibly alive and cloud-waiting.
 */
@Composable
fun DirectoryListShimmerSkeleton(
    count: Int = 5,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    modifier: Modifier = Modifier
) {
    val brush = rememberOfflineShimmerBrush(isDarkTheme)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("records_shimmer_skeleton"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(count) { idx ->
            ShimmerGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                contentPadding = 12.dp,
                isDarkTheme = isDarkTheme
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ShimmerCircle(size = 44.dp, brush = brush)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth(if (idx % 2 == 0) 0.62f else 0.50f)
                                .height(14.dp),
                            brush = brush
                        )
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth(0.38f)
                                .height(10.dp),
                            brush = brush
                        )
                    }
                    ShimmerBlock(
                        modifier = Modifier
                            .width(56.dp)
                            .height(26.dp),
                        brush = brush,
                        shape = RoundedCornerShape(50)
                    )
                }
            }
        }
    }
}

/**
 * Shimmer skeleton placeholders for ProfileScreen telemetry & sections
 * while keeping the interactive offline cloud sync card accessible.
 */
@Composable
fun ProfileTelemetryShimmerSkeleton(
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    modifier: Modifier = Modifier
) {
    val brush = rememberOfflineShimmerBrush(isDarkTheme)
    ShimmerGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_shimmer_skeleton"),
        cornerRadius = 22.dp,
        contentPadding = 16.dp,
        isDarkTheme = isDarkTheme
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShimmerCircle(size = 20.dp, brush = brush)
                ShimmerBlock(
                    modifier = Modifier
                        .width(170.dp)
                        .height(15.dp),
                    brush = brush
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                repeat(2) {
                    ShimmerBlock(
                        modifier = Modifier
                            .weight(1f)
                            .height(82.dp),
                        brush = brush,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
            ShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp),
                brush = brush,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}

/**
 * Shimmer skeleton for the RecordsDashboardScreen when offline.
 */
@Composable
fun RecordsDashboardShimmerSkeleton(
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    modifier: Modifier = Modifier
) {
    val brush = rememberOfflineShimmerBrush(isDarkTheme)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_panel_shimmer_skeleton"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OfflineShimmerStatusBanner(isDarkTheme = isDarkTheme, testTag = "dashboard_panel_offline_banner")
        repeat(2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                repeat(2) {
                    ShimmerBlock(
                        modifier = Modifier
                            .weight(1f)
                            .height(88.dp),
                        brush = brush,
                        shape = RoundedCornerShape(18.dp)
                    )
                }
            }
        }
        ShimmerBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp),
            brush = brush,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

/**
 * Shimmer skeleton grid for HomeScreen data cards while keeping
 * navigation buttons and offline banner functional.
 */
@Composable
fun HomeCardsShimmerSkeleton(
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    modifier: Modifier = Modifier
) {
    val brush = rememberOfflineShimmerBrush(isDarkTheme)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_shimmer_skeleton"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            repeat(2) {
                ShimmerGlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 22.dp,
                    contentPadding = 14.dp,
                    isDarkTheme = isDarkTheme
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ShimmerCircle(size = 34.dp, brush = brush)
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(22.dp),
                            brush = brush
                        )
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(11.dp),
                            brush = brush
                        )
                    }
                }
            }
        }
        ShimmerBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            brush = brush,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

/**
 * Full-screen shimmering map placeholder overlay shown over the Heatmap screen
 * when network connectivity is unavailable in Cloud-only mode.
 */
@Composable
fun HeatmapOfflineShimmerOverlay(
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val brush = rememberOfflineShimmerBrush(isDarkTheme)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBackground.copy(alpha = 0.92f))
            .testTag("heatmap_shimmer_skeleton")
    ) {
        // Subtle stylized map grid shimmer blocks
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 72.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OfflineShimmerStatusBanner(isDarkTheme = isDarkTheme, testTag = "heatmap_offline_banner")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(4) {
                    ShimmerBlock(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp),
                        brush = brush,
                        shape = RoundedCornerShape(50)
                    )
                }
            }
            ShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                brush = brush,
                shape = RoundedCornerShape(28.dp)
            )
            ShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp),
                brush = brush,
                shape = RoundedCornerShape(22.dp)
            )
        }
    }
}
