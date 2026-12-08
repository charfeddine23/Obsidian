package com.example.ui.screens

import android.view.ViewGroup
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
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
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
import com.example.ui.components.liquidGlassSurface
import com.example.ui.map.MapStyleHelper
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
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
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentRose = if (isDarkTheme) NeonRose else DayRose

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
            StrikeFeedFilter.ROUTINE -> allStrikeEvents.filter { !it.isFirstStrike }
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
                        val strikeAccent = if (isDarkTheme) NeonAmber else DayOrange
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val useCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .then(
                                        if (useCustomGlass) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = strikeAccent,
                                                isDarkTheme = isDarkTheme,
                                                isButton = true,
                                                cornerRadiusOverrideDp = 14.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (isDarkTheme) Color(0x281E293B) else Color(0xE8FFFFFF))
                                                .border(1.dp, strikeAccent.copy(alpha = 0.50f), RoundedCornerShape(14.dp))
                                        }
                                    )
                                    .clickable {
                                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                        onNavigateBack()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("strike_back_to_home_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = if (isAr) "العودة إلى Home" else "Back to Home",
                                    tint = strikeAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Home",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = strikeAccent
                                )
                            }
                            Text(
                                text = "Add Strike",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = PlusJakartaSans,
                                color = MaterialTheme.colorScheme.onSurface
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
                                tint = accentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.recent_activity),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = null,
                                tint = accentRose.copy(alpha = 0.9f),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.swipe_to_delete_hint),
                                fontSize = 11.sp,
                                color = accentRose.copy(alpha = 0.9f),
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "(${nf.format(allStrikeEvents.size)} / ${nf.format(IndividualRepository.MAX_LITERAL_RECENT_STRIKES)})",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Chronological Feed Quick Filter Strip
                    val filterOptions = listOf(
                        Triple(StrikeFeedFilter.ALL, if (isAr) "الكل (${allStrikeEvents.size})" else "All (${allStrikeEvents.size})", accentCyan),
                        Triple(StrikeFeedFilter.FIRST, if (isAr) "أولى" else "First", if (isDarkTheme) NeonAmber else DayOrange),
                        Triple(StrikeFeedFilter.ROUTINE, if (isAr) "روتينية" else "Routine", if (isDarkTheme) Color(0xFFD946EF) else Color(0xFFA21CAF)),
                        Triple(StrikeFeedFilter.NO_LOCATION, if (isAr) "بدون موقع ($unpinnedCount)" else "Unpinned ($unpinnedCount)", if (isDarkTheme) NeonEmerald else DayEmerald)
                    )
                    val useCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filterOptions.forEach { (option, labelText, pillAccent) ->
                            val selected = feedFilter == option
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .then(
                                        if (useCustomGlass) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = pillAccent,
                                                isDarkTheme = isDarkTheme,
                                                selected = selected,
                                                isButton = true,
                                                cornerRadiusOverrideDp = 10.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (selected) pillAccent.copy(alpha = if (isDarkTheme) 0.22f else 0.15f)
                                                    else if (isDarkTheme) Color(0x1E1E293B) else Color(0xFFF1F5F9)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (selected) pillAccent else pillAccent.copy(alpha = 0.30f),
                                                    RoundedCornerShape(10.dp)
                                                )
                                        }
                                    )
                                    .clickable { feedFilter = option }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("strike_feed_filter_${option.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = labelText,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (selected) pillAccent else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        darkTheme = isDarkTheme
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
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
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = PlusJakartaSans,
                                color = accentCyan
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
            Dialog(
                onDismissRequest = { pendingTargetPersonForLocation = null },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = true
                )
            ) {
                val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
                SideEffect {
                    dialogWindow?.setLayout(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    dialogWindow?.setBackgroundDrawableResource(android.R.color.transparent)
                }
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
        }

        // Overlay 1c: Pick/Edit Location & Category for any existing recent StrikeEvent
        editingStrikeEventLocation?.let { targetEvent ->
            val personFallback = remember(targetEvent.individualId, allList) {
                allList.firstOrNull { it.id == targetEvent.individualId }
            }
            Dialog(
                onDismissRequest = { editingStrikeEventLocation = null },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = true
                )
            ) {
                val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
                SideEffect {
                    dialogWindow?.setLayout(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    dialogWindow?.setBackgroundDrawableResource(android.R.color.transparent)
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

@Composable
private fun StrikeTargetPickerDialog(
    individuals: List<Individual>,
    frequentIndividuals: List<Individual>,
    getStatus: (Individual) -> StrikerStatus,
    currentLang: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onConfirmStrike: (chosen: Individual, quantity: Int, pinLocationNow: Boolean) -> Unit
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentViolet = if (isDarkTheme) NeonViolet else DayPurple
    val accentAmber = if (isDarkTheme) NeonAmber else DayOrange
    val panelBg = if (isDarkTheme) Color(0xF80B1324) else Color(0xFFF8FAFC)

    var selectedId by remember { mutableStateOf<Long?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf(1) }
    var pinLocationNow by remember { mutableStateOf(true) }

    val filteredIndividuals = remember(individuals, searchQuery) {
        if (searchQuery.isBlank()) individuals
        else SmartSearchMatcher.filterAndRank(individuals, searchQuery).map { it.individual }
    }
    val selectedCandidate = remember(selectedId, individuals) {
        individuals.firstOrNull { it.id == selectedId }
    }

    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDarkTheme) 0.62f else 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        val useCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .pointerInput(Unit) { detectTapGestures { } }
                .then(
                    if (useCustomGlass) {
                        Modifier.liquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            accentColor = accentCyan,
                            secondaryColor = accentViolet,
                            isDarkTheme = isDarkTheme,
                            cornerRadiusOverrideDp = 24.dp
                        )
                    } else {
                        Modifier
                            .shadow(22.dp, RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                            .background(panelBg)
                            .border(
                                1.25.dp,
                                Brush.linearGradient(listOf(accentCyan, accentViolet)),
                                RoundedCornerShape(24.dp)
                            )
                    }
                )
                .padding(18.dp)
                .testTag("strike_target_picker_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accentCyan.copy(alpha = 0.18f))
                            .border(1.dp, accentCyan.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = accentCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isAr -> "اختر الفرد لتسجيل سترايك"
                                isFr -> "Sélectionner l'individu"
                                else -> "Select Individual for Strike"
                            },
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                isAr -> "اختر الهدف والكمية ثم أكّد"
                                isFr -> "Choisissez la cible et la quantité"
                                else -> "Pick target, quantity, and confirm"
                            },
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (frequentIndividuals.isNotEmpty()) {
                    Text(
                        text = when {
                            isAr -> "الأكثر تكراراً مؤخراً"
                            isFr -> "Récents & fréquents"
                            else -> "Recent / Frequent"
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentAmber
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        lazyRowItems(frequentIndividuals, key = { "freq_${it.id}" }) { person ->
                            val isFreqSelected = selectedId == person.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .then(
                                        if (useCustomGlass) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = accentCyan,
                                                isDarkTheme = isDarkTheme,
                                                selected = isFreqSelected,
                                                isButton = true,
                                                isInnerPanel = true,
                                                cornerRadiusOverrideDp = 10.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isFreqSelected) accentCyan.copy(alpha = 0.24f)
                                                    else if (isDarkTheme) Color(0x1E1E293B) else Color(0xFFE2E8F0)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isFreqSelected) accentCyan else accentCyan.copy(alpha = 0.35f),
                                                    RoundedCornerShape(10.dp)
                                                )
                                        }
                                    )
                                    .clickable { selectedId = person.id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${person.fullName} (${person.strikeCount})",
                                    fontSize = 11.sp,
                                    fontWeight = if (isFreqSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (isFreqSelected) accentCyan else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (individuals.size > 3) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = accentCyan, modifier = Modifier.size(18.dp))
                        },
                        placeholder = {
                            Text(
                                text = when {
                                    isAr -> "بحث سريع بالاسم…"
                                    isFr -> "Recherche rapide…"
                                    else -> "Quick search…"
                                },
                                fontSize = 12.sp
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .testTag("strike_picker_search_input")
                    )
                }

                if (individuals.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (useCustomGlass) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = accentCyan,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 16.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isDarkTheme) Color(0x181E293B) else Color(0xFFE2E8F0).copy(alpha = 0.5f)
                                        )
                                }
                            )
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                isAr -> "لا يوجد أفراد مسجلون حالياً. أضف فرداً من صفحة السجلات أولاً."
                                isFr -> "Aucun individu enregistré. Ajoutez-en un d'abord."
                                else -> "No individuals registered yet. Add one in Records first."
                            },
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .testTag("strike_target_picker_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredIndividuals, key = { "pick_${it.id}" }) { person ->
                            val isSelected = selectedId == person.id
                            val status = getStatus(person)
                            val rowBg = if (isSelected) {
                                accentCyan.copy(alpha = if (isDarkTheme) 0.22f else 0.14f)
                            } else if (isDarkTheme) {
                                Color(0x1E1E293B)
                            } else {
                                Color.White
                            }
                            val rowBorder = if (isSelected) {
                                accentCyan
                            } else if (isDarkTheme) {
                                Color(0x3038BDF8)
                            } else {
                                Color(0xFFDCE4EE)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .then(
                                        if (useCustomGlass) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = accentCyan,
                                                isDarkTheme = isDarkTheme,
                                                selected = isSelected,
                                                isInnerPanel = true,
                                                cornerRadiusOverrideDp = 14.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(rowBg)
                                                .border(if (isSelected) 1.5.dp else 1.dp, rowBorder, RoundedCornerShape(14.dp))
                                        }
                                    )
                                    .clickable { selectedId = person.id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("strike_picker_item_${person.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassTypeBadge(type = person.type, darkTheme = isDarkTheme)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = person.fullName,
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = if (isSelected) accentCyan else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StrikerStatusBadge(status = status, darkTheme = isDarkTheme)
                                    }
                                    Text(
                                        text = when {
                                            isAr -> "${person.strikeCount} ضربة • تعزيز ${person.boost}"
                                            isFr -> "${person.strikeCount} strikes • BOOST ${person.boost}"
                                            else -> "${person.strikeCount} strikes • BOOST ${person.boost}"
                                        },
                                        fontSize = 11.5.sp,
                                        color = if (isSelected) accentAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = if (isSelected) {
                                        Icons.Default.CheckCircle
                                    } else {
                                        Icons.Default.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = if (isSelected) accentCyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quantity Stepper + Optional Pin-Location Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (useCustomGlass) {
                                Modifier.liquidGlassSurface(
                                    accentColor = accentCyan,
                                    isDarkTheme = isDarkTheme,
                                    isInnerPanel = true,
                                    cornerRadiusOverrideDp = 14.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isDarkTheme) Color(0x1C1E293B) else Color(0xFFEFF6FF))
                                    .border(0.9.dp, accentCyan.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = when {
                                isAr -> "الكمية"
                                isFr -> "Qté"
                                else -> "Qty"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = { if (quantity > 1) quantity -= 1 },
                            enabled = quantity > 1,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(accentCyan.copy(alpha = if (quantity > 1) 0.14f else 0.06f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(imageVector = Icons.Default.Remove, contentDescription = "-", tint = accentCyan, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = "${quantity}×",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PlusJakartaSans,
                            color = accentAmber
                        )
                        IconButton(
                            onClick = { if (quantity < 20) quantity += 1 },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(accentCyan.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = "+", tint = accentCyan, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when {
                                isAr -> "تحديد الموقع"
                                isFr -> "Localiser"
                                else -> "Pin Map"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (pinLocationNow) accentCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(
                            checked = pinLocationNow,
                            onCheckedChange = { pinLocationNow = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = accentCyan
                            ),
                            modifier = Modifier.testTag("strike_picker_pin_location_switch")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassOutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_cancel_strike_target"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accentCyan.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = when {
                                isAr -> "إلغاء"
                                isFr -> "Annuler"
                                else -> "Cancel"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    GlassButton(
                        onClick = {
                            selectedCandidate?.let { onConfirmStrike(it, quantity, pinLocationNow) }
                        },
                        enabled = selectedCandidate != null,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("btn_confirm_strike_target"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentCyan,
                            contentColor = if (isDarkTheme) Color(0xFF021B26) else Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (quantity > 1) {
                                when {
                                    isAr -> "تأكيد +$quantity"
                                    isFr -> "Confirmer +$quantity"
                                    else -> "Confirm +$quantity"
                                }
                            } else {
                                when {
                                    isAr -> "تأكيد السترايك"
                                    isFr -> "Confirmer"
                                    else -> "Confirm Strike"
                                }
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BiometricDeleteStrikeDialog(
    event: StrikeEvent,
    currentLang: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: (StrikeEvent) -> Unit,
    onAuthenticateDelete: ((
        title: String,
        subtitle: String,
        cancelText: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onCancel: () -> Unit
    ) -> Unit)? = null
) {
    val context = LocalContext.current
    val hostActivity = rememberFragmentActivity()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentRose = if (isDarkTheme) NeonRose else DayRose
    val accentAmber = if (isDarkTheme) NeonAmber else DayOrange
    val panelBg = if (isDarkTheme) Color(0xF80B1324) else Color(0xFFF8FAFC)

    var biometricAvailability by remember {
        mutableStateOf(FingerprintAuthHelper.checkAvailability(hostActivity ?: context))
    }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

    val promptTitle = when {
        isAr -> "تأكيد حذف السترايك"
        isFr -> "Confirmer la suppression"
        else -> "Confirm Strike Deletion"
    }
    val promptSubtitle = when {
        isAr -> "تحقق بالبصمة لحذف ضربة ${event.individualName} (${event.date})"
        isFr -> "Authentifiez-vous pour supprimer (${event.individualName})"
        else -> "Verify fingerprint to delete ${event.individualName}'s strike (${event.date})"
    }
    val cancelLabel = when {
        isAr -> "إلغاء"
        isFr -> "Annuler"
        else -> "Cancel"
    }
    val notEnrolledMessage = when {
        isAr -> "لم يتم تسجيل بصمة أو قفل شاشة على الجهاز. فعّل البصمة من الإعدادات لإتمام الحذف."
        isFr -> "Aucune empreinte enregistrée sur cet appareil. Activez la biométrie dans les paramètres."
        else -> "No fingerprint or screen lock enrolled. Enable biometrics in device settings to delete."
    }
    val unavailableMessage = when {
        isAr -> "مستشعر البصمة غير متاح على هذا الجهاز."
        isFr -> "Authentification biométrique indisponible sur cet appareil."
        else -> "Biometric authentication is unavailable on this device."
    }

    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDarkTheme) 0.62f else 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        val useCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
        Box(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 430.dp)
                .pointerInput(Unit) { detectTapGestures { } }
                .then(
                    if (useCustomGlass) {
                        Modifier.liquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            accentColor = accentRose,
                            secondaryColor = accentCyan,
                            isDarkTheme = isDarkTheme,
                            cornerRadiusOverrideDp = 24.dp
                        )
                    } else {
                        Modifier
                            .shadow(22.dp, RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                            .background(panelBg)
                            .border(
                                1.25.dp,
                                Brush.linearGradient(listOf(accentRose, accentCyan)),
                                RoundedCornerShape(24.dp)
                            )
                    }
                )
                .padding(20.dp)
                .testTag("delete_strike_biometric_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .then(
                                if (useCustomGlass) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = accentRose,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 12.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accentRose.copy(alpha = 0.16f))
                                        .border(1.dp, accentRose.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            tint = accentRose,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = when {
                                isAr -> "تأكيد الحذف بالبصمة"
                                isFr -> "Suppression par empreinte"
                                else -> "Fingerprint Delete Confirmation"
                            },
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${event.individualName} • +${event.count} (${event.date})",
                            fontSize = 12.sp,
                            color = accentAmber,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = when {
                        isAr -> "لحماية السجل، يتطلب حذف هذا السترايك التحقق ببصمة الإصبع أو قفل الأمان."
                        isFr -> "Pour protéger l'historique, la suppression requiert une vérification par empreinte."
                        else -> "To protect your strike history, deleting this record requires fingerprint verification."
                    },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.sp
                )

                val currentAuthError = authErrorMessage
                if (!currentAuthError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("biometric_delete_error_msg")
                            .then(
                                if (useCustomGlass) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = accentRose,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 10.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accentRose.copy(alpha = 0.14f))
                                        .border(1.dp, accentRose.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                }
                            )
                            .padding(10.dp)
                    ) {
                        Text(
                            text = currentAuthError,
                            fontSize = 12.sp,
                            color = accentRose,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (onAuthenticateDelete == null && biometricAvailability == BiometricAvailability.NONE_ENROLLED) {
                    Spacer(modifier = Modifier.height(10.dp))
                    GlassOutlinedButton(
                        onClick = { FingerprintAuthHelper.openSecuritySettings(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("biometric_delete_open_settings"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accentCyan.copy(alpha = 0.55f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = accentCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isAr -> "فتح إعدادات البصمة"
                                isFr -> "Paramètres biométriques"
                                else -> "Open Biometric Settings"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassOutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_cancel_delete_strike"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accentCyan.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = cancelLabel,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    GlassButton(
                        onClick = {
                            authErrorMessage = null
                            if (onAuthenticateDelete != null) {
                                onAuthenticateDelete(
                                    promptTitle,
                                    promptSubtitle,
                                    cancelLabel,
                                    { onConfirmDelete(event) },
                                    { err -> authErrorMessage = err.ifBlank { unavailableMessage } },
                                    { /* User dismissed prompt */ }
                                )
                            } else {
                                val checkContext = hostActivity ?: context
                                val latest = FingerprintAuthHelper.checkAvailability(checkContext)
                                biometricAvailability = latest
                                when (latest) {
                                    BiometricAvailability.AVAILABLE -> {
                                        if (hostActivity != null) {
                                            FingerprintAuthHelper.showFingerprintPrompt(
                                                activity = hostActivity,
                                                title = promptTitle,
                                                subtitle = promptSubtitle,
                                                cancelButtonText = cancelLabel,
                                                onSuccess = { onConfirmDelete(event) },
                                                onError = { err ->
                                                    authErrorMessage = err.ifBlank { unavailableMessage }
                                                },
                                                onCancel = {
                                                    // Keep dialog open without deleting
                                                }
                                            )
                                        } else {
                                            authErrorMessage = unavailableMessage
                                        }
                                    }
                                    BiometricAvailability.NONE_ENROLLED -> {
                                        authErrorMessage = notEnrolledMessage
                                    }
                                    BiometricAvailability.UNAVAILABLE -> {
                                        authErrorMessage = unavailableMessage
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("btn_verify_fingerprint_delete"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentRose,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isAr -> "تحقق واحذف"
                                isFr -> "Vérifier & Supprimer"
                                else -> "Verify & Delete"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StrikeLogItem(
    event: StrikeEvent,
    onDeleteClick: (() -> Unit)? = null,
    onEditLocation: (() -> Unit)? = null,
    darkTheme: Boolean = LocalAppDarkTheme.current,
    isAr: Boolean = true,
    forceOpaque: Boolean = false
) {
    val useCustomGlass = !forceOpaque && LocalLiquidGlassConfig.current.customGlassEnabled
    val firstAmber = if (darkTheme) NeonAmber else DayOrange
    val cardBg = if (darkTheme) Color(0xFF0D1527) else Color(0xFFFFFFFF)
    val cardBorder = if (event.isFirstStrike) {
        if (forceOpaque) lerp(cardBg, firstAmber, 0.55f) else firstAmber.copy(alpha = 0.42f)
    } else if (darkTheme) {
        if (forceOpaque) Color(0xFF1F3656) else Color(0x3538BDF8)
    } else {
        if (forceOpaque) Color(0xFFBAE6FD) else Color(0x5500B4D8)
    }
    val routineMagenta = Color(0xFFD946EF)
    val boltBg = if (event.isFirstStrike) {
        if (forceOpaque) lerp(cardBg, firstAmber, 0.22f) else firstAmber.copy(alpha = 0.2f)
    } else if (darkTheme) {
        if (forceOpaque) lerp(cardBg, routineMagenta, 0.18f) else routineMagenta.copy(alpha = 0.16f)
    } else {
        if (forceOpaque) lerp(cardBg, DayPurple, 0.14f) else Color(0x208B5CF6)
    }
    val boltColor = if (event.isFirstStrike) firstAmber else if (darkTheme) routineMagenta else DayPurple
    val yearColor = if (darkTheme) NeonAmber else DayOrange
    val countColor = if (darkTheme) NeonEmerald else DayEmerald
    val countBg = if (forceOpaque) {
        lerp(cardBg, countColor, 0.20f)
    } else if (darkTheme) {
        NeonEmerald.copy(alpha = 0.2f)
    } else {
        Color(0x2010B981)
    }
    val locCyan = if (darkTheme) NeonCyan else DayCyan

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (useCustomGlass) {
                    Modifier.liquidGlassSurface(
                        accentColor = boltColor,
                        isDarkTheme = darkTheme,
                        cornerRadiusOverrideDp = 14.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg)
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                }
            )
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 6.dp)
            .testTag("recent_strike_item_${event.id}")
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
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(boltBg)
                        .border(1.dp, boltColor.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = boltColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = event.individualName,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(boltColor.copy(alpha = 0.16f))
                                .border(0.8.dp, boltColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (event.isFirstStrike) {
                                    "First"
                                } else if (isAr) {
                                    "روتيني"
                                } else {
                                    "Routine"
                                },
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = boltColor,
                                maxLines = 1
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${event.date} • ${event.time}",
                            fontSize = 10.sp,
                            fontFamily = PlusJakartaSans,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "[${event.year}]",
                            fontSize = 10.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            color = yearColor
                        )
                    }
                    if (onEditLocation != null || event.hasLocation) {
                        val locLabel = if (event.hasLocation) {
                            event.placeName.ifBlank {
                                String.format(Locale.US, "%.4f, %.4f", event.lat, event.lng)
                            }
                        } else if (isAr) {
                            "تحديد الموقع"
                        } else {
                            "Pin Location"
                        }
                        Box(
                            modifier = Modifier
                                .then(
                                    if (onEditLocation != null) {
                                        Modifier
                                            .heightIn(min = 48.dp)
                                            .minimumInteractiveComponentSize()
                                            .clickable(onClick = onEditLocation)
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("strike_event_loc_btn_${event.id}"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (event.hasLocation) locCyan.copy(alpha = 0.13f) else Color.Transparent
                                    )
                                    .border(
                                        0.8.dp,
                                        (if (event.hasLocation) locCyan else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.4f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = if (event.hasLocation) Icons.Default.LocationOn else Icons.Default.AddLocationAlt,
                                    contentDescription = null,
                                    tint = if (event.hasLocation) boltColor else locCyan,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = locLabel,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (event.hasLocation) MaterialTheme.colorScheme.onSurface else locCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(countBg)
                        .border(1.dp, countColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "+${event.count}",
                        fontSize = 13.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Black,
                        color = countColor
                    )
                }

                if (onDeleteClick != null) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_strike_btn_${event.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.delete),
                            tint = if (darkTheme) NeonRose.copy(alpha = 0.85f) else DayRose,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableStrikeLogItem(
    event: StrikeEvent,
    onRequestDelete: (StrikeEvent) -> Unit,
    onEditLocation: ((StrikeEvent) -> Unit)? = null,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = LocalAppDarkTheme.current,
    isAr: Boolean = true,
    forceOpaque: Boolean = false
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { dismissValue ->
            if (dismissValue == SwipeToDismissBoxValue.EndToStart || dismissValue == SwipeToDismissBoxValue.StartToEnd) {
                // Keep card settled until biometric fingerprint confirmation succeeds
                onRequestDelete(event)
                false
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)),
        backgroundContent = {
            val direction = dismissState.dismissDirection
            if (direction == SwipeToDismissBoxValue.StartToEnd || direction == SwipeToDismissBoxValue.EndToStart) {
                val alignment = if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFDC2626))
                        .padding(horizontal = 20.dp),
                    contentAlignment = alignment
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = stringResource(R.string.delete),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.delete),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    ) {
        StrikeLogItem(
            event = event,
            onDeleteClick = { onRequestDelete(event) },
            onEditLocation = onEditLocation?.let { cb -> { cb(event) } },
            darkTheme = darkTheme,
            isAr = isAr,
            forceOpaque = forceOpaque
        )
    }
}
