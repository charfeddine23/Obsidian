package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.AppScreen
import com.example.R
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.rememberEditorialProfilePalette

/**
 * Full-screen, route-matched Shimmer Skeleton used by MainActivity whenever
 * the device is offline in Cloud-only mode for secondary/data screens.
 */
@Composable
fun OfflineAppScreenShimmerSkeleton(
    screen: AppScreen,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val brush = rememberOfflineShimmerBrush(isDarkTheme)
    val scaffoldPadding = LocalScaffoldContentPadding.current

    if (screen == AppScreen.KNOWLEDGE_GRAPH) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.pageBackground)
                .testTag("offline_shimmer_screen_knowledge_graph")
        ) {
            val lineColor = if (isDarkTheme) Color(0xFF263445) else Color(0xFFD5DCE6)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val nodes = listOf(
                    Offset(size.width * 0.50f, size.height * 0.42f),
                    Offset(size.width * 0.22f, size.height * 0.28f),
                    Offset(size.width * 0.78f, size.height * 0.30f),
                    Offset(size.width * 0.24f, size.height * 0.58f),
                    Offset(size.width * 0.76f, size.height * 0.56f),
                    Offset(size.width * 0.50f, size.height * 0.68f)
                )
                for (i in 1 until nodes.size) {
                    drawLine(
                        color = lineColor,
                        start = nodes[0],
                        end = nodes[i],
                        strokeWidth = 3f
                    )
                }
                drawLine(color = lineColor, start = nodes[1], end = nodes[3], strokeWidth = 2f)
                drawLine(color = lineColor, start = nodes[2], end = nodes[4], strokeWidth = 2f)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(brush)
                    .border(1.dp, palette.cardBorder, CircleShape)
            )
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(
                        top = scaffoldPadding.calculateTopPadding() + 10.dp,
                        start = 16.dp,
                        end = 16.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onNavigateBack != null) {
                        OfflineShimmerBackButton(onNavigateBack = onNavigateBack, isDarkTheme = isDarkTheme)
                    }
                    ShimmerBlock(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp),
                        brush = brush,
                        shape = RoundedCornerShape(50)
                    )
                }
                OfflineShimmerStatusBanner(isDarkTheme = isDarkTheme)
            }
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .testTag("offline_shimmer_screen_${screen.name.lowercase()}"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 10.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "shimmer_top_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onNavigateBack != null) {
                        OfflineShimmerBackButton(onNavigateBack = onNavigateBack, isDarkTheme = isDarkTheme)
                    }
                    ShimmerBlock(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp),
                        brush = brush,
                        shape = RoundedCornerShape(10.dp)
                    )
                    ShimmerCircle(size = 38.dp, brush = brush)
                }
            }

            item(key = "shimmer_offline_banner") {
                OfflineShimmerStatusBanner(isDarkTheme = isDarkTheme)
            }

            when (screen) {
                AppScreen.FLAME -> {
                    item(key = "flame_orb") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ShimmerCircle(size = 152.dp, brush = brush)
                            ShimmerBlock(
                                modifier = Modifier
                                    .width(150.dp)
                                    .height(24.dp),
                                brush = brush
                            )
                            ShimmerBlock(
                                modifier = Modifier
                                    .width(210.dp)
                                    .height(12.dp),
                                brush = brush
                            )
                        }
                    }
                    item(key = "flame_stats") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            repeat(3) {
                                ShimmerBlock(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(78.dp),
                                    brush = brush,
                                    shape = RoundedCornerShape(18.dp)
                                )
                            }
                        }
                    }
                    items(4) {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            brush = brush,
                            shape = RoundedCornerShape(18.dp)
                        )
                    }
                }

                AppScreen.COMPARISON -> {
                    item(key = "compare_vs") {
                        ShimmerGlassCard(modifier = Modifier.fillMaxWidth(), isDarkTheme = isDarkTheme) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ShimmerCircle(size = 64.dp, brush = brush)
                                    ShimmerBlock(modifier = Modifier.width(72.dp).height(12.dp), brush = brush)
                                }
                                ShimmerCircle(size = 34.dp, brush = brush)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ShimmerCircle(size = 64.dp, brush = brush)
                                    ShimmerBlock(modifier = Modifier.width(72.dp).height(12.dp), brush = brush)
                                }
                            }
                        }
                    }
                    item(key = "compare_chart") {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp),
                            brush = brush,
                            shape = RoundedCornerShape(22.dp)
                        )
                    }
                    items(4) {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            brush = brush,
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }

                AppScreen.STRIKE -> {
                    item(key = "strike_selector") {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp),
                            brush = brush,
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                    item(key = "strike_orb_cta") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ShimmerCircle(size = 132.dp, brush = brush)
                            ShimmerBlock(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(14.dp),
                                brush = brush
                            )
                        }
                    }
                    items(4) {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp),
                            brush = brush,
                            shape = RoundedCornerShape(18.dp)
                        )
                    }
                }

                AppScreen.INVENTORY -> {
                    item(key = "inv_tabs") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            repeat(3) {
                                ShimmerBlock(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp),
                                    brush = brush,
                                    shape = RoundedCornerShape(50)
                                )
                            }
                        }
                    }
                    items(4) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            repeat(2) {
                                ShimmerGlassCard(
                                    modifier = Modifier.weight(1f),
                                    cornerRadius = 20.dp,
                                    contentPadding = 14.dp,
                                    isDarkTheme = isDarkTheme
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        ShimmerCircle(size = 44.dp, brush = brush)
                                        ShimmerBlock(
                                            modifier = Modifier
                                                .fillMaxWidth(0.75f)
                                                .height(14.dp),
                                            brush = brush
                                        )
                                        ShimmerBlock(
                                            modifier = Modifier
                                                .fillMaxWidth(0.45f)
                                                .height(10.dp),
                                            brush = brush
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AppScreen.TASKS -> {
                    item(key = "tasks_tabs") {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            brush = brush,
                            shape = RoundedCornerShape(50)
                        )
                    }
                    item(key = "tasks_progress") {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp),
                            brush = brush,
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                    items(6) {
                        ShimmerGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            contentPadding = 14.dp,
                            isDarkTheme = isDarkTheme
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ShimmerCircle(size = 26.dp, brush = brush)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ShimmerBlock(
                                        modifier = Modifier
                                            .fillMaxWidth(0.72f)
                                            .height(13.dp),
                                        brush = brush
                                    )
                                    ShimmerBlock(
                                        modifier = Modifier
                                            .fillMaxWidth(0.42f)
                                            .height(10.dp),
                                        brush = brush
                                    )
                                }
                                ShimmerBlock(
                                    modifier = Modifier
                                        .width(54.dp)
                                        .height(24.dp),
                                    brush = brush,
                                    shape = RoundedCornerShape(50)
                                )
                            }
                        }
                    }
                }

                AppScreen.ROADMAP -> {
                    item(key = "roadmap_header") {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp),
                            brush = brush,
                            shape = RoundedCornerShape(22.dp)
                        )
                    }
                    items(7) { index ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (index % 2 == 0) 20.dp else 64.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ShimmerCircle(size = 56.dp, brush = brush)
                            ShimmerBlock(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                brush = brush,
                                shape = RoundedCornerShape(16.dp)
                            )
                        }
                    }
                }

                AppScreen.STRIKER_DETAIL -> {
                    item(key = "detail_hero") {
                        ShimmerGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 24.dp,
                            contentPadding = 16.dp,
                            isDarkTheme = isDarkTheme
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ShimmerCircle(size = 68.dp, brush = brush)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ShimmerBlock(
                                        modifier = Modifier
                                            .fillMaxWidth(0.65f)
                                            .height(18.dp),
                                        brush = brush
                                    )
                                    ShimmerBlock(
                                        modifier = Modifier
                                            .fillMaxWidth(0.45f)
                                            .height(12.dp),
                                        brush = brush
                                    )
                                }
                            }
                        }
                    }
                    item(key = "detail_tabs") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            repeat(3) {
                                ShimmerBlock(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp),
                                    brush = brush,
                                    shape = RoundedCornerShape(50)
                                )
                            }
                        }
                    }
                    item(key = "detail_chart") {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            brush = brush,
                            shape = RoundedCornerShape(22.dp)
                        )
                    }
                    items(3) {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp),
                            brush = brush,
                            shape = RoundedCornerShape(18.dp)
                        )
                    }
                }

                AppScreen.ACCOUNT_INFO,
                AppScreen.TITLES_MANAGER,
                AppScreen.GRAND_G_CONSOLE -> {
                    item(key = "acct_avatar") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ShimmerCircle(size = 88.dp, brush = brush)
                            ShimmerBlock(
                                modifier = Modifier
                                    .width(140.dp)
                                    .height(14.dp),
                                brush = brush
                            )
                        }
                    }
                    items(3) {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp),
                            brush = brush,
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                    item(key = "acct_titles_grid") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(3) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    repeat(3) {
                                        ShimmerBlock(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp),
                                            brush = brush,
                                            shape = RoundedCornerShape(50)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // STRIKES_LOG, STRIKER_EDIT_LOCATIONS, FLAME_RULES, FLAME_ACTIVITY_LOG, DEVIATIONS
                    item(key = "generic_hero") {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(98.dp),
                            brush = brush,
                            shape = RoundedCornerShape(22.dp)
                        )
                    }
                    items(5) {
                        DirectoryListShimmerSkeleton(count = 1, isDarkTheme = isDarkTheme)
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineShimmerBackButton(
    onNavigateBack: () -> Unit,
    isDarkTheme: Boolean
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .background(palette.cardBackground)
            .border(1.dp, palette.cardBorder, CircleShape)
            .clickable(onClick = onNavigateBack)
            .testTag("offline_shimmer_back_btn"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.cancel),
            tint = palette.inkPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}
