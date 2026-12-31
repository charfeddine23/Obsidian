package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Individual
import com.example.ui.components.AnimatedVsSwapButton
import com.example.ui.components.ComparisonRadarChart
import com.example.ui.components.GlassTypeBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SharedVsUniqueTagsMatrix
import com.example.ui.components.SmartMetricComparisonBar
import com.example.ui.components.StrikerStatus
import com.example.ui.components.StrikerStatusBadge
import com.example.ui.components.DynamicAnimatedProfileCard
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper

@Composable
fun ComparisonScreen(
    viewModel: IndividualViewModel,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onNavigateBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isHapticFeedbackEnabled by viewModel.isHapticFeedbackEnabled
    val allList by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val personA by viewModel.personA.collectAsStateWithLifecycle()
    val personB by viewModel.personB.collectAsStateWithLifecycle()
    val lastStrikeMap by viewModel.individualLastStrikeMap.collectAsStateWithLifecycle()
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val accentCyan = palette.verifiedEmerald
    val accentViolet = palette.amberAccent
    val accentAmber = palette.amberAccent
    val selectableList = allList

    // 0 = Person A picker, 1 = Person B picker
    var activePickerSlot by remember { mutableStateOf<Int?>(null) }
    val scaffoldPadding = LocalScaffoldContentPadding.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 16.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (onNavigateBack != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(palette.cardBackground)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                onNavigateBack()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("compare_back_to_home_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isAr) "العودة إلى Home" else "Back to Home",
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Home",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkPrimary
                        )
                    }
                    Text(
                        text = stringResource(R.string.nav_compare),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary
                    )
                }
            }
        }

        // Person Selectors & Matchup Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Selector Person A
                Box(modifier = Modifier.weight(1f)) {
                    PersonSelectorCard(
                        label = stringResource(R.string.select_person_a),
                        person = personA,
                        status = personA?.let { viewModel.getStatusForIndividual(it, lastStrikeMap) },
                        accentColor = accentCyan,
                        onClick = { activePickerSlot = 0 },
                        testTag = "selector_person_a",
                        isAr = isAr,
                        isDarkTheme = isDarkTheme
                    )
                }

                // Animated Interactive VS Swap Badge
                AnimatedVsSwapButton(
                    onSwap = {
                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                        viewModel.swapComparisonPersons()
                    },
                    isDarkTheme = isDarkTheme,
                    contentDescription = stringResource(R.string.swap),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                // Selector Person B
                Box(modifier = Modifier.weight(1f)) {
                    PersonSelectorCard(
                        label = stringResource(R.string.select_person_b),
                        person = personB,
                        status = personB?.let { viewModel.getStatusForIndividual(it, lastStrikeMap) },
                        accentColor = accentViolet,
                        onClick = { activePickerSlot = 1 },
                        testTag = "selector_person_b",
                        isAr = isAr,
                        isDarkTheme = isDarkTheme
                    )
                }
            }
        }

        val currentA = personA
        val currentB = personB
        if (currentA != null && currentB != null) {
            val a = currentA
            val b = currentB

            // Overall Summary Card
            item {
                val aWins = (if (a.totalScore > b.totalScore) 1 else 0) +
                        (if (a.boost > b.boost) 1 else 0) +
                        (if (a.size > b.size) 1 else 0) +
                        (if (a.strikeCount > b.strikeCount) 1 else 0) +
                        (if (a.sScore > b.sScore) 1 else 0) +
                        (if (a.fScore > b.fScore) 1 else 0) +
                        (if (a.cScore > b.cScore) 1 else 0)

                val bWins = (if (b.totalScore > a.totalScore) 1 else 0) +
                        (if (b.boost > a.boost) 1 else 0) +
                        (if (b.size > a.size) 1 else 0) +
                        (if (b.strikeCount > a.strikeCount) 1 else 0) +
                        (if (b.sScore > a.sScore) 1 else 0) +
                        (if (b.fScore > a.fScore) 1 else 0) +
                        (if (b.cScore > a.cScore) 1 else 0)

                val leadsWithStr = stringResource(R.string.leads_with)
                val categoriesStr = stringResource(R.string.categories)
                val perfectBalanceStr = stringResource(R.string.perfect_balance)

                val leaderText = if (aWins > bWins) {
                    "${a.fullName} $leadsWithStr $aWins $categoriesStr"
                } else if (bWins > aWins) {
                    "${b.fullName} $leadsWithStr $bWins $categoriesStr"
                } else {
                    "$perfectBalanceStr ($aWins — $bWins)"
                }

                val leaderColor = if (aWins > bWins) accentCyan else if (bWins > aWins) accentViolet else accentAmber

                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    darkTheme = isDarkTheme
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = leaderColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.analytical_verdict),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkMuted,
                                letterSpacing = 1.2.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = leaderText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EditorialPillBadge(
                                text = "${a.fullName} ($aWins)",
                                palette = palette,
                                dotColor = accentCyan
                            )
                            EditorialPillBadge(
                                text = "${b.fullName} ($bWins)",
                                palette = palette,
                                dotColor = accentViolet
                            )
                        }
                    }
                }
            }

            // 6-Axis Radar Comparison Chart
            item {
                ComparisonRadarChart(
                    personA = a,
                    personB = b,
                    currentLang = currentLang,
                    isDarkTheme = isDarkTheme
                )
            }

            // Analytical Metric Comparisons List
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    darkTheme = isDarkTheme
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = if (isAr) "تفصيل المؤشرات والمقاييس" else "METRIC BREAKDOWN",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 1.sp
                        )

                        // 0. TOTAL SCORE (BOOST × Strikes)
                        SmartMetricComparisonBar(
                            title = if (isAr) "النتيجة الإجمالية (التعزيز × الضربات)" else "TOTAL SCORE (BOOST × Strikes)",
                            valueA = a.totalScore,
                            valueB = b.totalScore,
                            labelA = a.fullName.take(8),
                            labelB = b.fullName.take(8),
                            darkTheme = isDarkTheme
                        )

                        // 1. BOOST
                        SmartMetricComparisonBar(
                            title = if (isAr) "التعزيز (المعادلة الديناميكية)" else "BOOST (Dynamic Formula)",
                            valueA = a.boost,
                            valueB = b.boost,
                            labelA = a.fullName.take(8),
                            labelB = b.fullName.take(8),
                            darkTheme = isDarkTheme
                        )

                        // 2. Size (Length * Width)
                        SmartMetricComparisonBar(
                            title = if (isAr) "الحجم (الطول × العرض)" else "Size (Length × Width)",
                            valueA = a.size,
                            valueB = b.size,
                            labelA = a.fullName.take(8),
                            labelB = b.fullName.take(8),
                            darkTheme = isDarkTheme
                        )

                        // 3. Strike Count
                        SmartMetricComparisonBar(
                            title = if (isAr) "عدد الضربات" else "Strike Count",
                            valueA = a.strikeCount.toDouble(),
                            valueB = b.strikeCount.toDouble(),
                            labelA = a.fullName.take(8),
                            labelB = b.fullName.take(8),
                            darkTheme = isDarkTheme
                        )

                        // 4. S SCORE
                        SmartMetricComparisonBar(
                            title = if (isAr) "نقاط S" else "S SCORE",
                            valueA = a.sScore,
                            valueB = b.sScore,
                            labelA = a.fullName.take(8),
                            labelB = b.fullName.take(8),
                            darkTheme = isDarkTheme
                        )

                        // 5. F SCORE
                        SmartMetricComparisonBar(
                            title = if (isAr) "نقاط F" else "F SCORE",
                            valueA = a.fScore,
                            valueB = b.fScore,
                            labelA = a.fullName.take(8),
                            labelB = b.fullName.take(8),
                            darkTheme = isDarkTheme
                        )

                        // 6. C SCORE
                        SmartMetricComparisonBar(
                            title = if (isAr) "نقاط C" else "C SCORE",
                            valueA = a.cScore,
                            valueB = b.cScore,
                            labelA = a.fullName.take(8),
                            labelB = b.fullName.take(8),
                            darkTheme = isDarkTheme
                        )
                    }
                }
            }

            // Shared vs Unique Tactical Tags Matrix (S / C / F)
            item {
                SharedVsUniqueTagsMatrix(
                    personA = a,
                    personB = b,
                    currentLang = currentLang,
                    isDarkTheme = isDarkTheme
                )
            }
        } else {
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    darkTheme = isDarkTheme
                ) {
                    Text(
                        text = if (isAr) {
                            "يرجى إضافة شخصين على الأقل لإجراء المقارنة التحليلية."
                        } else {
                            "Please add at least two individuals to perform analytical comparison."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(48.dp))
        }
    }

    activePickerSlot?.let { slot ->
        val isSlotA = slot == 0
        LuxuryComparisonPersonPickerDialog(
            title = if (isSlotA) stringResource(R.string.select_person_a) else stringResource(R.string.select_person_b),
            slotBadge = if (isSlotA) "A" else "B",
            accentColor = if (isSlotA) accentCyan else accentViolet,
            individuals = selectableList,
            selectedId = if (isSlotA) personA?.id else personB?.id,
            otherSlotId = if (isSlotA) personB?.id else personA?.id,
            otherSlotBadge = if (isSlotA) "B" else "A",
            getStatus = { viewModel.getStatusForIndividual(it, lastStrikeMap) },
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onSelect = { chosen ->
                if (isSlotA) {
                    viewModel.selectPersonA(chosen.id)
                } else {
                    viewModel.selectPersonB(chosen.id)
                }
                activePickerSlot = null
            },
            onDismiss = { activePickerSlot = null }
        )
    }
}

@Composable
fun PersonSelectorCard(
    label: String,
    person: Individual?,
    status: StrikerStatus?,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    isAr: Boolean = true,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val boostTextColor = palette.verifiedEmerald
    if (person != null && status != null) {
        DynamicAnimatedProfileCard(
            status = status,
            modifier = modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
            shape = RoundedCornerShape(20.dp),
            darkTheme = isDarkTheme
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = palette.inkMuted,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = person.fullName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    StrikerStatusBadge(status = status, darkTheme = isDarkTheme)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassTypeBadge(type = person.type, darkTheme = isDarkTheme)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isAr) "التعزيز ${person.boost}" else "BOOST ${person.boost}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = boostTextColor
                    )
                }
            }
        }
    } else {
        LiquidGlassCard(
            modifier = modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
            shape = RoundedCornerShape(20.dp),
            darkTheme = isDarkTheme
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = palette.inkMuted,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isAr) "اختر…" else "Select…",
                    fontSize = 14.sp,
                    fontFamily = PlayfairDisplay,
                    color = palette.inkSecondary
                )
            }
        }
    }
}
