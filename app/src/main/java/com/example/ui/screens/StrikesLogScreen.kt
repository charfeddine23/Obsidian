package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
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
import com.example.data.model.StrikeEvent
import com.example.data.repository.IndividualRepository
import com.example.ui.components.GlassTypeBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassInnerPanel
import com.example.ui.components.StrikeEventLocationDialogHost
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayRose
import com.example.ui.theme.DayPurple
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import java.util.Locale

private enum class StrikesLogFilter {
    ALL,
    FIRST,
    ROUTINE,
    HISTORICAL,
    UNPINNED
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StrikesLogScreen(
    individualId: Long,
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    BackHandler {
        onNavigateBack()
    }

    val allList by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val allStrikeEvents by viewModel.allStrikeEvents.collectAsStateWithLifecycle()
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isHapticFeedbackEnabled by viewModel.isHapticFeedbackEnabled

    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val context = LocalContext.current
    val scaffoldPadding = LocalScaffoldContentPadding.current

    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentEmerald = if (isDarkTheme) NeonEmerald else DayEmerald
    val accentAmber = if (isDarkTheme) NeonAmber else DayOrange
    val accentViolet = if (isDarkTheme) NeonViolet else DayPurple
    val accentRose = if (isDarkTheme) NeonRose else DayRose
    val routineMagenta = if (isDarkTheme) Color(0xFFD946EF) else Color(0xFFA21CAF)
    val glassConfig = LocalLiquidGlassConfig.current

    val individual = remember(allList, individualId) {
        allList.firstOrNull { it.id == individualId }
    }
    val personStrikeEvents = remember(allStrikeEvents, individualId) {
        allStrikeEvents
            .filter { it.individualId == individualId }
            .sortedWith(
                compareByDescending<StrikeEvent> { it.hasLocation }
                    .thenByDescending { it.timestamp }
                    .thenByDescending { it.id }
            )
    }

    var selectedFilter by remember(individualId) { mutableStateOf(StrikesLogFilter.ALL) }
    var strikeEventForLocationEdit by remember { mutableStateOf<StrikeEvent?>(null) }

    val unpinnedCountCheck = remember(personStrikeEvents) { personStrikeEvents.count { !it.hasLocation } }
    androidx.compose.runtime.LaunchedEffect(unpinnedCountCheck) {
        if (unpinnedCountCheck == 0 && selectedFilter == StrikesLogFilter.UNPINNED) {
            selectedFilter = StrikesLogFilter.ALL
        }
    }

    if (individual == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(
                    top = scaffoldPadding.calculateTopPadding() + 16.dp,
                    bottom = scaffoldPadding.calculateBottomPadding() + 16.dp,
                    start = 16.dp,
                    end = 16.dp
                )
                .testTag("strikes_log_screen"),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                darkTheme = isDarkTheme
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonOff,
                        contentDescription = null,
                        tint = accentRose,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = when {
                            isAr -> "لم يتم العثور على ملف الضارب"
                            isFr -> "Profil striker introuvable"
                            else -> "Striker profile not found"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .then(
                                if (glassConfig.customGlassEnabled) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = accentCyan,
                                        isDarkTheme = isDarkTheme,
                                        isButton = true,
                                        cornerRadiusOverrideDp = 14.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(accentCyan.copy(alpha = 0.18f))
                                        .border(1.dp, accentCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                }
                            )
                            .clickable(onClick = onNavigateBack)
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .testTag("strikes_log_back_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                tint = accentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    isAr -> "رجوع"
                                    isFr -> "Retour"
                                    else -> "Back"
                                },
                                fontWeight = FontWeight.Bold,
                                color = accentCyan
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val firstCount = remember(personStrikeEvents) {
        personStrikeEvents.filter { it.isFirstStrike }.sumOf { it.count.coerceAtLeast(1) }
    }
    val routineCount = remember(personStrikeEvents) {
        personStrikeEvents.filter {
            !it.isFirstStrike && (it.hasLocation || !IndividualRepository.isHistoricalStrikeType(it.strikeType))
        }.sumOf { it.count.coerceAtLeast(1) }
    }
    val pinnedEventsCount = remember(personStrikeEvents) {
        personStrikeEvents.count { it.hasLocation }
    }
    val unpinnedEventsCount = remember(personStrikeEvents) {
        personStrikeEvents.count { !it.hasLocation }
    }

    val filteredEvents = remember(personStrikeEvents, selectedFilter) {
        when (selectedFilter) {
            StrikesLogFilter.ALL -> personStrikeEvents
            StrikesLogFilter.FIRST -> personStrikeEvents.filter { it.isFirstStrike }
            StrikesLogFilter.ROUTINE -> personStrikeEvents.filter {
                !it.isFirstStrike && !IndividualRepository.isHistoricalStrikeType(it.strikeType)
            }
            StrikesLogFilter.HISTORICAL -> personStrikeEvents.filter {
                IndividualRepository.isHistoricalStrikeType(it.strikeType)
            }
            StrikesLogFilter.UNPINNED -> personStrikeEvents.filter { !it.hasLocation }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(
                top = scaffoldPadding.calculateTopPadding() + 4.dp,
                bottom = scaffoldPadding.calculateBottomPadding()
            )
            .testTag("strikes_log_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Dedicated Top Navigation Strip (Back + Location Coverage Pill — NO Add Strikes button)
            item(key = "header_nav") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .then(
                                if (glassConfig.customGlassEnabled) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = accentCyan,
                                        isDarkTheme = isDarkTheme,
                                        isButton = true,
                                        cornerRadiusOverrideDp = 14.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isDarkTheme) Color(0x281E293B) else Color(0xECFFFFFF))
                                        .border(1.dp, accentCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                }
                            )
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                onNavigateBack()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("strikes_log_back_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = when {
                                isAr -> "رجوع"
                                isFr -> "Retour"
                                else -> "Back"
                            },
                            tint = accentCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                isAr -> "ملف الضارب"
                                isFr -> "Profil"
                                else -> "Profile"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = accentCyan
                        )
                    }

                    Row(
                        modifier = Modifier
                            .then(
                                if (glassConfig.customGlassEnabled) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = accentEmerald,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 12.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accentEmerald.copy(alpha = if (isDarkTheme) 0.16f else 0.11f))
                                        .border(1.dp, accentEmerald.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                }
                            )
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditLocationAlt,
                            contentDescription = null,
                            tint = accentEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                isAr -> "محددة الموقع: $pinnedEventsCount / ${personStrikeEvents.size}"
                                isFr -> "Localisés : $pinnedEventsCount / ${personStrikeEvents.size}"
                                else -> "Pinned: $pinnedEventsCount / ${personStrikeEvents.size}"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = accentEmerald
                        )
                    }
                }
            }

            // 2. Hero Summary Card
            item(key = "hero_summary") {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("strikes_log_summary_card_${individual.id}"),
                    shape = RoundedCornerShape(22.dp),
                    darkTheme = isDarkTheme
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                accentAmber.copy(alpha = 0.24f),
                                                accentCyan.copy(alpha = 0.18f)
                                            )
                                        )
                                    )
                                    .border(1.dp, accentAmber.copy(alpha = 0.55f), RoundedCornerShape(13.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Whatshot,
                                    contentDescription = null,
                                    tint = accentAmber,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = when {
                                        isAr -> "سجل السترايكات والتسجيلات"
                                        isFr -> "Journal des strikes & activités"
                                        else -> "Strikes Log & Events"
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PlusJakartaSans,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = individual.fullName,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    GlassTypeBadge(type = individual.type, darkTheme = isDarkTheme)
                                }
                            }
                        }

                        // 4-Column Quick Breakdown
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StrikesLogKpiTile(
                                label = when {
                                    isAr -> "التسجيلات"
                                    isFr -> "Événements"
                                    else -> "Events"
                                },
                                value = "${personStrikeEvents.size}",
                                accent = accentCyan,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                            StrikesLogKpiTile(
                                label = when {
                                    isAr -> "أولى"
                                    isFr -> "Premier"
                                    else -> "First"
                                },
                                value = "$firstCount",
                                accent = accentAmber,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                            StrikesLogKpiTile(
                                label = when {
                                    isAr -> "روتيني"
                                    isFr -> "Routinier"
                                    else -> "Routine"
                                },
                                value = "$routineCount",
                                accent = routineMagenta,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                            StrikesLogKpiTile(
                                label = when {
                                    isAr -> "مواقع"
                                    isFr -> "Lieux"
                                    else -> "Pinned"
                                },
                                value = "$pinnedEventsCount",
                                accent = accentEmerald,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = when {
                                isAr -> "عرض جميع التسجيلات مع إمكانية إضافة وتعديل الموقع الجغرافي لكل تسجيل."
                                isFr -> "Consultez tous les événements et ajoutez ou modifiez leur localisation."
                                else -> "View all recorded strike events and add or edit each location pin."
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            // 3. Category & Location Filter Chips
            if (personStrikeEvents.isNotEmpty()) {
                item(key = "filter_bar") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val filterItems = buildList {
                            add(
                                StrikesLogFilter.ALL to when {
                                    isAr -> "الكل (${personStrikeEvents.size})"
                                    isFr -> "Tous (${personStrikeEvents.size})"
                                    else -> "All (${personStrikeEvents.size})"
                                }
                            )
                            add(StrikesLogFilter.FIRST to "First Strike")
                            add(
                                StrikesLogFilter.ROUTINE to when {
                                    isAr -> "روتيني"
                                    isFr -> "Routinier"
                                    else -> "Routine"
                                }
                            )
                            add(
                                StrikesLogFilter.HISTORICAL to when {
                                    isAr -> "تاريخي"
                                    isFr -> "Historique"
                                    else -> "Historical"
                                }
                            )
                            if (unpinnedEventsCount > 0) {
                                add(
                                    StrikesLogFilter.UNPINNED to when {
                                        isAr -> "بدون موقع ($unpinnedEventsCount)"
                                        isFr -> "Sans lieu ($unpinnedEventsCount)"
                                        else -> "No Location ($unpinnedEventsCount)"
                                    }
                                )
                            }
                        }

                        filterItems.forEach { (flt, label) ->
                            val selected = selectedFilter == flt
                            val chipColor = when (flt) {
                                StrikesLogFilter.ALL -> accentCyan
                                StrikesLogFilter.FIRST -> accentAmber
                                StrikesLogFilter.ROUTINE -> routineMagenta
                                StrikesLogFilter.HISTORICAL -> accentEmerald
                                StrikesLogFilter.UNPINNED -> accentViolet
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("strikes_log_filter_${flt.name.lowercase()}")
                                    .then(
                                        if (glassConfig.customGlassEnabled) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = chipColor,
                                                isDarkTheme = isDarkTheme,
                                                isButton = true,
                                                selected = selected,
                                                cornerRadiusOverrideDp = 10.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (selected) chipColor.copy(alpha = if (isDarkTheme) 0.22f else 0.14f)
                                                    else if (isDarkTheme) Color(0x201E293B) else Color(0xFFE2E8F0)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (selected) chipColor.copy(alpha = 0.8f) else Color.Transparent,
                                                    RoundedCornerShape(10.dp)
                                                )
                                        }
                                    )
                                    .clickable {
                                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                        selectedFilter = flt
                                    }
                                    .padding(horizontal = 11.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    fontFamily = PlusJakartaSans,
                                    color = if (selected) chipColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 4. Empty State OR Dedicated Event Cards
            if (filteredEvents.isEmpty()) {
                item(key = "empty_state") {
                    LiquidGlassInnerPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("strikes_log_empty_state"),
                        darkTheme = isDarkTheme
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.EventNote,
                                contentDescription = null,
                                tint = accentCyan,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = when {
                                    personStrikeEvents.isEmpty() && isAr -> "لا توجد تسجيلات سترايك مسجلة بعد."
                                    personStrikeEvents.isEmpty() && isFr -> "Aucun événement de strike enregistré."
                                    personStrikeEvents.isEmpty() -> "No strike events logged yet."
                                    isAr -> "لا توجد تسجيلات مطابقة لهذا الفلتر."
                                    isFr -> "Aucun événement ne correspond à ce filtre."
                                    else -> "No matching strike events for this filter."
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = PlusJakartaSans,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredEvents,
                    key = { it.id }
                ) { ev ->
                    StrikesLogEventCard(
                        event = ev,
                        isDarkTheme = isDarkTheme,
                        isAr = isAr,
                        isFr = isFr,
                        accentCyan = accentCyan,
                        accentAmber = accentAmber,
                        accentEmerald = accentEmerald,
                        accentRose = accentRose,
                        routineMagenta = routineMagenta,
                        onEditLocation = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            strikeEventForLocationEdit = ev
                        },
                        onDeleteEvent = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            viewModel.deleteStrikeEvent(ev)
                        }
                    )
                }
            }
        }
    }

    // Location Add / Edit Dialog Host
    strikeEventForLocationEdit?.let { targetEvent ->
        StrikeEventLocationDialogHost(
            targetEvent = targetEvent,
            ownerPerson = individual,
            personStrikeEvents = personStrikeEvents,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onConfirm = { lat, lng, place, isFirstStrike ->
                viewModel.updateStrikeEventLocation(
                    eventId = targetEvent.id,
                    lat = lat,
                    lng = lng,
                    placeName = place,
                    isFirstStrike = isFirstStrike
                )
                strikeEventForLocationEdit = null
            },
            onClear = {
                viewModel.updateStrikeEventLocation(
                    eventId = targetEvent.id,
                    lat = null,
                    lng = null,
                    placeName = "",
                    isFirstStrike = targetEvent.isFirstStrike
                )
                strikeEventForLocationEdit = null
            },
            onDismiss = { strikeEventForLocationEdit = null }
        )
    }
}

@Composable
private fun StrikesLogKpiTile(
    label: String,
    value: String,
    accent: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val glassConfig = LocalLiquidGlassConfig.current
    Column(
        modifier = modifier
            .then(
                if (glassConfig.customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = accent,
                        isDarkTheme = isDarkTheme,
                        isInnerPanel = true,
                        cornerRadiusOverrideDp = 13.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(13.dp))
                        .background(accent.copy(alpha = if (isDarkTheme) 0.14f else 0.09f))
                        .border(0.9.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(13.dp))
                }
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PlusJakartaSans,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            fontFamily = PlusJakartaSans,
            color = accent,
            maxLines = 1
        )
    }
}

@Composable
private fun StrikesLogEventCard(
    event: StrikeEvent,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    accentCyan: Color,
    accentAmber: Color,
    accentEmerald: Color,
    accentRose: Color,
    routineMagenta: Color,
    onEditLocation: () -> Unit,
    onDeleteEvent: () -> Unit
) {
    val glassConfig = LocalLiquidGlassConfig.current
    val isHistorical = IndividualRepository.isHistoricalStrikeType(event.strikeType)
    val catColor = when {
        event.isFirstStrike -> accentAmber
        isHistorical -> accentEmerald
        else -> routineMagenta
    }
    val catLabel = when {
        event.isFirstStrike -> "First Strike"
        isHistorical -> when {
            isAr -> "تاريخي"
            isFr -> "Historique"
            else -> "Historical"
        }
        else -> when {
            isAr -> "روتيني"
            isFr -> "Routinier"
            else -> "Routine"
        }
    }
    val locText = if (event.hasLocation) {
        event.placeName.ifBlank {
            String.format(Locale.US, "%.4f, %.4f", event.lat, event.lng)
        }
    } else when {
        isAr -> "إضافة موقع"
        isFr -> "Ajouter un lieu"
        else -> "Add Location"
    }

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("person_strike_event_row_${event.id}"),
        shape = RoundedCornerShape(18.dp),
        darkTheme = isDarkTheme
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(catColor.copy(alpha = 0.2f))
                            .border(0.8.dp, catColor.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = catLabel,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = PlusJakartaSans,
                            color = catColor
                        )
                    }
                    Text(
                        text = "+${event.count}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PlusJakartaSans,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (event.time.isNotBlank()) "${event.date} • ${event.time}" else event.date,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onDeleteEvent,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_delete_strike_event_${event.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.delete),
                        tint = accentRose.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (event.notes.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (glassConfig.customGlassEnabled) {
                                Modifier.liquidGlassSurface(
                                    accentColor = catColor,
                                    isDarkTheme = isDarkTheme,
                                    isInnerPanel = true,
                                    cornerRadiusOverrideDp = 10.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isDarkTheme) Color(0x181E293B) else Color(0xFFF1F5F9))
                            }
                        )
                        .padding(horizontal = 9.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Notes,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(14.dp)
                    )
                    Text(
                        text = event.notes,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                }
            }

            if (event.hasLocation && event.lat != null && event.lng != null) {
                Text(
                    text = String.format(Locale.US, "%.5f, %.5f", event.lat, event.lng),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = PlusJakartaSans,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .then(
                            if (glassConfig.customGlassEnabled) {
                                Modifier.liquidGlassSurface(
                                    accentColor = catColor,
                                    isDarkTheme = isDarkTheme,
                                    isInnerPanel = true,
                                    cornerRadiusOverrideDp = 8.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isDarkTheme) Color(0x1CFFFFFF) else Color(0xFFE2E8F0))
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "BOOST: ${event.performanceValue}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val pinAccent = if (event.hasLocation) catColor else accentCyan
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .then(
                            if (glassConfig.customGlassEnabled) {
                                Modifier.liquidGlassSurface(
                                    accentColor = pinAccent,
                                    isDarkTheme = isDarkTheme,
                                    isButton = true,
                                    isInnerPanel = true,
                                    cornerRadiusOverrideDp = 11.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        if (event.hasLocation) catColor.copy(alpha = if (isDarkTheme) 0.16f else 0.11f)
                                        else accentCyan.copy(alpha = if (isDarkTheme) 0.16f else 0.11f)
                                    )
                                    .border(
                                        1.dp,
                                        pinAccent.copy(alpha = 0.55f),
                                        RoundedCornerShape(11.dp)
                                    )
                            }
                        )
                        .clickable(onClick = onEditLocation)
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                        .testTag("btn_edit_person_strike_loc_${event.id}")
                ) {
                    Icon(
                        imageVector = if (event.hasLocation) Icons.Default.LocationOn else Icons.Default.AddLocationAlt,
                        contentDescription = null,
                        tint = if (event.hasLocation) catColor else accentCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = locText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = if (event.hasLocation) MaterialTheme.colorScheme.onSurface else accentCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 175.dp)
                    )
                    if (event.hasLocation) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = when {
                                isAr -> "تعديل الموقع"
                                isFr -> "Modifier le lieu"
                                else -> "Edit Location"
                            },
                            tint = catColor,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
