package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.repository.IndividualRepository
import com.example.ui.components.CosmicStrikeButton
import com.example.ui.components.FirstStrikeLocationPickerDialog
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassOutlinedButton
import com.example.ui.components.GlassTypeBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.StrikerStatus
import com.example.ui.components.StrikerStatusBadge
import com.example.ui.map.MapStyleHelper
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.EditorialCapsuleButton
import com.example.ui.theme.EditorialOutlinedCapsuleButton
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.BiometricAvailability
import com.example.util.FingerprintAuthHelper
import com.example.util.HapticHelper
import com.example.util.SmartSearchMatcher
import com.example.util.rememberFragmentActivity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class StrikeFeedFilter {
    ALL,
    FIRST,
    ROUTINE,
    HISTORICAL,
    NO_LOCATION
}

@Composable
fun StrikeScreen(
    viewModel: IndividualViewModel,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onAuthenticateDelete: ((
        title: String,
        subtitle: String,
        cancelText: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onCancel: () -> Unit
    ) -> Unit)? = null,
    onNavigateBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isHapticFeedbackEnabled by viewModel.isHapticFeedbackEnabled
    val allList by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val allStrikeEvents by viewModel.allStrikeEvents.collectAsStateWithLifecycle()
    val allTimeStrikesCount by viewModel.allTimeStrikesCount.collectAsStateWithLifecycle()
    val lastStrikeMap by viewModel.individualLastStrikeMap.collectAsStateWithLifecycle()
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentRose = palette.crimsonAccent

    val totalAllTimeStrikes = maxOf(allTimeStrikesCount, allList.sumOf { it.strikeCount })

    var showStrikeTargetPicker by remember { mutableStateOf(false) }
    var pendingTargetPersonForLocation by remember { mutableStateOf<Pair<Individual, Int>?>(null) }
    var editingStrikeEventLocation by remember { mutableStateOf<StrikeEvent?>(null) }
    var pendingDeleteEvent by remember { mutableStateOf<StrikeEvent?>(null) }
    var feedFilter by remember { mutableStateOf(StrikeFeedFilter.ALL) }

    val unpinnedCount = remember(allStrikeEvents) { allStrikeEvents.count { !it.hasLocation } }
    val filteredStrikeEvents = remember(allStrikeEvents, feedFilter) {
        when (feedFilter) {
            StrikeFeedFilter.ALL -> allStrikeEvents
            StrikeFeedFilter.FIRST -> allStrikeEvents.filter { it.isFirstStrike }
            StrikeFeedFilter.ROUTINE -> allStrikeEvents.filter {
                !it.isFirstStrike && !IndividualRepository.isHistoricalStrikeType(it.strikeType)
            }
            StrikeFeedFilter.HISTORICAL -> allStrikeEvents.filter {
                !it.isFirstStrike && IndividualRepository.isHistoricalStrikeType(it.strikeType)
            }
            StrikeFeedFilter.NO_LOCATION -> allStrikeEvents.filter { !it.hasLocation }
        }
    }
    val todayDateStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val yesterdayDateStr = remember {
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.let {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(it.time)
        }
    }
    val groupedStrikeEvents = remember(filteredStrikeEvents, todayDateStr, yesterdayDateStr, currentLang) {
        val labelToday = when (currentLang) {
            "ar" -> "اليوم"
            "fr" -> "Aujourd'hui"
            else -> "Today"
        }
        val labelYesterday = when (currentLang) {
            "ar" -> "أمس"
            "fr" -> "Hier"
            else -> "Yesterday"
        }
        val labelEarlier = when (currentLang) {
            "ar" -> "سابقاً"
            "fr" -> "Plus tôt"
            else -> "Earlier"
        }
        val bucketOrder = listOf(labelToday, labelYesterday, labelEarlier)
        val grouped = filteredStrikeEvents.groupBy { ev ->
            when (ev.date) {
                todayDateStr -> labelToday
                yesterdayDateStr -> labelYesterday
                else -> labelEarlier
            }
        }
        bucketOrder.mapNotNull { label ->
            val rows = grouped[label].orEmpty()
            if (rows.isEmpty()) null else label to rows
        }
    }

    val scaffoldPadding = LocalScaffoldContentPadding.current

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 16.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ==========================================
            // HERO STRIKE BUTTON (+ Back to Home strip when launched from Home)
            // ==========================================
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onNavigateBack != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.cardBackground)
                                    .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                                    .clickable {
                                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                        onNavigateBack()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("strike_back_to_home_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = if (isAr) "العودة إلى Home" else "Back to Home",
                                    tint = palette.inkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Home",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkPrimary
                                )
                            }
                            Text(
                                text = "Add Strike",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlayfairDisplay,
                                color = palette.inkPrimary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CosmicStrikeButton(
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                showStrikeTargetPicker = true
                            },
                            strikeCount = totalAllTimeStrikes,
                            subtitle = stringResource(R.string.strike_action),
                            darkTheme = isDarkTheme
                        )
                    }
                }
            }

            // ==========================================
            // RECENT STRIKES FEED (Biometric Delete Confirmation)
            // ==========================================
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = palette.sagePillText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.recent_activity),
                                fontSize = 19.sp,
                                fontFamily = PlayfairDisplay,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkPrimary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = null,
                                tint = palette.crimsonAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.swipe_to_delete_hint),
                                fontSize = 11.sp,
                                color = palette.crimsonAccent,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "(${nf.format(allStrikeEvents.size)} / ${nf.format(IndividualRepository.MAX_LITERAL_RECENT_STRIKES)})",
                                fontSize = 11.sp,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val filterOptions = listOf(
                        Triple(StrikeFeedFilter.ALL, if (isAr) "الكل (${allStrikeEvents.size})" else "All (${allStrikeEvents.size})", accentCyan),
                        Triple(StrikeFeedFilter.FIRST, if (isAr) "أولى" else "First", palette.amberAccent),
                        Triple(StrikeFeedFilter.ROUTINE, if (isAr) "روتينية" else "Routine", if (isDarkTheme) Color(0xFFD946EF) else Color(0xFFA21CAF)),
                        Triple(StrikeFeedFilter.HISTORICAL, if (isAr) "تاريخية" else "Historical", palette.verifiedEmerald),
                        Triple(StrikeFeedFilter.NO_LOCATION, if (isAr) "بدون موقع ($unpinnedCount)" else "Unpinned ($unpinnedCount)", accentCyan)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filterOptions.forEach { (option, labelText, _) ->
                            val selected = feedFilter == option
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) palette.ctaBackground else palette.cardBackground)
                                    .border(
                                        1.dp,
                                        if (selected) palette.ctaBackground else palette.cardBorder,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable { feedFilter = option }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("strike_feed_filter_${option.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = labelText,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    fontFamily = PlusJakartaSans,
                                    color = if (selected) palette.ctaContent else palette.inkSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            if (filteredStrikeEvents.isEmpty()) {
                item {
                    EditorialSectionCard(
                        palette = palette,
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        contentPadding = 18.dp
                    ) {
                        Text(
                            text = if (allStrikeEvents.isEmpty()) {
                                when (currentLang) {
                                    "ar" -> "اضغط على زر الضربة واختر الفرد لتسجيل أول ضربة تلقائياً بالتاريخ والوقت."
                                    "fr" -> "Appuyez sur Strike et choisissez un individu pour enregistrer votre premier strike."
                                    else -> "Tap the Strike button and select an individual to record your first strike."
                                }
                            } else {
                                when (currentLang) {
                                    "ar" -> "لا توجد ضربات مطابقة لهذا الفلتر."
                                    "fr" -> "Aucun strike pour ce filtre."
                                    else -> "No strikes match this filter."
                                }
                            },
                            color = palette.inkSecondary,
                            fontFamily = PlusJakartaSans,
                            fontSize = 12.5.sp
                        )
                    }
                }
            } else {
                groupedStrikeEvents.forEach { (groupLabel, groupEvents) ->
                    item(key = "header_$groupLabel") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$groupLabel (${groupEvents.size})",
                                fontSize = 11.5.sp,
                                letterSpacing = 0.8.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.sagePillText
                            )
                        }
                    }
                    items(
                        items = groupEvents,
                        key = { "recent_${it.id}" },
                        contentType = { "recent_strike_log" }
                    ) { event ->
                        SwipeableStrikeLogItem(
                            event = event,
                            onRequestDelete = { targetEvent ->
                                pendingDeleteEvent = targetEvent
                            },
                            onEditLocation = { targetEvent ->
                                editingStrikeEventLocation = targetEvent
                            },
                            darkTheme = isDarkTheme,
                            isAr = isAr
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(64.dp))
            }
        }

        // Overlay 1: 1-Step Smart Picker -> optional Location Picker or Instant Log
        if (showStrikeTargetPicker) {
            val frequentTargets = remember(allList, lastStrikeMap) {
                allList
                    .sortedWith(
                        compareByDescending<Individual> { lastStrikeMap[it.id] ?: it.updatedAt }
                            .thenByDescending { it.strikeCount }
                    )
                    .take(6)
            }
            StrikeTargetPickerDialog(
                individuals = allList,
                frequentIndividuals = frequentTargets,
                getStatus = { person -> viewModel.getStatusForIndividual(person, lastStrikeMap) },
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                onDismiss = { showStrikeTargetPicker = false },
                onConfirmStrike = { chosen, quantity, pinLocationNow ->
                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                    viewModel.selectStrikeIndividual(chosen.id)
                    showStrikeTargetPicker = false
                    if (pinLocationNow) {
                        pendingTargetPersonForLocation = chosen to quantity
                    } else {
                        HapticHelper.triggerStrikeHaptic(context, isHapticFeedbackEnabled)
                        viewModel.recordStrikesWithLocation(
                            id = chosen.id,
                            delta = quantity,
                            isFirstStrike = !chosen.hasFirstStrikeLocation && chosen.strikeCount == 0,
                            lat = null,
                            lng = null,
                            placeName = ""
                        )
                    }
                }
            )
        }

        // Overlay 1b: Prompt for Strike Location & Category right after picking person, auto-adds to map on confirm
        pendingTargetPersonForLocation?.let { (targetPerson, targetQty) ->
            val resolvedTarget = remember(targetPerson.id, allList) {
                allList.firstOrNull { it.id == targetPerson.id } ?: targetPerson
            }
            val existingForPerson = remember(resolvedTarget, allStrikeEvents) {
                MapStyleHelper.collectAllMappedPoints(
                    listOf(resolvedTarget),
                    allStrikeEvents.filter { it.individualId == resolvedTarget.id }
                )
            }
            FirstStrikeLocationPickerDialog(
                initialLat = resolvedTarget.firstStrikeLat,
                initialLng = resolvedTarget.firstStrikeLng,
                initialPlaceName = resolvedTarget.firstStrikePlaceName,
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                titleOverride = when {
                    isAr -> "موقع السترايك (${resolvedTarget.fullName})"
                    currentLang == "fr" -> "Lieu du strike (${resolvedTarget.fullName})"
                    else -> "Strike Location (${resolvedTarget.fullName})"
                },
                confirmLabelOverride = when {
                    isAr -> "تأكيد وإضافة للخريطة"
                    currentLang == "fr" -> "Confirmer & Ajouter"
                    else -> "Confirm & Add to Map"
                },
                allowCategorySelection = true,
                initialIsFirstStrike = !resolvedTarget.hasFirstStrikeLocation && resolvedTarget.strikeCount == 0,
                personName = resolvedTarget.fullName,
                existingPersonLocations = existingForPerson,
                onConfirmWithCategory = { lat, lng, placeName, isFirstStrike ->
                    HapticHelper.triggerStrikeHaptic(context, isHapticFeedbackEnabled)
                    viewModel.recordStrikesWithLocation(
                        id = resolvedTarget.id,
                        delta = targetQty,
                        isFirstStrike = isFirstStrike,
                        lat = lat,
                        lng = lng,
                        placeName = placeName
                    )
                    pendingTargetPersonForLocation = null
                },
                onConfirm = { _, _, _ -> Unit },
                onClear = { pendingTargetPersonForLocation = null },
                onDismiss = { pendingTargetPersonForLocation = null }
            )
        }

        // Overlay 1c: Pick/Edit Location & Category for any existing recent StrikeEvent
        editingStrikeEventLocation?.let { targetEvent ->
            val personFallback = remember(targetEvent.individualId, allList) {
                allList.firstOrNull { it.id == targetEvent.individualId }
            }
            val existingForEventPerson = remember(targetEvent, personFallback, allStrikeEvents) {
                MapStyleHelper.collectAllMappedPoints(
                    listOfNotNull(personFallback),
                    allStrikeEvents.filter { it.individualId == targetEvent.individualId }
                )
            }
            FirstStrikeLocationPickerDialog(
                initialLat = targetEvent.lat ?: personFallback?.firstStrikeLat,
                initialLng = targetEvent.lng ?: personFallback?.firstStrikeLng,
                initialPlaceName = targetEvent.placeName.ifBlank { personFallback?.firstStrikePlaceName.orEmpty() },
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                titleOverride = when {
                    isAr -> "تحديد موقع سترايك ${targetEvent.individualName}"
                    currentLang == "fr" -> "Lieu du strike (${targetEvent.individualName})"
                    else -> "Pin Location (${targetEvent.individualName})"
                },
                allowCategorySelection = true,
                initialIsFirstStrike = targetEvent.isFirstStrike,
                personName = targetEvent.individualName,
                existingPersonLocations = existingForEventPerson,
                onConfirmWithCategory = { lat, lng, placeName, isFirstStrike ->
                    viewModel.updateStrikeEventLocation(
                        eventId = targetEvent.id,
                        lat = lat,
                        lng = lng,
                        placeName = placeName,
                        isFirstStrike = isFirstStrike
                    )
                    editingStrikeEventLocation = null
                },
                onConfirm = { _, _, _ -> Unit },
                onClear = {
                    viewModel.updateStrikeEventLocation(
                        eventId = targetEvent.id,
                        lat = null,
                        lng = null,
                        placeName = "",
                        isFirstStrike = targetEvent.isFirstStrike
                    )
                    editingStrikeEventLocation = null
                },
                onDismiss = { editingStrikeEventLocation = null }
            )
        }

        // Overlay 2: Biometric (Fingerprint) Confirmation to Delete a Recent Strike
        pendingDeleteEvent?.let { targetEvent ->
            BiometricDeleteStrikeDialog(
                event = targetEvent,
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                onDismiss = { pendingDeleteEvent = null },
                onConfirmDelete = { confirmedEvent ->
                    viewModel.deleteStrikeEvent(confirmedEvent)
                    pendingDeleteEvent = null
                },
                onAuthenticateDelete = onAuthenticateDelete
            )
        }
    }
}

