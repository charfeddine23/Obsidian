package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.BuildConfig
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupResult
import com.example.data.flame.ActiveShieldType
import com.example.data.flame.DateRangeConfig
import com.example.data.flame.FlameLogEntry
import com.example.data.flame.FlameManager
import com.example.data.flame.FlameRecalculationResult
import com.example.data.flame.StreakRecalculationConfig
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.graph.KnowledgeGraphState
import com.example.data.graph.SourceGProfile
import com.example.data.local.AppDatabase
import com.example.data.local.SecurityPreferences
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.data.remote.CloudSyncStatus
import com.example.data.remote.FirestoreCloudRepository
import com.example.data.repository.IndividualRepository
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.TaskItem
import com.example.data.roadmap.TaskPeriod
import com.example.data.roadmap.XpCalculationEngine
import com.example.data.roadmap.XpHistoryEntry
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateState
import com.example.data.update.GitHubReleaseInfo
import com.example.ui.components.StrikerStatus
import com.example.ui.components.StrikerStatusEvaluator
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LiquidGlassConfig
import com.example.util.SmartSearchMatcher
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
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

class IndividualViewModel(
    application: Application,
    internal val repository: IndividualRepository,
    internal val cloudRepository: FirestoreCloudRepository? = if (isRobolectricRuntime()) null else FirestoreCloudRepository(application.applicationContext)
) : AndroidViewModel(application) {

    internal val securityPrefs = SecurityPreferences(application)
    val backupManager = BackupManager(repository)

    // Security, Fingerprint Authentication, Screenshot Protection, Haptics & Auto-Update
    val isFingerprintLockEnabled = mutableStateOf(securityPrefs.isFingerprintLockEnabled)
    val isScreenshotBlockingEnabled = mutableStateOf(securityPrefs.isScreenshotBlockingEnabled)
    val isHapticFeedbackEnabled = mutableStateOf(securityPrefs.isHapticFeedbackEnabled)
    val isAutoUpdateEnabled = mutableStateOf(securityPrefs.isAutoUpdateEnabled)
    val isAutoCloudSyncEnabled = mutableStateOf(securityPrefs.isAutoCloudSyncEnabled)
    val lastCloudSyncAtMillis = mutableStateOf(securityPrefs.lastCloudSyncAtMillis)
    val appUpdateState: StateFlow<AppUpdateState> = AppUpdateManager.state
    internal val _isAppUnlocked = MutableStateFlow(!securityPrefs.isFingerprintLockEnabled)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    @Volatile
    internal var testNetworkOnlineOverride: Boolean? = null

    internal val _isNetworkOnline = MutableStateFlow(computeInitialNetworkOnline(application, testNetworkOnlineOverride))
    val isNetworkOnline: StateFlow<Boolean> = _isNetworkOnline.asStateFlow()

    @Volatile
    internal var isOfflineBlanked: Boolean = !_isNetworkOnline.value && !isRobolectricRuntime()

    internal val _cloudSyncStatus = MutableStateFlow<CloudSyncStatus>(
        if (_isNetworkOnline.value) {
            securityPrefs.lastCloudSyncAtMillis.takeIf { it > 0L }?.let {
                CloudSyncStatus.Synced(syncedAtMillis = it)
            } ?: CloudSyncStatus.Idle
        } else {
            CloudSyncStatus.Error(offlineModeErrorMessage(securityPrefs.selectedLanguage))
        }
    )
    val cloudSyncStatus: StateFlow<CloudSyncStatus> = _cloudSyncStatus.asStateFlow()
    internal var syncedSessionUid: String? = null
    internal var authSyncJob: Job? = null
    internal var manualCloudSyncJob: Job? = null
    internal var manualCloudRestoreJob: Job? = null
    internal var cloudSubsystemsDebounceJob: Job? = null
    internal var realtimePullDebounceJob: Job? = null
    internal var cloudRetryJob: Job? = null
    internal var detachRealtimeListeners: (() -> Unit)? = null
    internal var registeredConnectivityManager: ConnectivityManager? = null
    internal var networkCallback: ConnectivityManager.NetworkCallback? = null
    private val observedSubsystemPrefs = mutableListOf<SharedPreferences>()
    private val subsystemPrefsChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        scheduleSubsystemsCloudSync()
    }

    internal val retryLock = Any()
    internal val pendingUpsertIndividualIds = LinkedHashSet<Long>()
    internal val pendingUpsertEventIds = LinkedHashSet<Long>()
    internal val pendingDeleteEventIds = LinkedHashSet<Long>()
    internal val pendingDeleteIndividualEvents = LinkedHashMap<Long, List<Long>>()
    internal var pendingSubsystemsDirty: Boolean = false
    internal val dirtyRealtimeCollections = LinkedHashSet<String>()

    @Volatile
    internal var isSigningOutSession: Boolean = false
    private val cloudSnapshotApplyDepth = AtomicInteger(0)
    internal val isApplyingCloudSnapshot: Boolean
        get() = cloudSnapshotApplyDepth.get() > 0

    internal fun beginApplyingCloudSnapshot() {
        cloudSnapshotApplyDepth.incrementAndGet()
    }

    internal fun endApplyingCloudSnapshot() {
        cloudSnapshotApplyDepth.updateAndGet { current -> (current - 1).coerceAtLeast(0) }
    }

    @Volatile
    internal var suppressCloudAutoSyncUntilMillis: Long = 0L
    @Volatile
    internal var lastLocalCloudWriteCompletedAtMillis: Long = 0L

    internal val _uiEvents = MutableSharedFlow<UiEvent>()
    val uiEvents: SharedFlow<UiEvent> = _uiEvents.asSharedFlow()

    val titleRegrindTargets = ProfileManager.titleRegrindTargets

    internal suspend fun emitMessage(msg: String) {
        _uiEvents.emit(UiEvent.ShowMessage(msg))
    }

    fun isCloudMutationAllowed(emitBlockedMessage: Boolean = true): Boolean {
        if (_isNetworkOnline.value && !isOfflineBlanked) return true
        if (emitBlockedMessage) {
            viewModelScope.launch {
                emitMessage(offlineMutationBlockedMessage(currentLanguage.value))
            }
        }
        return false
    }

    internal fun setNetworkOnlineForTesting(online: Boolean) {
        testNetworkOnlineOverride = online
        handleNetworkStateTransition(online)
    }

    sealed class SignOutSyncResult {
        data object Allowed : SignOutSyncResult()
        data class Blocked(val reason: String) : SignOutSyncResult()
    }

    // Cloud Sync & Sign-Out Delegates
    fun onUserAuthenticated(uid: String) = onUserAuthenticatedImpl(uid)
    fun prepareForSignOut() = prepareForSignOutImpl()

    /**
     * Mandatory pre-sign-out cloud sync gate:
     * Uploads literally everything (individuals, strikes, flame, profile, titles/frames,
     * roadmap, XP engine, knowledge graph, and all settings/language/theme/optics)
     * and blocks sign-out if offline or if the server commit does not succeed.
     */
    suspend fun syncAllBeforeSignOut(): SignOutSyncResult = syncAllBeforeSignOutImpl()

    /**
     * Erases all account-scoped local app records, manager state, and account preferences
     * synchronously after a verified pre-sign-out cloud sync, while keeping device-local
     * language, theme mode, and appearance settings intact.
     */
    suspend fun wipeAllLocalDataAfterSignOut() = wipeAllLocalDataAfterSignOutImpl()
    fun setAutoCloudSyncEnabled(enabled: Boolean) = setAutoCloudSyncEnabledImpl(enabled)
    fun syncAllToCloud(silent: Boolean = false) = syncAllToCloudImpl(silent)
    fun restoreFromCloud(replaceExisting: Boolean = false) = restoreFromCloudImpl(replaceExisting)

    // Individuals stream
    val allIndividuals: StateFlow<List<Individual>> = repository.allIndividuals
        .catch { e ->
            Log.e("IndividualViewModel", "Failed reading individuals stream", e)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Strike events stream
    val allStrikeEvents: StateFlow<List<StrikeEvent>> = repository.allStrikeEvents
        .catch { e ->
            Log.e("IndividualViewModel", "Failed reading strike events stream", e)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Unlimited strike events stream for accurate period totals without 10k truncation
    val allStrikeEventsUnlimited: StateFlow<List<StrikeEvent>> = repository.allStrikeEventsUnlimited
        .catch { e ->
            Log.e("IndividualViewModel", "Failed reading unlimited strike events stream", e)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Unfiltered SQL-aggregated historical strikes by year per individual (never truncated by LIMIT 10000)
    val historicalStrikesByIndividual: StateFlow<Map<Long, List<Pair<Int, Int>>>> =
        repository.historicalYearlyByIndividualFlow
            .catch { e ->
                Log.e("IndividualViewModel", "Failed reading historical yearly stream", e)
                emit(emptyMap())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyMap()
            )

    // All-Time Strikes Count directly from unfiltered SQL aggregate query (no limits or date restrictions)
    val allTimeStrikesCount: StateFlow<Int> = repository.allTimeStrikesCountFlow
        .catch { e ->
            Log.e("IndividualViewModel", "Failed reading all-time strikes count", e)
            emit(0)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    // Yearly Strike Dashboard Analytics computed directly from unfiltered SQL aggregation
    val yearlyStrikeStats: StateFlow<List<YearlyStrikeStat>> = combine(
        repository.yearlyPersonAggregatesFlow.catch { e ->
            Log.e("IndividualViewModel", "Failed reading yearly person aggregates", e)
            emit(emptyList())
        },
        allTimeStrikesCount
    ) { rows, allTimeRaw ->
        if (rows.isEmpty()) return@combine emptyList()

        val allTimeTotal = maxOf(allTimeRaw, rows.sumOf { it.totalStrikes }).coerceAtLeast(1)

        rows.groupBy { it.year }.map { (year, yearRows) ->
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
    }.catch { e ->
        Log.e("IndividualViewModel", "Failed computing yearly strike stats", e)
        emit(emptyList())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Map of individualId to timestamp of latest recorded strike event via SQL aggregation
    val individualLastStrikeMap: StateFlow<Map<Long, Long>> =
        repository.latestStrikeDateByIndividualFlow.map { rows ->
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            rows.associate { tuple ->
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
        }.catch { e ->
            Log.e("IndividualViewModel", "Failed mapping latest strike dates", e)
            emit(emptyMap())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    fun getStatusForIndividual(
        individual: Individual,
        lastStrikeMap: Map<Long, Long>? = null
    ): StrikerStatus {
        val lastTimestamp = lastStrikeMap?.get(individual.id)
        return StrikerStatusEvaluator.evaluate(
            lastStrikeTimestamp = lastTimestamp,
            strikeCount = individual.strikeCount,
            updatedAt = individual.updatedAt
        )
    }

    // Search & Filter State
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterType = MutableStateFlow("ALL")
    val filterType: StateFlow<String> = _filterType.asStateFlow()

    private val _statusFilter = MutableStateFlow(RecordStatusFilter.ALL)
    val statusFilter: StateFlow<RecordStatusFilter> = _statusFilter.asStateFlow()

    internal val _sortOrder = MutableStateFlow(
        runCatching { SortOrder.valueOf(securityPrefs.recordsSortOrderName) }
            .getOrDefault(SortOrder.SCORE_DESC)
    )
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    internal val _isRecordsGridView = MutableStateFlow(securityPrefs.recordsIsGridView)
    val isRecordsGridView: StateFlow<Boolean> = _isRecordsGridView.asStateFlow()

    val filteredIndividuals: StateFlow<List<Individual>> = combine(
        allIndividuals,
        _searchQuery,
        _filterType,
        _statusFilter,
        _sortOrder,
        individualLastStrikeMap
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val list = values[0] as List<Individual>
        val query = values[1] as String
        val filter = values[2] as String
        val statusFilterVal = values[3] as RecordStatusFilter
        val sort = values[4] as SortOrder
        @Suppress("UNCHECKED_CAST")
        val lastMap = values[5] as Map<Long, Long>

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
        if (query.isBlank()) {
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
    }.catch { e ->
        Log.e("IndividualViewModel", "Failed filtering individuals stream", e)
        emit(emptyList())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Strike Screen Selection
    internal val _selectedStrikeId = MutableStateFlow<Long?>(null)
    val selectedStrikeId: StateFlow<Long?> = _selectedStrikeId.asStateFlow()

    val currentStrikeIndividual: StateFlow<Individual?> = combine(
        allIndividuals,
        _selectedStrikeId
    ) { list, id ->
        if (id == null) {
            list.firstOrNull()
        } else {
            list.find { it.id == id } ?: list.firstOrNull()
        }
    }.catch { e ->
        Log.e("IndividualViewModel", "Failed resolving current strike individual", e)
        emit(null)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    // Comparison Screen Selections
    internal val _personAId = MutableStateFlow<Long?>(null)
    val personAId: StateFlow<Long?> = _personAId.asStateFlow()

    internal val _personBId = MutableStateFlow<Long?>(null)
    val personBId: StateFlow<Long?> = _personBId.asStateFlow()

    val personA: StateFlow<Individual?> = combine(
        allIndividuals,
        _personAId
    ) { list, id ->
        if (id != null) list.find { it.id == id }
        else list.getOrNull(0)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val personB: StateFlow<Individual?> = combine(
        allIndividuals,
        _personBId
    ) { list, id ->
        if (id != null) list.find { it.id == id }
        else if (list.size > 1) list[1]
        else list.getOrNull(0)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    // Data Entry Modal & Saving State
    internal val _isDataEntryOpen = MutableStateFlow(false)
    val isDataEntryOpen: StateFlow<Boolean> = _isDataEntryOpen.asStateFlow()

    internal val _isSavingForm = MutableStateFlow(false)
    val isSavingForm: StateFlow<Boolean> = _isSavingForm.asStateFlow()

    // Data Entry Form State
    var editingId: Long? = null
        internal set

    val formName = MutableStateFlow("")
    val formPhoneNumber = MutableStateFlow("")
    val formType = MutableStateFlow("M")
    val formLength = MutableStateFlow("20.0")
    val formWidth = MutableStateFlow("10.0")
    val formDType = MutableStateFlow("")
    val formSScore = MutableStateFlow("0")
    val formFScore = MutableStateFlow("0")
    val formCScore = MutableStateFlow("0")
    val formSelectedSButtons = MutableStateFlow<Set<String>>(emptySet())
    val formSelectedCButtons = MutableStateFlow<Set<String>>(emptySet())
    val formSelectedFButtons = MutableStateFlow<Set<String>>(emptySet())
    internal val _isSLegacyManual = MutableStateFlow(false)
    val isSLegacyManual: StateFlow<Boolean> = _isSLegacyManual.asStateFlow()
    internal val _isCLegacyManual = MutableStateFlow(false)
    val isCLegacyManual: StateFlow<Boolean> = _isCLegacyManual.asStateFlow()
    internal val _isFLegacyManual = MutableStateFlow(false)
    val isFLegacyManual: StateFlow<Boolean> = _isFLegacyManual.asStateFlow()
    val formError = MutableStateFlow<String?>(null)
    val formFirstStrikeLat = MutableStateFlow<Double?>(null)
    val formFirstStrikeLng = MutableStateFlow<Double?>(null)
    val formFirstStrikePlaceName = MutableStateFlow("")
    internal var formHistoricalBaselineForEdit: List<Pair<Int, Int>> = emptyList()
    internal var hasEditedHistoricalEntriesInForm: Boolean = false

    internal val _focusedIndividualId = MutableStateFlow<Long?>(null)
    val focusedIndividualId: StateFlow<Long?> = _focusedIndividualId.asStateFlow()

    fun focusIndividualProfile(id: Long) {
        _focusedIndividualId.value = id
    }

    fun clearFocusedIndividualProfile() {
        _focusedIndividualId.value = null
    }

    // Historical strikes per year entries for the individual: (Year, StrikesCount)
    val formHistoricalEntries = MutableStateFlow<List<Pair<Int, Int>>>(emptyList())

    // Live Auto-Calculations
    val liveCalculatedSize: StateFlow<Double> = combine(formLength, formWidth) { l, w ->
        val lengthVal = parseLocalizedDouble(l) ?: 0.0
        val widthVal = parseLocalizedDouble(w) ?: 0.0
        Individual.calculateSize(lengthVal, widthVal)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 200.0
    )

    val liveCalculatedBoost: StateFlow<Double> = combine(
        formSScore,
        formFScore,
        formCScore,
        liveCalculatedSize
    ) { s, f, c, sizeVal ->
        val sVal = parseLocalizedDouble(s) ?: 0.0
        val fVal = parseLocalizedDouble(f) ?: 0.0
        val cVal = parseLocalizedDouble(c) ?: 0.0
        Individual.calculateBoost(sVal, fVal, cVal, sizeVal)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 257.0
    )

    // Language & Theme state
    internal val _currentLanguage = MutableStateFlow(securityPrefs.selectedLanguage)
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    internal val _themeMode = MutableStateFlow(securityPrefs.themeMode)
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    internal val _liquidGlassConfig = MutableStateFlow(securityPrefs.liquidGlassConfig)
    val liquidGlassConfig: StateFlow<LiquidGlassConfig> = _liquidGlassConfig.asStateFlow()

    // Flame System State
    val flameScore: StateFlow<Double> = FlameManager.flameScore
    val flameLogs: StateFlow<List<FlameLogEntry>> = FlameManager.flameLogs
    val isStreakShieldActive: StateFlow<Boolean> = FlameManager.isStreakShieldActive
    val activeShieldExpiresAt: StateFlow<Long?> = FlameManager.activeShieldExpiresAt
    val activeShieldType: StateFlow<ActiveShieldType> = FlameManager.activeShieldType
    val availableManualShields: StateFlow<Int> = FlameManager.availableManualShields
    val available48hShields: StateFlow<Int> = FlameManager.available48hShields
    val available1DayShields: StateFlow<Int> = FlameManager.available1DayShields
    val sevenDayAutoShieldCount: StateFlow<Int> = FlameManager.sevenDayAutoShieldCount
    val peakFlameScore: StateFlow<Double> = FlameManager.peakScore
    val totalPointsGained: StateFlow<Double> = FlameManager.totalPointsGained
    val totalPointsExtinguished: StateFlow<Double> = FlameManager.totalPointsExtinguished
    val isFlameSimulating: StateFlow<Boolean> = FlameManager.isSimulating
    val preSimulationFlameScore: StateFlow<Double?> = FlameManager.preSimulationScore

    // 500-Station Wavy Roadmap & XP Progression Engine State
    val totalXp: StateFlow<Long> = RoadmapManager.totalXp
    val xpHistory: StateFlow<List<XpHistoryEntry>> = RoadmapManager.xpHistory
    val claimedStations: StateFlow<Set<Int>> = RoadmapManager.claimedStations
    val dailyTasks: StateFlow<List<TaskItem>> = RoadmapManager.dailyTasks
    val weeklyTasks: StateFlow<List<TaskItem>> = RoadmapManager.weeklyTasks
    val monthlyTasks: StateFlow<List<TaskItem>> = RoadmapManager.monthlyTasks
    val yearlyTasks: StateFlow<List<TaskItem>> = RoadmapManager.yearlyTasks
    val everlastingTasks: StateFlow<List<TaskItem>> = RoadmapManager.everlastingTasks
    val completedTaskIds: StateFlow<Set<String>> = RoadmapManager.completedTaskIds
    val completedTaskTimestamps: StateFlow<Map<String, Long>> = RoadmapManager.completedTaskTimestamps

    fun getRemainingPoolCount(period: TaskPeriod): Int {
        return RoadmapManager.getRemainingPoolCount(period)
    }

    val woodenKeys: StateFlow<Int> = ProfileManager.woodenKeysCount
    val bronzeKeys: StateFlow<Int> = ProfileManager.bronzeKeysCount
    val silverKeys: StateFlow<Int> = ProfileManager.silverKeysCount

    val shields24h: StateFlow<Int> = RoadmapManager.shields24h
    val shields48h: StateFlow<Int> = RoadmapManager.shields48h
    val shields72h: StateFlow<Int> = RoadmapManager.shields72h

    val girlDeductionPoints: StateFlow<Double> = FlameManager.girlDeductionPoints
    val pulseElixirUsesLeft: StateFlow<Int> = ProfileManager.pulseElixirUsesLeft
    val knowledgeGraphState: StateFlow<KnowledgeGraphState> = KnowledgeGraphManager.state

    init {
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
                        syncTelemetryWithEngine(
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
        SUBSYSTEM_PREFS_NAMES.forEach { prefsName ->
            runCatching {
                val prefs = application.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                prefs.registerOnSharedPreferenceChangeListener(subsystemPrefsChangeListener)
                observedSubsystemPrefs.add(prefs)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        observedSubsystemPrefs.forEach { prefs ->
            runCatching { prefs.unregisterOnSharedPreferenceChangeListener(subsystemPrefsChangeListener) }
        }
        observedSubsystemPrefs.clear()
        detachRealtimeListeners?.invoke()
        detachRealtimeListeners = null
        val cm = registeredConnectivityManager
        val cb = networkCallback
        if (cm != null && cb != null) {
            runCatching { cm.unregisterNetworkCallback(cb) }
        }
        registeredConnectivityManager = null
        networkCallback = null
    }

    internal suspend fun syncTelemetryWithEngine(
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
        evaluateMapAndStrikeSpecialFrames(
            individualsInput = individualsList,
            strikeEventsInput = strikeEventsList
        )
    }

    private fun parseStrikeHourOfDay(timeStr: String): Int? {
        val parts = timeStr.trim().split(":")
        val hour = parts.firstOrNull()?.toIntOrNull() ?: return null
        return hour.takeIf { it in 0..23 }
    }

    internal suspend fun evaluateMapAndStrikeSpecialFrames(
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

    // Flame & Knowledge Graph Actions
    fun deflame(points: Double = 3.0) = deflameImpl(points)
    fun setGirlDeductionPoints(points: Double) = setGirlDeductionPointsImpl(points)
    fun girl(points: Double? = null) = girlImpl(points)
    fun startFlameSimulation() { FlameManager.beginSimulation(getApplication()) }
    fun previewFlameSimulation(score: Double) { FlameManager.previewSimulatedScore(getApplication(), score) }
    fun endFlameSimulation() { FlameManager.endSimulation(getApplication()) }
    fun updateSourceGProfile(profile: SourceGProfile) = updateSourceGProfileImpl(profile)
    fun addKnowledgeGraphLink(striker: Individual, receiver: Individual, label: String = "", strikeWeight: Int = 1): Boolean =
        addKnowledgeGraphLinkImpl(striker, receiver, label, strikeWeight)
    fun removeKnowledgeGraphLink(linkId: String) = removeKnowledgeGraphLinkImpl(linkId)
    fun addKnowledgeGraphDoubleStrike(strikerA: Individual, strikerB: Individual, targetG: Individual? = null, label: String = "", strikeCount: Int = 1): Boolean =
        addKnowledgeGraphDoubleStrikeImpl(strikerA, strikerB, targetG, label, strikeCount)
    fun removeKnowledgeGraphDoubleStrike(doubleStrikeId: String) = removeKnowledgeGraphDoubleStrikeImpl(doubleStrikeId)
    fun addKnowledgeGraphSwapStrike(personA: Individual, personB: Individual, label: String = "", strikeCount: Int = 1): Boolean =
        addKnowledgeGraphSwapStrikeImpl(personA, personB, label, strikeCount)
    fun removeKnowledgeGraphSwapStrike(swapStrikeId: String) = removeKnowledgeGraphSwapStrikeImpl(swapStrikeId)
    fun saveKnowledgeGraphNodePosition(nodeKey: String, x: Float, y: Float) = saveKnowledgeGraphNodePositionImpl(nodeKey, x, y)
    fun setFlameScore(score: Double) = setFlameScoreImpl(score)
    fun clearFlameLogs() = clearFlameLogsImpl()

    // Recalculation, Shields, Roadmap & Titles Actions
    fun getStreakStartDate(): String? = FlameManager.getStreakStartDate(getApplication())
    fun getStreakEndDate(): String? = FlameManager.getStreakEndDate(getApplication())
    fun getSavedGirlPerMonth(): Int = FlameManager.getSavedGirlPerMonth(getApplication())
    fun getSavedDeflamePerMonth(): Int = FlameManager.getSavedDeflamePerMonth(getApplication())
    fun getSavedRecalculationConfig(): StreakRecalculationConfig = FlameManager.getSavedRecalculationConfig(getApplication())
    fun previewStartDateRecalculation(
        startDateStr: String,
        girlPerMonth: Int = 0,
        deflamePerMonth: Int = 0,
        endDateStr: String? = null,
        inactivityRange: DateRangeConfig? = null,
        strikesRange: DateRangeConfig? = null,
        girlRange: DateRangeConfig? = null,
        deflameRange: DateRangeConfig? = null,
        girlDeductionPerPress: Double = girlDeductionPoints.value
    ): FlameRecalculationResult = previewStartDateRecalculationImpl(
        startDateStr, girlPerMonth, deflamePerMonth, endDateStr,
        inactivityRange, strikesRange, girlRange, deflameRange, girlDeductionPerPress
    )
    fun recalculateFlameScoreFromStartDate(
        startDateStr: String,
        girlPerMonth: Int = 0,
        deflamePerMonth: Int = 0,
        endDateStr: String? = null,
        inactivityRange: DateRangeConfig? = null,
        strikesRange: DateRangeConfig? = null,
        girlRange: DateRangeConfig? = null,
        deflameRange: DateRangeConfig? = null,
        girlDeductionPerPress: Double = girlDeductionPoints.value
    ): FlameRecalculationResult = recalculateFlameScoreFromStartDateImpl(
        startDateStr, girlPerMonth, deflamePerMonth, endDateStr,
        inactivityRange, strikesRange, girlRange, deflameRange, girlDeductionPerPress
    )
    fun activateManualShield() = activateManualShieldImpl()
    fun activate1DayShield() = activate1DayShieldImpl()
    fun activate48hShield() = activate48hShieldImpl()
    fun hardResetAllTaskCompletionStates() = hardResetAllTaskCompletionStatesImpl()
    fun grant1DayShield(count: Int = 1) = grant1DayShieldImpl(count)
    fun setStreakShieldActive(active: Boolean) = setStreakShieldActiveImpl(active)
    fun refreshTaskCycles() {
        if (isOfflineBlanked || !_isNetworkOnline.value) return
        RoadmapManager.refreshCyclesIfNeeded(getApplication())
    }
    fun claimStation(stationId: Int) = claimStationImpl(stationId)
    fun claimTaskReward(taskId: String) = claimTaskRewardImpl(taskId)
    fun completeTask(taskId: String) = completeTaskImpl(taskId)
    fun toggleTaskCompletionLedger(taskId: String) = toggleTaskCompletionLedgerImpl(taskId)
    fun useSkipKeyForTask(taskId: String) = useSkipKeyForTaskImpl(taskId)
    fun addXp(amount: Int) {
        if (!isCloudMutationAllowed()) return
        RoadmapManager.addXp(getApplication(), amount)
        scheduleSubsystemsCloudSync()
    }
    fun resetAllGameLevelsToZero() = resetAllGameLevelsToZeroImpl()
    fun resetTitleForReGrind(titleId: Int) = resetTitleForReGrindImpl(titleId)
    fun claimPastTitle(titleId: Int) = claimPastTitleImpl(titleId)

    // Security, Auto-Update, Preferences & Backup Actions
    fun unlockWithFingerprint() { _isAppUnlocked.value = true }
    fun setFingerprintLockEnabled(enabled: Boolean) = setFingerprintLockEnabledImpl(enabled)
    fun setScreenshotBlockingEnabled(enabled: Boolean) = setScreenshotBlockingEnabledImpl(enabled)
    fun notifyMessage(msg: String) { viewModelScope.launch { emitMessage(msg) } }
    fun setHapticFeedbackEnabled(enabled: Boolean) = setHapticFeedbackEnabledImpl(enabled)
    fun setAutoUpdateEnabled(enabled: Boolean) = setAutoUpdateEnabledImpl(enabled)
    fun checkForAppUpdate(isAutoCheck: Boolean = false) {
        if (isAutoCheck && !isAutoUpdateEnabled.value) return
        viewModelScope.launch {
            AppUpdateManager.checkForUpdates(
                currentVersion = BuildConfig.VERSION_NAME,
                isAutoCheck = isAutoCheck
            )
        }
    }
    fun downloadAppUpdate(release: GitHubReleaseInfo) {
        viewModelScope.launch {
            AppUpdateManager.downloadUpdateInApp(getApplication(), release)
        }
    }
    fun cancelAppUpdateDownload() { AppUpdateManager.cancelDownload() }
    fun installAppUpdate(apkFile: File) = installAppUpdateImpl(apkFile)
    fun dismissUpdatePrompt() { AppUpdateManager.dismissPrompt() }
    fun notifyContactImported(name: String, phone: String = "") = notifyContactImportedImpl(name, phone)
    fun lockApp() { if (isFingerprintLockEnabled.value) _isAppUnlocked.value = false }
    fun setLanguage(lang: String) = setLanguageImpl(lang)
    fun setThemeMode(mode: AppThemeMode) = setThemeModeImpl(mode)
    fun setCustomGlassEnabled(enabled: Boolean) = setCustomGlassEnabledImpl(enabled)
    fun updateLiquidGlassConfig(transform: (LiquidGlassConfig) -> LiquidGlassConfig) = updateLiquidGlassConfigImpl(transform)
    fun resetLiquidGlassOptics() = resetLiquidGlassOpticsImpl()
    fun exportBackup(context: Context, destinationUri: Uri, onResult: ((BackupResult) -> Unit)? = null) =
        exportBackupImpl(context, destinationUri, onResult)
    fun importBackup(context: Context, sourceUri: Uri, replaceExisting: Boolean, onResult: ((BackupResult) -> Unit)? = null) =
        importBackupImpl(context, sourceUri, replaceExisting, onResult)

    // Search, Filter, Selection & Comparison Actions
    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun clearSearch() { _searchQuery.value = "" }
    fun setFilterType(type: String) { _filterType.value = type }
    fun setStatusFilter(filter: RecordStatusFilter) { _statusFilter.value = filter }
    fun resetFilters() {
        _searchQuery.value = ""
        _filterType.value = "ALL"
        _statusFilter.value = RecordStatusFilter.ALL
    }
    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
        securityPrefs.recordsSortOrderName = order.name
    }
    fun setRecordsGridView(isGrid: Boolean) {
        _isRecordsGridView.value = isGrid
        securityPrefs.recordsIsGridView = isGrid
    }
    fun selectStrikeIndividual(id: Long) { _selectedStrikeId.value = id }
    fun selectPersonA(id: Long) { _personAId.value = id }
    fun selectPersonB(id: Long) { _personBId.value = id }
    fun swapComparisonPersons() {
        val a = _personAId.value
        val b = _personBId.value
        _personAId.value = b
        _personBId.value = a
    }

    // Strike, Location, Region & Record CRUD Actions
    fun recordStrikesWithLocation(
        id: Long,
        delta: Int = 1,
        isFirstStrike: Boolean = false,
        lat: Double? = null,
        lng: Double? = null,
        placeName: String = ""
    ) = recordStrikesWithLocationImpl(id, delta, isFirstStrike, lat, lng, placeName)
    fun deleteIndividual(individual: Individual) = deleteIndividualImpl(individual)
    fun updatePersonFirstStrikeLocation(individualId: Long, lat: Double?, lng: Double?, placeName: String) =
        updatePersonFirstStrikeLocationImpl(individualId, lat, lng, placeName)
    fun updateIndividualScoreCategory(individualId: Long, categoryKey: String, selectedButtons: Set<String>) =
        updateIndividualScoreCategoryImpl(individualId, categoryKey, selectedButtons)
    fun updateIndividualDimensions(individualId: Long, length: Double, width: Double, dType: String? = null) =
        updateIndividualDimensionsImpl(individualId, length, width, dType)
    fun updateIndividualPhone(individualId: Long, phoneNumber: String) =
        updateIndividualPhoneImpl(individualId, phoneNumber)
    fun updateStrikeEventLocation(eventId: Long, lat: Double?, lng: Double?, placeName: String, isFirstStrike: Boolean) =
        updateStrikeEventLocationImpl(eventId, lat, lng, placeName, isFirstStrike)
    fun updateStrikeEventsLocationBatch(eventIds: List<Long>, lat: Double?, lng: Double?, placeName: String) =
        updateStrikeEventsLocationBatchImpl(eventIds, lat, lng, placeName)
    fun linkLocationsToRegion(eventIds: List<Long>, regionName: String) = linkLocationsToRegionImpl(eventIds, regionName)
    fun unlinkLocationFromRegion(eventId: Long) = unlinkLocationFromRegionImpl(eventId)
    fun dissolveLocationRegion(individualId: Long, regionName: String) = dissolveLocationRegionImpl(individualId, regionName)
    fun renameLocationRegion(individualId: Long, oldName: String, newName: String) =
        renameLocationRegionImpl(individualId, oldName, newName)
    fun deleteStrikeEvent(event: StrikeEvent) = deleteStrikeEventImpl(event)
    fun undoDeleteStrikeEvent(event: StrikeEvent) = undoDeleteStrikeEventImpl(event)

    // Historical Years & Data Entry Form Actions
    fun addHistoricalYearEntry(year: Int, count: Int) = addHistoricalYearEntryImpl(year, count)
    fun setHistoricalYearEntry(year: Int, count: Int) = setHistoricalYearEntryImpl(year, count)
    fun updateHistoricalYearEntry(oldYear: Int, newYear: Int, newCount: Int) =
        updateHistoricalYearEntryImpl(oldYear, newYear, newCount)
    fun removeHistoricalYearEntry(index: Int) = removeHistoricalYearEntryImpl(index)
    suspend fun loadHistoricalStrikesByYear(individualId: Long): List<Pair<Int, Int>> =
        withContext(Dispatchers.IO) { repository.getHistoricalStrikesByYear(individualId) }
    fun saveHistoricalStrikesForPerson(individualId: Long, entries: List<Pair<Int, Int>>, onSuccess: () -> Unit = {}) =
        saveHistoricalStrikesForPersonImpl(individualId, entries, onSuccess)
    fun openDataEntryForNew() {
        initFormForNew()
        _isDataEntryOpen.value = true
    }
    fun openDataEntryForEdit(individual: Individual) {
        initFormForEdit(individual)
        _isDataEntryOpen.value = true
    }
    fun closeDataEntry() { _isDataEntryOpen.value = false }
    fun toggleSButton(buttonLabel: String) = toggleSButtonImpl(buttonLabel)
    fun toggleCButton(buttonLabel: String) = toggleCButtonImpl(buttonLabel)
    fun toggleFButton(buttonLabel: String) = toggleFButtonImpl(buttonLabel)
    fun initFormForNew() = initFormForNewImpl()
    fun initFormForEdit(individual: Individual) = initFormForEditImpl(individual)
    fun saveCurrentForm(onSuccess: () -> Unit) = saveCurrentFormImpl(onSuccess)

    companion object {
        val SUBSYSTEM_PREFS_NAMES: List<String> = listOf(
            "strikepulse_profile_prefs",
            "strikepulse_flame_prefs",
            "strikepulse_roadmap_prefs",
            "strikepulse_xp_engine_prefs",
            "strikepulse_knowledge_graph_prefs",
            "strikepulse_dossier_bg_prefs"
        )

        fun normalizeNumericInput(raw: String): String {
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

        fun parseLocalizedDouble(raw: String): Double? {
            return normalizeNumericInput(raw).toDoubleOrNull()
        }

        fun parseLocalizedInt(raw: String): Int? {
            return normalizeNumericInput(raw).toIntOrNull()
        }

        fun provideFactory(application: Application): ViewModelProvider.Factory =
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
    }
}
