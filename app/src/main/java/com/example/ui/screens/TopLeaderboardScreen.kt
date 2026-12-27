package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.data.model.Individual
import com.example.data.profile.StrikerDossierBackgroundPrefs
import com.example.ui.components.DirectoryListShimmerSkeleton
import com.example.ui.components.StrikerDossierBackground
import com.example.ui.components.StrikerStatus
import com.example.ui.components.TopFrostedLiquidGlassVeil
import com.example.ui.components.TopThreePodiumCard
import com.example.ui.components.drawStrikerRecordLuxuryCardBackdrop
import com.example.ui.components.evaluateStrikerDossierBackgrounds
import com.example.ui.components.luxuryRecordCardRimBrush
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper

private enum class LeaderboardMetric {
    SCORE,
    STRIKES,
    BOOST
}

@Composable
fun TopLeaderboardScreen(
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit,
    onOpenStrikerDetail: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val context = LocalContext.current
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val isNetworkOnline by viewModel.isNetworkOnline.collectAsStateWithLifecycle()

    val allList by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val allStrikeEvents by viewModel.allStrikeEvents.collectAsStateWithLifecycle()
    val lastStrikeMap by viewModel.individualLastStrikeMap.collectAsStateWithLifecycle()
    val knowledgeGraphState by viewModel.knowledgeGraphState.collectAsStateWithLifecycle()

    LaunchedEffect(context) {
        StrikerDossierBackgroundPrefs.ensureLoaded(context)
    }
    val savedBgSelections by StrikerDossierBackgroundPrefs.selections.collectAsStateWithLifecycle()
    val eventsByIndividual = remember(allStrikeEvents) { allStrikeEvents.groupBy { it.individualId } }

    var selectedMetric by rememberSaveable { mutableStateOf(LeaderboardMetric.SCORE) }

    val top100 = remember(allList, selectedMetric) {
        when (selectedMetric) {
            LeaderboardMetric.SCORE -> allList.sortedWith(
                compareByDescending<Individual> { it.totalScore }
                    .thenByDescending { it.strikeCount }
                    .thenByDescending { it.boost }
            )
            LeaderboardMetric.STRIKES -> allList.sortedWith(
                compareByDescending<Individual> { it.strikeCount }
                    .thenByDescending { it.totalScore }
                    .thenByDescending { it.boost }
            )
            LeaderboardMetric.BOOST -> allList.sortedWith(
                compareByDescending<Individual> { it.boost }
                    .thenByDescending { it.totalScore }
                    .thenByDescending { it.strikeCount }
            )
        }.take(100)
    }

    val topBackgroundByIndividual = remember(
        top100,
        eventsByIndividual,
        knowledgeGraphState.doubleStrikes,
        knowledgeGraphState.swapStrikes,
        knowledgeGraphState.links,
        savedBgSelections
    ) {
        top100.associate { person ->
            val unlocked = evaluateStrikerDossierBackgrounds(
                individual = person,
                strikeEvents = eventsByIndividual[person.id].orEmpty(),
                doubleStrikes = knowledgeGraphState.doubleStrikes,
                swapStrikes = knowledgeGraphState.swapStrikes,
                graphLinks = knowledgeGraphState.links
            )
            person.id to StrikerDossierBackgroundPrefs.resolveActive(
                unlockedBackgrounds = unlocked,
                manualSelection = savedBgSelections[person.id]
            )
        }
    }

    val hasAnyLuxuryBg = remember(topBackgroundByIndividual) {
        topBackgroundByIndividual.values.any { it != null }
    }
    val luxuryPhaseState = if (hasAnyLuxuryBg) {
        val luxuryTransition = rememberInfiniteTransition(label = "leaderboard_luxury_cards")
        luxuryTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "leaderboard_luxury_phase"
        )
    } else {
        null
    }

    BackHandler(onBack = onNavigateBack)

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val dirPalette = rememberRecordsDirectoryPalette(isDarkTheme)
    val glassSurfaceBrush = rememberObsidianGlassSurfaceBrush(isDarkTheme)
    val glassRimBrush = rememberObsidianGlassRimBrush(palette, isDarkTheme)
    val scaffoldPadding = LocalScaffoldContentPadding.current
    val goldAccent = if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFB45309)

    val topThree = remember(top100) { top100.take(3) }
    val restOfTop100 = remember(top100) { if (top100.size > 3) top100.drop(3) else emptyList() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("top_leaderboard_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("top_leaderboard_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 8.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Metric Switcher
            item(key = "leaderboard_header") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            IconButton(
                                onClick = {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    onNavigateBack()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("leaderboard_back_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(glassSurfaceBrush)
                                        .border(1.dp, glassRimBrush, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.cancel),
                                        tint = palette.inkPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Column {
                                Text(
                                    text = when {
                                        isAr -> "أفضل 100 ضارب"
                                        isFr -> "Top 100 Strikers"
                                        else -> "Top 100 Strikers"
                                    },
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlayfairDisplay,
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        isAr -> "الترتيب النخبوي العالمي حسب الإنجاز"
                                        isFr -> "Classement d'élite des joueurs"
                                        else -> "Elite ranking with dossier backgrounds"
                                    },
                                    fontSize = 11.sp,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Counter pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(goldAccent.copy(alpha = if (isDarkTheme) 0.18f else 0.12f))
                                .border(1.dp, goldAccent.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = goldAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${top100.size}/100",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = PlusJakartaSans,
                                color = goldAccent
                            )
                        }
                    }

                    // Metric Segmented Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDarkTheme) Color(0xDC0F151B) else palette.softSurface)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LeaderboardMetricChip(
                            label = if (isAr) "النقاط" else "Score",
                            icon = Icons.Default.Leaderboard,
                            selected = selectedMetric == LeaderboardMetric.SCORE,
                            accent = goldAccent,
                            isDarkTheme = isDarkTheme,
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                selectedMetric = LeaderboardMetric.SCORE
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("leaderboard_metric_score")
                        )
                        LeaderboardMetricChip(
                            label = if (isAr) "الضربات" else "Strikes",
                            icon = Icons.Default.Bolt,
                            selected = selectedMetric == LeaderboardMetric.STRIKES,
                            accent = palette.verifiedEmerald,
                            isDarkTheme = isDarkTheme,
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                selectedMetric = LeaderboardMetric.STRIKES
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("leaderboard_metric_strikes")
                        )
                        LeaderboardMetricChip(
                            label = if (isAr) "التعزيز" else "Boost",
                            icon = Icons.Default.Speed,
                            selected = selectedMetric == LeaderboardMetric.BOOST,
                            accent = palette.sagePillText,
                            isDarkTheme = isDarkTheme,
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                selectedMetric = LeaderboardMetric.BOOST
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("leaderboard_metric_boost")
                        )
                    }
                }
            }

            if (!isNetworkOnline && allList.isEmpty()) {
                item(key = "leaderboard_shimmer") {
                    DirectoryListShimmerSkeleton(count = 6, isDarkTheme = isDarkTheme)
                }
            } else if (top100.isEmpty()) {
                item(key = "leaderboard_empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(glassSurfaceBrush)
                            .border(1.dp, glassRimBrush, RoundedCornerShape(24.dp))
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = goldAccent,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (isAr) "لا يوجد لاعبون بعد" else "No Ranked Strikers Yet",
                            fontSize = 18.sp,
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            color = palette.inkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isAr) "أضف سجلات وضربات لتظهر هنا قائمة أفضل 100 ضارب." else "Add records and strikes to populate the Top 100 leaderboard.",
                            fontSize = 12.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Hero Top-3 Podium using players' unlocked backgrounds!
                if (topThree.isNotEmpty()) {
                    item(key = "leaderboard_podium") {
                        TopThreePodiumCard(
                            leaders = topThree,
                            isDarkTheme = isDarkTheme,
                            isAr = isAr,
                            playerBackgrounds = topBackgroundByIndividual,
                            luxuryPhaseState = luxuryPhaseState,
                            onLeaderClick = { personId ->
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                onOpenStrikerDetail(personId)
                            }
                        )
                    }
                }

                if (restOfTop100.isNotEmpty()) {
                    item(key = "leaderboard_rest_divider") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isAr) "الترتيب #4 — #${top100.size}" else "Rankings #4 — #${top100.size}",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlayfairDisplay,
                                color = palette.inkPrimary
                            )
                            Text(
                                text = when (selectedMetric) {
                                    LeaderboardMetric.SCORE -> if (isAr) "مرتّب بالنقاط" else "By Score"
                                    LeaderboardMetric.STRIKES -> if (isAr) "مرتّب بالضربات" else "By Strikes"
                                    LeaderboardMetric.BOOST -> if (isAr) "مرتّب بالتعزيز" else "By Boost"
                                },
                                fontSize = 10.5.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.inkMuted
                            )
                        }
                    }

                    itemsIndexed(
                        items = restOfTop100,
                        key = { _, person -> "lb_${person.id}" },
                        contentType = { _, _ -> "leaderboard_row" }
                    ) { index, person ->
                        val rank = index + 4
                        val status = viewModel.getStatusForIndividual(person, lastStrikeMap)
                        val playerBg = topBackgroundByIndividual[person.id]
                        LeaderboardPlayerRowCard(
                            rank = rank,
                            individual = person,
                            status = status,
                            selectedMetric = selectedMetric,
                            playerBackground = playerBg,
                            luxuryPhaseState = luxuryPhaseState,
                            palette = dirPalette,
                            isDarkTheme = isDarkTheme,
                            isAr = isAr,
                            isFr = isFr,
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                onOpenStrikerDetail(person.id)
                            }
                        )
                    }
                }
            }
        }

        // Top frosted fade-in liquid glass veil behind the floating top bar
        TopFrostedLiquidGlassVeil(
            height = scaffoldPadding.calculateTopPadding() + 30.dp,
            isDarkTheme = isDarkTheme,
            testTag = "leaderboard_top_frosted_veil"
        )
    }
}

@Composable
private fun LeaderboardPlayerRowCard(
    rank: Int,
    individual: Individual,
    status: StrikerStatus,
    selectedMetric: LeaderboardMetric,
    playerBackground: StrikerDossierBackground?,
    luxuryPhaseState: State<Float>?,
    palette: RecordsDirectoryPalette,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(22.dp)
    val dossierPalette = rememberEditorialProfilePalette(isDarkTheme)
    val glassSurfaceBrush = rememberObsidianGlassSurfaceBrush(isDarkTheme)
    val baseRimBrush = rememberObsidianGlassRimBrush(dossierPalette, isDarkTheme)
    val luxuryRimBrush = remember(playerBackground) {
        playerBackground?.let { luxuryRecordCardRimBrush(it) }
    }
    val hasLuxuryBg = playerBackground != null
    val cardSeed = remember(individual.id) { (individual.id and 0x7FFF).toInt() }
    val isTopTen = rank <= 10
    val rankAccent = when {
        hasLuxuryBg -> playerBackground!!.palette.accentGlow
        isTopTen -> if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFB45309)
        else -> palette.emeraldAccent
    }
    val primaryValue = when (selectedMetric) {
        LeaderboardMetric.SCORE -> Individual.formatNumber(individual.totalScore)
        LeaderboardMetric.STRIKES -> "${individual.strikeCount}"
        LeaderboardMetric.BOOST -> Individual.formatNumber(individual.boost)
    }
    val primaryLabel = when (selectedMetric) {
        LeaderboardMetric.SCORE -> if (isAr) "نقطة" else "PTS"
        LeaderboardMetric.STRIKES -> if (isAr) "ضربة" else "STR"
        LeaderboardMetric.BOOST -> if (isAr) "تعزيز" else "BST"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (hasLuxuryBg) 10.dp else if (isDarkTheme) 5.dp else 6.dp,
                shape = cardShape,
                ambientColor = playerBackground?.palette?.highlight?.copy(alpha = 0.34f)
                    ?: Color(if (isDarkTheme) 0x2C000000 else 0x0E181D1A),
                spotColor = playerBackground?.palette?.accentGlow?.copy(alpha = 0.38f)
                    ?: Color(if (isDarkTheme) 0x34000000 else 0x12181D1A)
            )
            .clip(cardShape)
            .let { mod ->
                if (hasLuxuryBg) mod else mod.background(glassSurfaceBrush)
            }
            .drawBehind {
                if (playerBackground != null) {
                    drawStrikerRecordLuxuryCardBackdrop(
                        background = playerBackground,
                        phase = luxuryPhaseState?.value ?: 0.24f,
                        seedIndex = cardSeed,
                        isGridCard = false
                    )
                } else if (isTopTen) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                rankAccent.copy(alpha = if (isDarkTheme) 0.12f else 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.10f, size.height * 0.5f),
                            radius = size.maxDimension * 0.42f
                        ),
                        radius = size.maxDimension * 0.42f,
                        center = Offset(size.width * 0.10f, size.height * 0.5f)
                    )
                }
            }
            .border(
                width = if (hasLuxuryBg) 1.25.dp else if (isTopTen) 1.1.dp else 1.dp,
                brush = luxuryRimBrush ?: baseRimBrush,
                shape = cardShape
            )
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag("leaderboard_row_$rank"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rank Badge (#4 - #100)
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    if (hasLuxuryBg) {
                        playerBackground!!.palette.deepBase.copy(alpha = 0.72f)
                    } else if (isTopTen) {
                        rankAccent.copy(alpha = if (isDarkTheme) 0.18f else 0.14f)
                    } else {
                        palette.pillBackground
                    }
                )
                .border(
                    width = 0.9.dp,
                    color = if (isTopTen || hasLuxuryBg) rankAccent.copy(alpha = 0.55f) else palette.cardBorder,
                    shape = RoundedCornerShape(11.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$rank",
                fontSize = if (rank >= 100) 11.5.sp else 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlayfairDisplay,
                color = if (isTopTen || hasLuxuryBg) rankAccent else palette.inkPrimary
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Avatar with luxury frame if unlocked
        EditorialContactAvatar(
            fullName = individual.fullName,
            status = status,
            cardBackground = playerBackground?.palette?.deepBase ?: palette.cardBackground,
            isDarkTheme = isDarkTheme,
            size = 42.dp,
            luxuryBackground = playerBackground
        )

        Spacer(modifier = Modifier.width(10.dp))

        // Name + Background badge + Secondary telemetry
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = individual.fullName,
                    fontSize = 14.sp,
                    fontWeight = if (hasLuxuryBg) FontWeight.Bold else FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = if (hasLuxuryBg) Color.White else palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (playerBackground != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(playerBackground.palette.deepBase.copy(alpha = 0.85f))
                            .border(
                                width = 0.9.dp,
                                color = playerBackground.palette.accentGlow.copy(alpha = 0.68f),
                                shape = RoundedCornerShape(50)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = playerBackground.icon,
                            contentDescription = playerBackground.localizedTitle(isAr, isFr),
                            tint = playerBackground.palette.accentGlow,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = playerBackground.shortBadgeText(isAr, isFr),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = playerBackground.palette.accentGlow,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val classText = individual.dType.ifBlank { "Class ${individual.type}" }
                Text(
                    text = classText,
                    fontSize = 10.5.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasLuxuryBg) Color.White.copy(alpha = 0.82f) else palette.inkSecondary,
                    maxLines = 1
                )
                Text(
                    text = "•",
                    fontSize = 10.sp,
                    color = if (hasLuxuryBg) Color.White.copy(alpha = 0.50f) else palette.inkMuted
                )
                Text(
                    text = if (isAr) "${individual.strikeCount} ضربة" else "${individual.strikeCount} str",
                    fontSize = 10.5.sp,
                    fontFamily = PlusJakartaSans,
                    color = if (hasLuxuryBg) Color.White.copy(alpha = 0.82f) else palette.inkMuted,
                    maxLines = 1
                )
                Text(
                    text = "•",
                    fontSize = 10.sp,
                    color = if (hasLuxuryBg) Color.White.copy(alpha = 0.50f) else palette.inkMuted
                )
                Text(
                    text = "B ${Individual.formatNumber(individual.boost)}",
                    fontSize = 10.5.sp,
                    fontFamily = PlusJakartaSans,
                    color = if (hasLuxuryBg) Color.White.copy(alpha = 0.82f) else palette.inkMuted,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Hero Primary Metric Pill
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (hasLuxuryBg) {
                        playerBackground!!.palette.deepBase.copy(alpha = 0.78f)
                    } else {
                        rankAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f)
                    }
                )
                .border(
                    width = 0.9.dp,
                    color = rankAccent.copy(alpha = if (hasLuxuryBg) 0.65f else 0.35f),
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = primaryValue,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlayfairDisplay,
                color = if (hasLuxuryBg) Color.White else palette.inkPrimary,
                maxLines = 1
            )
            Text(
                text = primaryLabel,
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = PlusJakartaSans,
                color = rankAccent,
                letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
private fun LeaderboardMetricChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .background(
                if (selected) {
                    accent.copy(alpha = if (isDarkTheme) 0.22f else 0.14f)
                } else {
                    Color.Transparent
                }
            )
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) accent.copy(alpha = 0.48f) else Color.Transparent,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else palette.inkMuted,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontFamily = PlusJakartaSans,
            color = if (selected) palette.inkPrimary else palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
