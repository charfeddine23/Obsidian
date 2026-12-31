package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.data.flame.FlameManager
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.local.AppDatabase
import com.example.data.local.YearlyPersonAggregate
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.data.remote.FirestoreCloudRepository
import com.example.data.repository.IndividualRepository
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.XpCalculationEngine
import com.example.ui.components.StrikerStatus
import com.example.ui.map.isRobolectricRuntime
import com.example.util.SmartSearchMatcher
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SortOrder {
    NAME_ASC,
    STRIKES_DESC,
    BOOST_DESC,
    SIZE_DESC,
    SCORE_DESC, // BOOST * strikes
    STATUS_ASC  // ACTIVE -> STAND_BY -> RETIRED
}

enum class RecordStatusFilter {
    ALL,
    ACTIVE,
    DORMANT,
    UNPINNED
}

data class YearlyStrikeStat(
    val year: Int,
    val totalStrikes: Int,
    val eventCount: Int,
    val topIndividualName: String,
    val topIndividualStrikes: Int,
    val percentageOfAllTime: Float
)

sealed class UiEvent {
    data class ShowMessage(val message: String) : UiEvent()
    data class ShowUndoSnackbar(
        val message: String,
        val actionLabel: String,
        val strikeEvent: StrikeEvent
    ) : UiEvent()
}

internal fun normalizeNumericInputImpl(raw: String): String {
    if (raw.isEmpty()) return ""
    val sb = StringBuilder(raw.length)
    for (ch in raw.trim()) {
        when (ch) {
            in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
            in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
            '٫', '،', ',' -> sb.append('.')
            '−', '–' -> sb.append('-')
            else -> if (!ch.isWhitespace()) sb.append(ch)
        }
    }
    return sb.toString()
}

internal fun provideIndividualViewModelFactory(application: Application): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = AppDatabase.getDatabase(application)
            val repository = IndividualRepository(
                dao = db.individualDao(),
                strikeEventDao = db.strikeEventDao(),
                runInTransaction = { block -> db.withTransaction { block() } }
            )
            val cloudRepository = FirestoreCloudRepository(application.applicationContext)
            return IndividualViewModel(application, repository, cloudRepository) as T
        }
    }

internal fun IndividualViewModel.computeYearlyStrikeStats(
    rows: List<YearlyPersonAggregate>,
    allTimeRaw: Int
): List<YearlyStrikeStat> {
    if (rows.isEmpty()) return emptyList()
    val allTimeTotal = maxOf(allTimeRaw, rows.sumOf { it.totalStrikes }).coerceAtLeast(1)

    return rows.groupBy { it.year }.map { (year, yearRows) ->
        val yearTotal = yearRows.sumOf { it.totalStrikes }
        val eventTotal = yearRows.sumOf { it.eventCount }
        val topPerson = yearRows.maxByOrNull { it.totalStrikes }

        YearlyStrikeStat(
            year = year,
            totalStrikes = yearTotal,
            eventCount = eventTotal,
            topIndividualName = topPerson?.individualName ?: "—",
            topIndividualStrikes = topPerson?.totalStrikes ?: 0,
            percentageOfAllTime = (yearTotal.toFloat() / allTimeTotal.toFloat()).coerceIn(0f, 1f)
        )
    }.sortedByDescending { it.year }
}

internal fun IndividualViewModel.filterAndSortIndividuals(
    list: List<Individual>,
    query: String,
    filter: String,
    statusFilterVal: RecordStatusFilter,
    sort: SortOrder,
    lastMap: Map<Long, Long>
): List<Individual> {
    val typeAndStatusFiltered = list.filter { item ->
        val typeOk = filter == "ALL" || item.type.equals(filter, ignoreCase = true)
        if (!typeOk) return@filter false
        when (statusFilterVal) {
            RecordStatusFilter.ALL -> true
            RecordStatusFilter.ACTIVE -> getStatusForIndividual(item, lastMap) == StrikerStatus.ACTIVE
            RecordStatusFilter.DORMANT -> getStatusForIndividual(item, lastMap) != StrikerStatus.ACTIVE
            RecordStatusFilter.UNPINNED -> !item.hasFirstStrikeLocation
        }
    }
    return if (query.isBlank()) {
        when (sort) {
            SortOrder.NAME_ASC -> typeAndStatusFiltered.sortedBy { it.fullName.lowercase() }
            SortOrder.STRIKES_DESC -> typeAndStatusFiltered.sortedByDescending { it.strikeCount }
            SortOrder.BOOST_DESC -> typeAndStatusFiltered.sortedByDescending { it.boost }
            SortOrder.SIZE_DESC -> typeAndStatusFiltered.sortedByDescending { it.size }
            SortOrder.SCORE_DESC -> typeAndStatusFiltered.sortedByDescending { it.totalScore }
            SortOrder.STATUS_ASC -> typeAndStatusFiltered.sortedWith(
                compareBy<Individual> { getStatusForIndividual(it, lastMap).ordinal }
                    .thenByDescending { it.totalScore }
                    .thenBy { it.fullName.lowercase() }
            )
        }
    } else {
        SmartSearchMatcher.filterAndRank(typeAndStatusFiltered, query).map { it.individual }
    }
}

internal fun IndividualViewModel.mapLatestStrikeDates(
    rows: List<com.example.data.local.IndividualLatestDateTuple>
): Map<Long, Long> {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return rows.associate { tuple ->
        val ts = tuple.latestDate?.let { dateStr ->
            try {
                dateFormat.parse(dateStr)?.time
            } catch (e: Exception) {
                Log.w("IndividualViewModel", "Invalid latest strike date format (${e.javaClass.simpleName})")
                null
            }
        } ?: 0L
        tuple.individualId to ts
    }
}

internal fun IndividualViewModel.initManagersAndObservers(application: Application) {
    registerConnectivityObserver(application)
    if (!_isNetworkOnline.value && !isRobolectricRuntime()) {
        enterOfflineBlankState()
    } else {
        runCatching { FlameManager.init(application) }
            .onFailure { Log.e("IndividualViewModel", "FlameManager.init failed", it) }
        runCatching { ProfileManager.init(application) }
            .onFailure { Log.e("IndividualViewModel", "ProfileManager.init failed", it) }
        runCatching { RoadmapManager.init(application) }
            .onFailure { Log.e("IndividualViewModel", "RoadmapManager.init failed", it) }
        runCatching { XpCalculationEngine.init(application) }
            .onFailure { Log.e("IndividualViewModel", "XpCalculationEngine.init failed", it) }
        runCatching { KnowledgeGraphManager.ensureInitialized(application) }
            .onFailure { Log.e("IndividualViewModel", "KnowledgeGraphManager.ensureInitialized failed", it) }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    if (!_isNetworkOnline.value || isOfflineBlanked) return@withContext
                    // App default state is strictly empty (no pre-seeded individuals or strikes)
                    repository.normalizeBatchStrikeEventsToLiteral()
                    val latestStrikeDate = repository.getLatestStrikeDate()
                    FlameManager.evaluateDailyInactivity(application, latestStrikeDate)
                    syncTelemetryWithEngineImpl(
                        recalculateExactIfDated = false,
                        triggerReasonAr = "مزامنة السجلات عند التشغيل",
                        triggerReasonEn = "Startup telemetry scan"
                    )
                } catch (t: Throwable) {
                    Log.e("IndividualViewModel", "Startup initialization sync failed", t)
                }
            }
        }
    }
    viewModelScope.launch {
        merge(
            ProfileManager.userName.drop(1),
            ProfileManager.equippedAvatar.drop(1),
            ProfileManager.useGoogleAccountPhoto.drop(1),
            ProfileManager.googlePhotoUrl.drop(1),
            ProfileManager.equippedTitle.drop(1),
            ProfileManager.equippedFrameTitle.drop(1),
            ProfileManager.unlockedAvatarIds.drop(1),
            ProfileManager.unlockedTitleIds.drop(1),
            ProfileManager.titleRegrindTargets.drop(1),
            ProfileManager.specialTitleStrikerNames.drop(1),
            ProfileManager.pulseElixirCount.drop(1),
            ProfileManager.shadowSerumCount.drop(1),
            ProfileManager.gabrielDropletCount.drop(1),
            ProfileManager.cryoInfusionCount.drop(1),
            ProfileManager.eternalRebirthCount.drop(1),
            ProfileManager.pulseElixirUsesLeft.drop(1),
            ProfileManager.shadowSerumExpiresAt.drop(1),
            ProfileManager.gabrielDropletExpiresAt.drop(1),
            ProfileManager.hasCryoBuffArmed.drop(1),
            ProfileManager.hasRebirthImmunity.drop(1),
            ProfileManager.woodenKeysCount.drop(1),
            ProfileManager.bronzeKeysCount.drop(1),
            ProfileManager.silverKeysCount.drop(1)
        ).collect {
            scheduleSubsystemsCloudSync()
        }
    }
    IndividualViewModel.SUBSYSTEM_PREFS_NAMES.forEach { prefsName ->
        runCatching {
            val prefs = application.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            prefs.registerOnSharedPreferenceChangeListener(subsystemPrefsChangeListener)
            observedSubsystemPrefs.add(prefs)
        }
    }
}

internal suspend fun IndividualViewModel.syncTelemetryWithEngineImpl(
    recalculateExactIfDated: Boolean = false,
    triggerPersonName: String? = null,
    triggerReasonAr: String = "",
    triggerReasonEn: String = ""
) {
    val appCtx = getApplication<Application>()
    val trackingStartDate = FlameManager.getStreakStartDate(appCtx)
    val flameLogsList = FlameManager.flameLogs.value
    val strikeEventsList = repository.getAllStrikeEventsList()
    val individualsList = repository.getAllIndividualsList()
    if (!trackingStartDate.isNullOrBlank()) {
        val cfg = FlameManager.getSavedRecalculationConfig(appCtx)
        val endDate = FlameManager.getStreakEndDate(appCtx)
        XpCalculationEngine.syncRetroactiveTelemetry(
            context = appCtx,
            trackingStartDate = trackingStartDate,
            flameLogs = flameLogsList,
            strikeEvents = strikeEventsList,
            individuals = individualsList,
            recalculateExact = recalculateExactIfDated,
            trackingEndDate = endDate,
            strikesStartDate = cfg.strikesRange?.takeIf { it.isCustom }?.startDate ?: trackingStartDate,
            strikesEndDate = cfg.strikesRange?.takeIf { it.isCustom }?.endDate ?: endDate,
            girlStartDate = cfg.girlRange?.takeIf { it.isCustom }?.startDate ?: trackingStartDate,
            girlEndDate = cfg.girlRange?.takeIf { it.isCustom }?.endDate ?: endDate,
            deflameStartDate = cfg.deflameRange?.takeIf { it.isCustom }?.startDate ?: trackingStartDate,
            deflameEndDate = cfg.deflameRange?.takeIf { it.isCustom }?.endDate ?: endDate,
            includeAllHistoricalStrikes = (cfg.strikesRange?.isCustom != true),
            includeAllIndividuals = true,
            triggerPersonName = triggerPersonName,
            triggerReasonAr = triggerReasonAr,
            triggerReasonEn = triggerReasonEn
        )
    } else {
        XpCalculationEngine.syncAllTimeTelemetry(
            context = appCtx,
            flameLogs = flameLogsList,
            strikeEvents = strikeEventsList,
            individuals = individualsList,
            triggerPersonName = triggerPersonName,
            triggerReasonAr = triggerReasonAr,
            triggerReasonEn = triggerReasonEn
        )
    }
    evaluateMapAndStrikeSpecialFramesImpl(
        individualsInput = individualsList,
        strikeEventsInput = strikeEventsList
    )
}

private fun parseStrikeHourOfDay(timeStr: String): Int? {
    val parts = timeStr.trim().split(":")
    val hour = parts.firstOrNull()?.toIntOrNull() ?: return null
    return hour.takeIf { it in 0..23 }
}

internal suspend fun IndividualViewModel.evaluateMapAndStrikeSpecialFramesImpl(
    individualsInput: List<Individual>? = null,
    strikeEventsInput: List<StrikeEvent>? = null
) {
    val appCtx = getApplication<Application>()
    val allIndividuals = individualsInput ?: repository.getAllIndividualsList()
    val allEvents = strikeEventsInput ?: repository.getAllStrikeEventsList()

    // 1. Zone Overlord (#106): >= 3 distinct regions OR >= 5 locations linked into a single region
    val regionGroups = allEvents
        .filter { it.hasLocation && it.regionName.trim().isNotBlank() }
        .groupBy { it.regionName.trim().lowercase(Locale.US) }
    if (regionGroups.size >= 3 || regionGroups.values.any { it.size >= 5 }) {
        ProfileManager.unlockChallengeTitle(appCtx, ProfileMasterInventory.TITLE_ID_ZONE_OVERLORD)
    }

    // 2. First Strike Apex (#111): >= 5 distinct First Strike locations pinned
    val firstStrikeIndividuals = allIndividuals
        .filter { it.hasFirstStrikeLocation }
        .map { "ind:${it.id}" }
        .toSet()
    val firstStrikeEventsByInd = allEvents
        .filter { it.isFirstStrike && it.hasLocation }
        .map { "ind:${it.individualId}" }
        .toSet()
    val firstStrikeCoords = buildSet {
        allIndividuals
            .filter { it.hasFirstStrikeLocation && it.firstStrikeLat != null && it.firstStrikeLng != null }
            .forEach { add("%.4f,%.4f".format(Locale.US, it.firstStrikeLat, it.firstStrikeLng)) }
        allEvents
            .filter { it.isFirstStrike && it.hasLocation }
            .forEach { add("%.4f,%.4f".format(Locale.US, it.lat, it.lng)) }
    }
    if ((firstStrikeIndividuals + firstStrikeEventsByInd).size >= 5 || firstStrikeCoords.size >= 5) {
        ProfileManager.unlockChallengeTitle(appCtx, ProfileMasterInventory.TITLE_ID_FIRST_STRIKE_APEX)
    }

    // 3. Midnight Phantom (#107) & Multi-Target Sovereign (#110) on real-time (non-Historical) strikes
    val liveEvents = allEvents.filter { !it.strikeType.startsWith("Historical", ignoreCase = true) }
    val midnightCount = liveEvents
        .filter { parseStrikeHourOfDay(it.time) in 0..3 }
        .sumOf { it.count.coerceAtLeast(1) }
    if (midnightCount >= ProfileManager.MIDNIGHT_PHANTOM_STRIKE_THRESHOLD) {
        ProfileManager.checkMidnightStrikeTotalFromHistory(appCtx, midnightCount)
    }

    val hasFiveDistinctInOneDay = liveEvents
        .filter { it.date.isNotBlank() }
        .groupBy { it.date.trim() }
        .values
        .any { dayEvents ->
            dayEvents.map { ev ->
                if (ev.individualId > 0L) "id:${ev.individualId}"
                else "name:${ev.individualName.trim().lowercase(Locale.US)}"
            }.toSet().size >= 5
        }
    if (hasFiveDistinctInOneDay) {
        ProfileManager.unlockChallengeTitle(appCtx, ProfileMasterInventory.TITLE_ID_VARIETY_STRIKER)
    }
}
