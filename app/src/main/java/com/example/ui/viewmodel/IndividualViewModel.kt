package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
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
import com.example.data.flame.FlameLogEntry
import com.example.data.flame.FlameManager
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.graph.KnowledgeGraphState
import com.example.data.graph.SourceGProfile
import com.example.data.local.AppDatabase
import com.example.data.local.DefaultRecordsSeed
import com.example.data.local.SecurityPreferences
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.data.repository.IndividualRepository
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.RewardType
import com.example.data.roadmap.TaskItem
import com.example.data.roadmap.XpCalculationEngine
import com.example.data.roadmap.XpHistoryEntry
import com.example.data.remote.CloudSyncStatus
import com.example.data.remote.FirestoreCloudRepository
import com.example.ui.map.isRobolectricRuntime
import com.example.util.SmartSearchMatcher
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateState
import com.example.data.update.GitHubReleaseInfo
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.components.StrikerStatus
import com.example.ui.components.StrikerStatusEvaluator
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LiquidGlassConfig
import kotlinx.coroutines.Dispatchers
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
import java.util.Calendar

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
    private val repository: IndividualRepository,
    private val cloudRepository: FirestoreCloudRepository? = if (isRobolectricRuntime()) null else FirestoreCloudRepository(application.applicationContext)
) : AndroidViewModel(application) {

    private val securityPrefs = SecurityPreferences(application)
    val backupManager = BackupManager(repository)

    // Security, Fingerprint Authentication, Screenshot Protection, Haptics & Auto-Update
    val isFingerprintLockEnabled = mutableStateOf(securityPrefs.isFingerprintLockEnabled)
    val isScreenshotBlockingEnabled = mutableStateOf(securityPrefs.isScreenshotBlockingEnabled)
    val isHapticFeedbackEnabled = mutableStateOf(securityPrefs.isHapticFeedbackEnabled)
    val isAutoUpdateEnabled = mutableStateOf(securityPrefs.isAutoUpdateEnabled)
    val isAutoCloudSyncEnabled = mutableStateOf(securityPrefs.isAutoCloudSyncEnabled)
    val lastCloudSyncAtMillis = mutableStateOf(securityPrefs.lastCloudSyncAtMillis)
    val appUpdateState: StateFlow<AppUpdateState> = AppUpdateManager.state
    private val _isAppUnlocked = MutableStateFlow(!securityPrefs.isFingerprintLockEnabled)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    private val _isNetworkOnline = MutableStateFlow(computeInitialNetworkOnline(application))
    val isNetworkOnline: StateFlow<Boolean> = _isNetworkOnline.asStateFlow()

    @Volatile
    private var testNetworkOnlineOverride: Boolean? = null

    @Volatile
    private var isOfflineBlanked: Boolean = !_isNetworkOnline.value && !isRobolectricRuntime()

    private val _cloudSyncStatus = MutableStateFlow<CloudSyncStatus>(
        if (_isNetworkOnline.value) {
            securityPrefs.lastCloudSyncAtMillis.takeIf { it > 0L }?.let {
                CloudSyncStatus.Synced(syncedAtMillis = it)
            } ?: CloudSyncStatus.Idle
        } else {
            CloudSyncStatus.Error(offlineModeErrorMessage(securityPrefs.selectedLanguage))
        }
    )
    val cloudSyncStatus: StateFlow<CloudSyncStatus> = _cloudSyncStatus.asStateFlow()
    private var syncedSessionUid: String? = null
    private var authSyncJob: Job? = null
    private var manualCloudSyncJob: Job? = null
    private var manualCloudRestoreJob: Job? = null
    private var cloudSubsystemsDebounceJob: Job? = null
    private var realtimePullDebounceJob: Job? = null
    private var cloudRetryJob: Job? = null
    private var detachRealtimeListeners: (() -> Unit)? = null
    private var registeredConnectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private val retryLock = Any()
    private val pendingUpsertIndividualIds = LinkedHashSet<Long>()
    private val pendingUpsertEventIds = LinkedHashSet<Long>()
    private val pendingDeleteEventIds = LinkedHashSet<Long>()
    private val pendingDeleteIndividualEvents = LinkedHashMap<Long, List<Long>>()
    private var pendingSubsystemsDirty: Boolean = false
    private val dirtyRealtimeCollections = LinkedHashSet<String>()

    @Volatile
    private var isSigningOutSession: Boolean = false
    private val cloudSnapshotApplyDepth = AtomicInteger(0)
    private val isApplyingCloudSnapshot: Boolean
        get() = cloudSnapshotApplyDepth.get() > 0

    private fun beginApplyingCloudSnapshot() {
        cloudSnapshotApplyDepth.incrementAndGet()
    }

    private fun endApplyingCloudSnapshot() {
        cloudSnapshotApplyDepth.updateAndGet { current -> (current - 1).coerceAtLeast(0) }
    }

    @Volatile
    private var suppressCloudAutoSyncUntilMillis: Long = 0L
    @Volatile
    private var lastLocalCloudWriteCompletedAtMillis: Long = 0L

    private val _uiEvents = MutableSharedFlow<UiEvent>()
    val uiEvents: SharedFlow<UiEvent> = _uiEvents.asSharedFlow()

    val titleRegrindTargets = com.example.data.profile.ProfileManager.titleRegrindTargets

    private fun computeInitialNetworkOnline(app: Application): Boolean {
        testNetworkOnlineOverride?.let { return it }
        if (isRobolectricRuntime()) return true
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        return runCatching {
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    private fun offlineModeErrorMessage(lang: String): String = when (lang) {
        "ar" -> "لا يوجد اتصال بالإنترنت — التطبيق في وضع السحابة ولا يعرض أي بيانات بدون اتصال."
        "fr" -> "Hors ligne — Mode cloud actif, aucune donnée disponible sans Internet."
        else -> "Offline — Cloud-only mode shows no data without Internet."
    }

    private fun offlineMutationBlockedMessage(lang: String): String = when (lang) {
        "ar" -> "يتطلب التعديل اتصالاً بالإنترنت (الوضع السحابي الكامل)."
        "fr" -> "Connexion Internet requise pour modifier les données cloud."
        else -> "Internet connection required in Cloud-only mode."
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

    private fun registerConnectivityObserver(app: Application) {
        if (isRobolectricRuntime()) return
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (testNetworkOnlineOverride != null) return
                handleNetworkStateTransition(true)
            }

            override fun onLost(network: Network) {
                if (testNetworkOnlineOverride != null) return
                val stillOnline = runCatching {
                    val active = cm.activeNetwork ?: return@runCatching false
                    val caps = cm.getNetworkCapabilities(active) ?: return@runCatching false
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                }.getOrDefault(false)
                handleNetworkStateTransition(stillOnline)
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                if (testNetworkOnlineOverride != null) return
                val online = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                handleNetworkStateTransition(online)
            }
        }
        val registered = runCatching {
            cm.registerDefaultNetworkCallback(callback)
            true
        }.getOrDefault(false)
        if (registered) {
            registeredConnectivityManager = cm
            networkCallback = callback
        }
    }

    private fun handleNetworkStateTransition(online: Boolean) {
        val prev = _isNetworkOnline.value
        _isNetworkOnline.value = online
        if (!online) {
            if (!isOfflineBlanked || prev) {
                enterOfflineBlankState()
            }
        } else if (!prev || isOfflineBlanked) {
            recoverOnlineCloudState()
        }
    }

    private fun clearPendingCloudRetries() {
        synchronized(retryLock) {
            pendingUpsertIndividualIds.clear()
            pendingUpsertEventIds.clear()
            pendingDeleteEventIds.clear()
            pendingDeleteIndividualEvents.clear()
            pendingSubsystemsDirty = false
            dirtyRealtimeCollections.clear()
        }
        cloudRetryJob?.cancel()
        cloudRetryJob = null
    }

    private fun enqueueCloudRetry(
        individualIds: Collection<Long> = emptyList(),
        eventIds: Collection<Long> = emptyList(),
        deleteEventIds: Collection<Long> = emptyList(),
        deleteIndividualEvents: Map<Long, List<Long>> = emptyMap(),
        subsystemsDirty: Boolean = false
    ) {
        if (!_isNetworkOnline.value || isOfflineBlanked || isSigningOutSession) return
        synchronized(retryLock) {
            pendingUpsertIndividualIds.addAll(individualIds.filter { it > 0L })
            pendingUpsertEventIds.addAll(eventIds.filter { it > 0L })
            pendingDeleteEventIds.addAll(deleteEventIds.filter { it > 0L })
            deleteIndividualEvents.forEach { (indId, evIds) ->
                if (indId > 0L) {
                    val existing = pendingDeleteIndividualEvents[indId].orEmpty()
                    pendingDeleteIndividualEvents[indId] = (existing + evIds.filter { it > 0L }).distinct()
                }
            }
            if (subsystemsDirty) pendingSubsystemsDirty = true
        }
        schedulePendingCloudRetryLocked()
    }

    private fun schedulePendingCloudRetryLocked() {
        val repo = cloudRepository ?: return
        if (!_isNetworkOnline.value || isOfflineBlanked || isSigningOutSession || repo.currentUidOrNull() == null) return
        if (cloudRetryJob?.isActive == true) return
        cloudRetryJob = viewModelScope.launch(Dispatchers.IO) {
            delay(3_000L)
            flushPendingCloudRetries()
        }
    }

    private suspend fun flushPendingCloudRetries() {
        val repo = cloudRepository ?: return
        if (!_isNetworkOnline.value || isOfflineBlanked || isSigningOutSession || repo.currentUidOrNull() == null) return
        val indIds: List<Long>
        val evtIds: List<Long>
        val delIds: List<Long>
        val delInds: Map<Long, List<Long>>
        val subDirty: Boolean
        synchronized(retryLock) {
            indIds = pendingUpsertIndividualIds.toList()
            evtIds = pendingUpsertEventIds.toList()
            delIds = pendingDeleteEventIds.toList()
            delInds = pendingDeleteIndividualEvents.toMap()
            subDirty = pendingSubsystemsDirty
            pendingUpsertIndividualIds.clear()
            pendingUpsertEventIds.clear()
            pendingDeleteEventIds.clear()
            pendingDeleteIndividualEvents.clear()
            pendingSubsystemsDirty = false
        }
        if (indIds.isEmpty() && evtIds.isEmpty() && delIds.isEmpty() && delInds.isEmpty() && !subDirty) return

        val inds = indIds.mapNotNull { repository.getIndividualById(it) }
        val evts = if (evtIds.isNotEmpty()) repository.getStrikeEventsByIds(evtIds) else emptyList()
        var allOk = true
        if (inds.isNotEmpty() || evts.isNotEmpty()) {
            val ok = repo.upsertBatch(inds, evts)
            if (!ok) {
                allOk = false
                enqueueCloudRetry(individualIds = indIds, eventIds = evtIds)
            } else {
                lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
            }
        }
        for (delId in delIds) {
            val ok = repo.deleteStrikeEvent(delId)
            if (!ok) {
                allOk = false
                enqueueCloudRetry(deleteEventIds = listOf(delId))
            } else {
                lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
            }
        }
        for ((delIndId, delEvIds) in delInds) {
            val ok = repo.deleteIndividualAndEvents(delIndId, delEvIds)
            if (!ok) {
                allOk = false
                enqueueCloudRetry(deleteIndividualEvents = mapOf(delIndId to delEvIds))
            } else {
                lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
            }
        }
        if (subDirty) {
            val ok = repo.pushAllSubsystemsToCloud()
            if (!ok) {
                allOk = false
                enqueueCloudRetry(subsystemsDirty = true)
            } else {
                lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
            }
        }
        if (allOk) {
            val ts = System.currentTimeMillis()
            securityPrefs.lastCloudSyncAtMillis = ts
            lastCloudSyncAtMillis.value = ts
        }
    }

    private fun enterOfflineBlankState() {
        val appCtx = getApplication<Application>()
        isOfflineBlanked = true
        authSyncJob?.cancel()
        authSyncJob = null
        manualCloudSyncJob?.cancel()
        manualCloudSyncJob = null
        manualCloudRestoreJob?.cancel()
        manualCloudRestoreJob = null
        cloudSubsystemsDebounceJob?.cancel()
        cloudSubsystemsDebounceJob = null
        realtimePullDebounceJob?.cancel()
        realtimePullDebounceJob = null
        detachRealtimeListeners?.invoke()
        detachRealtimeListeners = null
        clearPendingCloudRetries()
        cloudRepository?.clearKnownIdsCache()
        syncedSessionUid = null
        suppressCloudAutoSyncUntilMillis = System.currentTimeMillis() + 6_000L
        beginApplyingCloudSnapshot()
        try {
            FlameManager.clearForOfflineState(appCtx)
            ProfileManager.clearForOfflineState(appCtx)
            RoadmapManager.clearForOfflineState(appCtx)
            XpCalculationEngine.clearForOfflineState(appCtx)
            KnowledgeGraphManager.clearForOfflineState(appCtx)
        } finally {
            endApplyingCloudSnapshot()
        }
        _selectedStrikeId.value = null
        _personAId.value = null
        _personBId.value = null
        _focusedIndividualId.value = null
        _isDataEntryOpen.value = false
        _cloudSyncStatus.value = CloudSyncStatus.Error(offlineModeErrorMessage(currentLanguage.value))
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.clearAllLocalRecords() }
                .onFailure { Log.w("IndividualViewModel", "Offline Room wipe failed", it) }
            suppressCloudAutoSyncUntilMillis = System.currentTimeMillis() + 2_000L
        }
    }

    private fun recoverOnlineCloudState() {
        val appCtx = getApplication<Application>()
        isOfflineBlanked = false
        suppressCloudAutoSyncUntilMillis = System.currentTimeMillis() + 3_500L
        val repo = cloudRepository
        val uid = repo?.currentUidOrNull()
        if (uid != null) {
            syncedSessionUid = null
            onUserAuthenticated(uid)
        } else {
            _cloudSyncStatus.value = CloudSyncStatus.Idle
            RoadmapManager.resetStateForFreshOnlineSession(appCtx)
            runCatching { FlameManager.init(appCtx) }
            runCatching { ProfileManager.init(appCtx) }
            runCatching { XpCalculationEngine.init(appCtx) }
            runCatching { KnowledgeGraphManager.ensureInitialized(appCtx) }
        }
    }

    private fun startCloudRealtimeSync(uid: String) {
        val repo = cloudRepository ?: return
        detachRealtimeListeners?.invoke()
        detachRealtimeListeners = repo.startRealtimeListeners(uid) { collectionName ->
            if (!_isNetworkOnline.value || isOfflineBlanked || isSigningOutSession) return@startRealtimeListeners
            if (System.currentTimeMillis() - lastLocalCloudWriteCompletedAtMillis < 2_500L) return@startRealtimeListeners
            synchronized(retryLock) {
                dirtyRealtimeCollections.add(collectionName)
            }
            realtimePullDebounceJob?.cancel()
            realtimePullDebounceJob = viewModelScope.launch {
                delay(650L)
                if (!_isNetworkOnline.value || isOfflineBlanked || isSigningOutSession) return@launch
                if (System.currentTimeMillis() - lastLocalCloudWriteCompletedAtMillis < 2_500L) return@launch
                val changedCollections = synchronized(retryLock) {
                    dirtyRealtimeCollections.toSet().also { dirtyRealtimeCollections.clear() }
                }
                if (changedCollections.isEmpty()) return@launch
                beginApplyingCloudSnapshot()
                try {
                    suppressCloudAutoSyncUntilMillis = System.currentTimeMillis() + 4_000L
                    val pullResult = repo.pullCollectionsFromCloud(
                        collections = changedCollections,
                        localRepo = repository,
                        lang = currentLanguage.value
                    )
                    if (pullResult.success && _isNetworkOnline.value && !isOfflineBlanked) {
                        suppressCloudAutoSyncUntilMillis = System.currentTimeMillis() + 3_000L
                        if ("cloud_states" in changedCollections) {
                            refreshLocalPreferencesIntoState()
                        }
                        withContext(Dispatchers.IO) {
                            syncTelemetryWithEngine(
                                recalculateExactIfDated = false,
                                triggerReasonAr = "تحديث لحظي من سحابة Firebase",
                                triggerReasonEn = "Real-time Firebase Cloud sync"
                            )
                        }
                        val ts = securityPrefs.lastCloudSyncAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                        lastCloudSyncAtMillis.value = ts
                        val currentSynced = _cloudSyncStatus.value as? CloudSyncStatus.Synced
                        _cloudSyncStatus.value = CloudSyncStatus.Synced(
                            syncedAtMillis = ts,
                            individualsCount = if ("individuals" in changedCollections) pullResult.individualsCount else (currentSynced?.individualsCount ?: pullResult.individualsCount),
                            strikeEventsCount = if ("strike_events" in changedCollections) pullResult.strikeEventsCount else (currentSynced?.strikeEventsCount ?: pullResult.strikeEventsCount),
                            message = pullResult.message
                        )
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.w("IndividualViewModel", "Realtime cloud pull failed", t)
                } finally {
                    endApplyingCloudSnapshot()
                }
            }
        }
    }

    private suspend fun emitMessage(msg: String) {
        _uiEvents.emit(UiEvent.ShowMessage(msg))
    }

    private fun refreshLocalPreferencesIntoState() {
        _currentLanguage.value = securityPrefs.selectedLanguage
        _themeMode.value = securityPrefs.themeMode
        _liquidGlassConfig.value = securityPrefs.liquidGlassConfig
        isFingerprintLockEnabled.value = securityPrefs.isFingerprintLockEnabled
        isScreenshotBlockingEnabled.value = securityPrefs.isScreenshotBlockingEnabled
        isHapticFeedbackEnabled.value = securityPrefs.isHapticFeedbackEnabled
        isAutoUpdateEnabled.value = securityPrefs.isAutoUpdateEnabled
        isAutoCloudSyncEnabled.value = securityPrefs.isAutoCloudSyncEnabled
        lastCloudSyncAtMillis.value = securityPrefs.lastCloudSyncAtMillis
    }

    fun onUserAuthenticated(uid: String) {
        val repo = cloudRepository ?: return
        if (uid.isBlank()) return
        if (!_isNetworkOnline.value || isOfflineBlanked) {
            _cloudSyncStatus.value = CloudSyncStatus.Error(offlineModeErrorMessage(currentLanguage.value))
            return
        }
        isSigningOutSession = false
        if (syncedSessionUid == uid) return
        syncedSessionUid = uid
        authSyncJob?.cancel()
        authSyncJob = viewModelScope.launch {
            _cloudSyncStatus.value = CloudSyncStatus.Syncing(
                when (currentLanguage.value) {
                    "ar" -> "جاري مزامنة بيانات الحساب…"
                    "fr" -> "Synchronisation du compte…"
                    else -> "Syncing account data…"
                }
            )
            beginApplyingCloudSnapshot()
            try {
                suppressCloudAutoSyncUntilMillis = System.currentTimeMillis() + 4_000L
                val result = repo.initialSyncOnSignIn(repository, currentLanguage.value)
                if (isSigningOutSession || !_isNetworkOnline.value || isOfflineBlanked) return@launch
                if (result.success) {
                    val appCtx = getApplication<Application>()
                    var finalIndividualsCount = result.individualsCount
                    var finalEventsCount = result.strikeEventsCount
                    var finalMessage = result.message
                    var didSeedAndUpload = false

                    if (result.cloudWasEmpty) {
                        // Default app state stays completely empty (0 individuals, 0 strikes)
                        RoadmapManager.resetStateForFreshOnlineSession(appCtx)
                        runCatching { FlameManager.init(appCtx) }
                        runCatching { ProfileManager.init(appCtx) }
                        runCatching { XpCalculationEngine.init(appCtx) }
                        runCatching { KnowledgeGraphManager.ensureInitialized(appCtx) }

                        withContext(Dispatchers.IO) {
                            repository.normalizeBatchStrikeEventsToLiteral()
                            val latestStrikeDate = repository.getLatestStrikeDate()
                            FlameManager.evaluateDailyInactivity(appCtx, latestStrikeDate)
                            syncTelemetryWithEngine(
                                recalculateExactIfDated = false,
                                triggerReasonAr = "تهيئة حساب السحابة الجديد",
                                triggerReasonEn = "Initial cloud account setup"
                            )
                        }
                        val pushed = repo.pushFullBackupToCloud(
                            localRepo = repository,
                            lang = currentLanguage.value,
                            pruneDeleted = false
                        )
                        if (pushed.success) {
                            lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                            finalIndividualsCount = pushed.individualsCount
                            finalEventsCount = pushed.strikeEventsCount
                            finalMessage = pushed.message
                            didSeedAndUpload = true
                        }
                    } else if (result.restoredFromCloud) {
                        suppressCloudAutoSyncUntilMillis = System.currentTimeMillis() + 3_500L
                        refreshLocalPreferencesIntoState()
                        withContext(Dispatchers.IO) {
                            repository.normalizeBatchStrikeEventsToLiteral()
                            val latestStrikeDate = repository.getLatestStrikeDate()
                            FlameManager.evaluateDailyInactivity(appCtx, latestStrikeDate)
                            syncTelemetryWithEngine(
                                recalculateExactIfDated = false,
                                triggerPersonName = null,
                                triggerReasonAr = "مزامنة السجلات من سحابة Firebase",
                                triggerReasonEn = "Sync records from Firebase Cloud"
                            )
                        }
                    }

                    val ts = securityPrefs.lastCloudSyncAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                    lastCloudSyncAtMillis.value = ts
                    _cloudSyncStatus.value = CloudSyncStatus.Synced(
                        syncedAtMillis = ts,
                        individualsCount = finalIndividualsCount,
                        strikeEventsCount = finalEventsCount,
                        message = finalMessage
                    )
                    if (finalMessage.isNotBlank() && (result.restoredFromCloud || result.uploadedToCloud || didSeedAndUpload)) {
                        emitMessage(finalMessage)
                    }
                    startCloudRealtimeSync(uid)
                    flushPendingCloudRetries()
                } else {
                    syncedSessionUid = null
                    _cloudSyncStatus.value = CloudSyncStatus.Error(result.message)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                syncedSessionUid = null
                Log.w("IndividualViewModel", "onUserAuthenticated failed", t)
                _cloudSyncStatus.value = CloudSyncStatus.Error(t.localizedMessage ?: "Cloud sync error")
            } finally {
                endApplyingCloudSnapshot()
            }
        }
    }

    fun prepareForSignOut() {
        isSigningOutSession = true
        authSyncJob?.cancel()
        authSyncJob = null
        manualCloudSyncJob?.cancel()
        manualCloudSyncJob = null
        manualCloudRestoreJob?.cancel()
        manualCloudRestoreJob = null
        cloudSubsystemsDebounceJob?.cancel()
        cloudSubsystemsDebounceJob = null
        realtimePullDebounceJob?.cancel()
        realtimePullDebounceJob = null
        detachRealtimeListeners?.invoke()
        detachRealtimeListeners = null
        clearPendingCloudRetries()
        cloudRepository?.clearKnownIdsCache()
        syncedSessionUid = null
        suppressCloudAutoSyncUntilMillis = System.currentTimeMillis() + 5_000L
        _cloudSyncStatus.value = CloudSyncStatus.Idle
    }

    sealed class SignOutSyncResult {
        data object Allowed : SignOutSyncResult()
        data class Blocked(val reason: String) : SignOutSyncResult()
    }

    private fun signOutBlockedOfflineMessage(lang: String): String = when (lang) {
        "ar" -> "لا يمكن تسجيل الخروج بدون اتصال بالإنترنت. يرجى الاتصال بالإنترنت لمزامنة ورفع جميع البيانات والإعدادات إلى السحابة أولاً."
        "fr" -> "Impossible de se déconnecter sans Internet. Connectez-vous pour synchroniser toutes vos données vers le cloud d'abord."
        else -> "Cannot sign out without an internet connection. Connect to the internet so all data and settings can be synced to the cloud first."
    }

    private fun signOutBlockedFailedMessage(lang: String, detail: String): String = when (lang) {
        "ar" -> "تم منع تسجيل الخروج لعدم اكتمال المزامنة مع السحابة: $detail"
        "fr" -> "Déconnexion bloquée : échec de synchronisation cloud : $detail"
        else -> "Sign-out blocked: failed to sync everything to Firebase Cloud: $detail"
    }

    /**
     * Mandatory pre-sign-out cloud sync gate:
     * Uploads literally everything (individuals, strikes, flame, profile, titles/frames,
     * roadmap, XP engine, knowledge graph, and all settings/language/theme/optics)
     * and blocks sign-out if offline or if the server commit does not succeed.
     */
    suspend fun syncAllBeforeSignOut(): SignOutSyncResult {
        val lang = currentLanguage.value
        if (!_isNetworkOnline.value || isOfflineBlanked) {
            val msg = signOutBlockedOfflineMessage(lang)
            _cloudSyncStatus.value = CloudSyncStatus.Error(msg)
            return SignOutSyncResult.Blocked(msg)
        }
        val repo = cloudRepository ?: return SignOutSyncResult.Allowed
        val uid = repo.currentUidOrNull() ?: return SignOutSyncResult.Allowed

        manualCloudSyncJob?.cancel()
        manualCloudSyncJob = null
        manualCloudRestoreJob?.cancel()
        manualCloudRestoreJob = null
        cloudSubsystemsDebounceJob?.cancel()
        cloudSubsystemsDebounceJob = null
        realtimePullDebounceJob?.cancel()
        realtimePullDebounceJob = null
        cloudRetryJob?.cancel()
        cloudRetryJob = null

        _cloudSyncStatus.value = CloudSyncStatus.Syncing(
            when (lang) {
                "ar" -> "جاري مزامنة ورفع كل البيانات والإعدادات قبل تسجيل الخروج…"
                "fr" -> "Synchronisation complète avant déconnexion…"
                else -> "Syncing all data and settings before signing out…"
            }
        )

        return try {
            val result = repo.pushFullBackupToCloud(
                localRepo = repository,
                lang = lang,
                pruneDeleted = true
            )
            if (result.success && _isNetworkOnline.value && repo.currentUidOrNull() == uid) {
                lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                clearPendingCloudRetries()
                val ts = securityPrefs.lastCloudSyncAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                lastCloudSyncAtMillis.value = ts
                _cloudSyncStatus.value = CloudSyncStatus.Synced(
                    syncedAtMillis = ts,
                    individualsCount = result.individualsCount,
                    strikeEventsCount = result.strikeEventsCount,
                    message = result.message
                )
                SignOutSyncResult.Allowed
            } else {
                val err = if (!_isNetworkOnline.value) {
                    signOutBlockedOfflineMessage(lang)
                } else {
                    signOutBlockedFailedMessage(lang, result.message.ifBlank { "Sync incomplete" })
                }
                _cloudSyncStatus.value = CloudSyncStatus.Error(err)
                SignOutSyncResult.Blocked(err)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            val err = signOutBlockedFailedMessage(lang, t.localizedMessage ?: "Network error")
            _cloudSyncStatus.value = CloudSyncStatus.Error(err)
            SignOutSyncResult.Blocked(err)
        }
    }

    /**
     * Completely erases all local app records, manager state, and SharedPreferences
     * (including language, theme, settings, profile, flame, roadmap, and knowledge graph)
     * synchronously after a verified pre-sign-out cloud sync.
     */
    suspend fun wipeAllLocalDataAfterSignOut() {
        val appCtx = getApplication<Application>()
        prepareForSignOut()
        beginApplyingCloudSnapshot()
        try {
            withContext(Dispatchers.IO) {
                repository.clearAllLocalRecords()
                FlameManager.clearForOfflineState(appCtx)
                ProfileManager.clearForOfflineState(appCtx)
                RoadmapManager.clearForOfflineState(appCtx)
                XpCalculationEngine.clearForOfflineState(appCtx)
                KnowledgeGraphManager.clearForOfflineState(appCtx)
                listOf(
                    "strikepulse_profile_prefs",
                    "strikepulse_flame_prefs",
                    "strikepulse_roadmap_prefs",
                    "strikepulse_xp_engine_prefs",
                    "strikepulse_knowledge_graph_prefs",
                    "strikepulse_security_prefs"
                ).forEach { prefsName ->
                    runCatching {
                        appCtx.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                            .edit()
                            .clear()
                            .commit()
                    }
                }
            }
            _selectedStrikeId.value = null
            _personAId.value = null
            _personBId.value = null
            _focusedIndividualId.value = null
            _isDataEntryOpen.value = false
            isOfflineBlanked = !_isNetworkOnline.value && !isRobolectricRuntime()
            refreshLocalPreferencesIntoState()
            _cloudSyncStatus.value = CloudSyncStatus.Idle
        } finally {
            endApplyingCloudSnapshot()
        }
    }

    fun setAutoCloudSyncEnabled(enabled: Boolean) {
        if (!isCloudMutationAllowed()) return
        securityPrefs.isAutoCloudSyncEnabled = enabled
        isAutoCloudSyncEnabled.value = enabled
        viewModelScope.launch {
            val lang = currentLanguage.value
            val msg = if (enabled) {
                when (lang) {
                    "ar" -> "تم تفعيل المزامنة السحابية التلقائية"
                    "fr" -> "Synchronisation cloud automatique activée"
                    else -> "Automatic cloud sync enabled"
                }
            } else {
                when (lang) {
                    "ar" -> "تم إيقاف المزامنة السحابية التلقائية"
                    "fr" -> "Synchronisation cloud automatique désactivée"
                    else -> "Automatic cloud sync disabled"
                }
            }
            emitMessage(msg)
            if (enabled) {
                syncAllToCloud(silent = true)
            }
        }
    }

    fun syncAllToCloud(silent: Boolean = false) {
        if (!_isNetworkOnline.value || isOfflineBlanked) {
            if (!silent) {
                viewModelScope.launch { emitMessage(offlineModeErrorMessage(currentLanguage.value)) }
            }
            return
        }
        val repo = cloudRepository ?: return
        if (repo.currentUidOrNull() == null) {
            if (!silent) {
                viewModelScope.launch {
                    val msg = when (currentLanguage.value) {
                        "ar" -> "يرجى تسجيل الدخول بحساب Google أولاً للمزامنة."
                        "fr" -> "Veuillez d'abord vous connecter avec Google."
                        else -> "Please sign in with Google first to sync."
                    }
                    emitMessage(msg)
                }
            }
            return
        }
        manualCloudSyncJob?.cancel()
        manualCloudSyncJob = viewModelScope.launch {
            try {
                _cloudSyncStatus.value = CloudSyncStatus.Syncing(
                    when (currentLanguage.value) {
                        "ar" -> "جاري رفع البيانات إلى سحابة Firebase…"
                        "fr" -> "Envoi vers Firebase Cloud…"
                        else -> "Uploading to Firebase Cloud…"
                    }
                )
                val result = repo.pushFullBackupToCloud(repository, currentLanguage.value)
                if (result.success) {
                    lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                    clearPendingCloudRetries()
                    val ts = securityPrefs.lastCloudSyncAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                    lastCloudSyncAtMillis.value = ts
                    _cloudSyncStatus.value = CloudSyncStatus.Synced(
                        syncedAtMillis = ts,
                        individualsCount = result.individualsCount,
                        strikeEventsCount = result.strikeEventsCount,
                        message = result.message
                    )
                } else {
                    _cloudSyncStatus.value = CloudSyncStatus.Error(result.message)
                }
                if (!silent && result.message.isNotBlank()) {
                    emitMessage(result.message)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w("IndividualViewModel", "syncAllToCloud failed", t)
                val errMsg = t.localizedMessage ?: "Cloud sync error"
                _cloudSyncStatus.value = CloudSyncStatus.Error(errMsg)
                if (!silent) {
                    emitMessage(errMsg)
                }
            }
        }
    }

    fun restoreFromCloud(replaceExisting: Boolean = false) {
        if (!_isNetworkOnline.value) {
            viewModelScope.launch { emitMessage(offlineModeErrorMessage(currentLanguage.value)) }
            return
        }
        val repo = cloudRepository ?: return
        if (repo.currentUidOrNull() == null) {
            viewModelScope.launch {
                val msg = when (currentLanguage.value) {
                    "ar" -> "يرجى تسجيل الدخول بحساب Google أولاً للاستعادة."
                    "fr" -> "Veuillez d'abord vous connecter avec Google."
                    else -> "Please sign in with Google first to restore."
                }
                emitMessage(msg)
            }
            return
        }
        manualCloudRestoreJob?.cancel()
        manualCloudRestoreJob = viewModelScope.launch {
            beginApplyingCloudSnapshot()
            try {
                _cloudSyncStatus.value = CloudSyncStatus.Syncing(
                    when (currentLanguage.value) {
                        "ar" -> "جاري الاستعادة من سحابة Firebase…"
                        "fr" -> "Restauration depuis Firebase Cloud…"
                        else -> "Restoring from Firebase Cloud…"
                    }
                )
                suppressCloudAutoSyncUntilMillis = System.currentTimeMillis() + 3_500L
                val result = repo.pullFullBackupFromCloud(repository, replaceExisting, currentLanguage.value)
                if (result.success) {
                    isOfflineBlanked = false
                    if (result.restoredFromCloud) {
                        suppressCloudAutoSyncUntilMillis = System.currentTimeMillis() + 3_500L
                        refreshLocalPreferencesIntoState()
                        withContext(Dispatchers.IO) {
                            syncTelemetryWithEngine(
                                recalculateExactIfDated = false,
                                triggerReasonAr = "مزامنة بعد الاستعادة السحابية",
                                triggerReasonEn = "Sync after cloud restore"
                            )
                        }
                    }
                    val ts = securityPrefs.lastCloudSyncAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                    lastCloudSyncAtMillis.value = ts
                    _cloudSyncStatus.value = CloudSyncStatus.Synced(
                        syncedAtMillis = ts,
                        individualsCount = result.individualsCount,
                        strikeEventsCount = result.strikeEventsCount,
                        message = result.message
                    )
                } else {
                    _cloudSyncStatus.value = CloudSyncStatus.Error(result.message)
                }
                if (result.message.isNotBlank()) {
                    emitMessage(result.message)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w("IndividualViewModel", "restoreFromCloud failed", t)
                val errMsg = t.localizedMessage ?: "Cloud restore error"
                _cloudSyncStatus.value = CloudSyncStatus.Error(errMsg)
                emitMessage(errMsg)
            } finally {
                endApplyingCloudSnapshot()
            }
        }
    }

    private fun scheduleSubsystemsCloudSync() {
        val repo = cloudRepository ?: return
        if (isSigningOutSession || isApplyingCloudSnapshot || isOfflineBlanked || !_isNetworkOnline.value) return
        if (System.currentTimeMillis() < suppressCloudAutoSyncUntilMillis) return
        if (!isAutoCloudSyncEnabled.value || repo.currentUidOrNull() == null) return
        cloudSubsystemsDebounceJob?.cancel()
        cloudSubsystemsDebounceJob = viewModelScope.launch {
            try {
                delay(1500L)
                if (isSigningOutSession || isApplyingCloudSnapshot || isOfflineBlanked || !_isNetworkOnline.value || repo.currentUidOrNull() == null) return@launch
                val ok = repo.pushAllSubsystemsToCloud()
                if (ok) {
                    lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                    securityPrefs.lastCloudSyncAtMillis = lastLocalCloudWriteCompletedAtMillis
                    lastCloudSyncAtMillis.value = lastLocalCloudWriteCompletedAtMillis
                    _cloudSyncStatus.value = CloudSyncStatus.Synced(syncedAtMillis = lastCloudSyncAtMillis.value)
                } else {
                    enqueueCloudRetry(subsystemsDirty = true)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w("IndividualViewModel", "scheduleSubsystemsCloudSync failed", t)
                enqueueCloudRetry(subsystemsDirty = true)
            }
        }
    }

    private fun syncIndividualToCloudAsync(individualId: Long) {
        val repo = cloudRepository ?: return
        if (isSigningOutSession || isApplyingCloudSnapshot || isOfflineBlanked || !_isNetworkOnline.value) return
        if (!isAutoCloudSyncEnabled.value || repo.currentUidOrNull() == null || individualId <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (isSigningOutSession || isOfflineBlanked || !_isNetworkOnline.value) return@launch
                val ind = repository.getIndividualById(individualId) ?: return@launch
                val ok = repo.upsertIndividual(ind)
                if (ok) {
                    lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                } else {
                    enqueueCloudRetry(individualIds = listOf(individualId))
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w("IndividualViewModel", "syncIndividualToCloudAsync failed", t)
                enqueueCloudRetry(individualIds = listOf(individualId))
            }
        }
    }

    private fun syncStrikeEventAndPersonAsync(individualId: Long, eventId: Long) {
        val repo = cloudRepository ?: return
        if (isSigningOutSession || isApplyingCloudSnapshot || isOfflineBlanked || !_isNetworkOnline.value) return
        if (!isAutoCloudSyncEnabled.value || repo.currentUidOrNull() == null) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (isSigningOutSession || isOfflineBlanked || !_isNetworkOnline.value) return@launch
                val ind = repository.getIndividualById(individualId)
                val events = if (eventId > 0L) {
                    repository.getEventsForIndividualList(individualId)
                        .filter { it.id == eventId || it.timestamp >= System.currentTimeMillis() - 10_000L }
                } else {
                    emptyList()
                }
                val ok = repo.upsertBatch(
                    individuals = listOfNotNull(ind),
                    strikeEvents = events
                )
                if (ok) {
                    lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                } else {
                    enqueueCloudRetry(
                        individualIds = listOfNotNull(ind?.id),
                        eventIds = events.map { it.id }
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w("IndividualViewModel", "syncStrikeEventAndPersonAsync failed", t)
                enqueueCloudRetry(
                    individualIds = listOf(individualId),
                    eventIds = listOf(eventId).filter { it > 0L }
                )
            }
        }
    }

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

    private val _sortOrder = MutableStateFlow(
        runCatching { SortOrder.valueOf(securityPrefs.recordsSortOrderName) }
            .getOrDefault(SortOrder.SCORE_DESC)
    )
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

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
    private val _selectedStrikeId = MutableStateFlow<Long?>(null)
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
    private val _personAId = MutableStateFlow<Long?>(null)
    val personAId: StateFlow<Long?> = _personAId.asStateFlow()

    private val _personBId = MutableStateFlow<Long?>(null)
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
    private val _isDataEntryOpen = MutableStateFlow(false)
    val isDataEntryOpen: StateFlow<Boolean> = _isDataEntryOpen.asStateFlow()

    private val _isSavingForm = MutableStateFlow(false)
    val isSavingForm: StateFlow<Boolean> = _isSavingForm.asStateFlow()

    // Data Entry Form State
    var editingId: Long? = null
        private set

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
    private val _isSLegacyManual = MutableStateFlow(false)
    val isSLegacyManual: StateFlow<Boolean> = _isSLegacyManual.asStateFlow()
    private val _isCLegacyManual = MutableStateFlow(false)
    val isCLegacyManual: StateFlow<Boolean> = _isCLegacyManual.asStateFlow()
    private val _isFLegacyManual = MutableStateFlow(false)
    val isFLegacyManual: StateFlow<Boolean> = _isFLegacyManual.asStateFlow()
    val formError = MutableStateFlow<String?>(null)
    val formFirstStrikeLat = MutableStateFlow<Double?>(null)
    val formFirstStrikeLng = MutableStateFlow<Double?>(null)
    val formFirstStrikePlaceName = MutableStateFlow("")

    private val _focusedIndividualId = MutableStateFlow<Long?>(null)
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
    private val _currentLanguage = MutableStateFlow(securityPrefs.selectedLanguage)
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    private val _themeMode = MutableStateFlow(securityPrefs.themeMode)
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _liquidGlassConfig = MutableStateFlow(securityPrefs.liquidGlassConfig)
    val liquidGlassConfig: StateFlow<LiquidGlassConfig> = _liquidGlassConfig.asStateFlow()

    // Flame System State
    val flameScore: StateFlow<Double> = FlameManager.flameScore
    val flameLogs: StateFlow<List<FlameLogEntry>> = FlameManager.flameLogs
    val isStreakShieldActive: StateFlow<Boolean> = FlameManager.isStreakShieldActive
    val activeShieldExpiresAt: StateFlow<Long?> = FlameManager.activeShieldExpiresAt
    val activeShieldType: StateFlow<com.example.data.flame.ActiveShieldType> = FlameManager.activeShieldType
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

    fun getRemainingPoolCount(period: com.example.data.roadmap.TaskPeriod): Int {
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
                ProfileManager.equippedTitle.drop(1),
                ProfileManager.equippedFrameTitle.drop(1),
                ProfileManager.unlockedAvatarIds.drop(1),
                ProfileManager.unlockedTitleIds.drop(1),
                ProfileManager.pulseElixirUsesLeft.drop(1),
                ProfileManager.shadowSerumExpiresAt.drop(1),
                ProfileManager.gabrielDropletCount.drop(1),
                ProfileManager.cryoInfusionCount.drop(1),
                ProfileManager.hasCryoBuffArmed.drop(1),
                ProfileManager.eternalRebirthCount.drop(1),
                ProfileManager.hasRebirthImmunity.drop(1)
            ).collect {
                scheduleSubsystemsCloudSync()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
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

    private suspend fun syncTelemetryWithEngine(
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

    private suspend fun evaluateMapAndStrikeSpecialFrames(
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

    /**
     * "Deflame" Button: Decreases the total Flame score by [points] (default 3.0) plus any active Pulse Elixir (+5.0).
     */
    fun deflame(points: Double = 3.0) {
        if (!isCloudMutationAllowed()) return
        if (FlameManager.flameScore.value <= 0.0) {
            viewModelScope.launch {
                val msg = when (currentLanguage.value) {
                    "ar" -> "نقاط الشعلة وصلت بالفعل إلى 0.0"
                    "fr" -> "Le score de flamme est déjà à 0.0"
                    else -> "Flame score is already at 0.0"
                }
                emitMessage(msg)
            }
            return
        }
        val pulseBonus = if (ProfileManager.pulseElixirUsesLeft.value > 0) 5.0 else 0.0
        val effectivePoints = (points + pulseBonus).coerceAtLeast(0.1)
        val newScore = FlameManager.deflame(getApplication(), points)
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val formatted = if (effectivePoints % 1.0 == 0.0) {
                "${effectivePoints.toInt()}"
            } else {
                String.format(Locale.US, "%.1f", effectivePoints)
            }
            val msg = when (currentLanguage.value) {
                "ar" -> "تم خفض الشعلة (-$formatted): ${String.format(Locale.US, "%.1f", newScore)}"
                "fr" -> "Déflamme (-$formatted pts) : ${String.format(Locale.US, "%.1f", newScore)}"
                else -> "Deflame (-$formatted pts): ${String.format(Locale.US, "%.1f", newScore)}"
            }
            emitMessage(msg)
        }
    }

    /**
     * Saves the deduction value used on subsequent taps of the "Girl" button without immediately deducting points.
     */
    fun setGirlDeductionPoints(points: Double) {
        if (!isCloudMutationAllowed()) return
        val saved = FlameManager.setGirlDeductionPoints(getApplication(), points)
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val formatted = if (saved % 1.0 == 0.0) "${saved.toInt()}" else String.format(Locale.US, "%.1f", saved)
            val msg = when (currentLanguage.value) {
                "ar" -> "تم تحديث خصم Girl إلى (-$formatted) للضغطة القادمة"
                "fr" -> "Déduction Girl mise à jour (-$formatted pts) pour le prochain appui"
                else -> "Girl deduction updated (-$formatted pts) for next tap"
            }
            emitMessage(msg)
        }
    }

    /**
     * "Girl" Button: Decreases the total Flame score by [points] (defaults to saved girlDeductionPoints).
     */
    fun girl(points: Double? = null) {
        if (!isCloudMutationAllowed()) return
        if (FlameManager.flameScore.value <= 0.0) {
            viewModelScope.launch {
                val msg = when (currentLanguage.value) {
                    "ar" -> "نقاط الشعلة وصلت بالفعل إلى 0.0"
                    "fr" -> "Le score de flamme est déjà à 0.0"
                    else -> "Flame score is already at 0.0"
                }
                emitMessage(msg)
            }
            return
        }
        val resolvedPoints = (points ?: FlameManager.girlDeductionPoints.value).coerceAtLeast(0.1)
        val newScore = FlameManager.girl(getApplication(), resolvedPoints)
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val formatted = if (resolvedPoints % 1.0 == 0.0) {
                "${resolvedPoints.toInt()}"
            } else {
                String.format(Locale.US, "%.1f", resolvedPoints)
            }
            val msg = when (currentLanguage.value) {
                "ar" -> "تبريد Girl (-$formatted): ${String.format(Locale.US, "%.1f", newScore)}"
                "fr" -> "Action Girl (-$formatted pts) : ${String.format(Locale.US, "%.1f", newScore)}"
                else -> "Girl cooldown (-$formatted pts): ${String.format(Locale.US, "%.1f", newScore)}"
            }
            emitMessage(msg)
        }
    }

    fun startFlameSimulation() {
        FlameManager.beginSimulation(getApplication())
    }

    fun previewFlameSimulation(score: Double) {
        FlameManager.previewSimulatedScore(getApplication(), score)
    }

    fun endFlameSimulation() {
        FlameManager.endSimulation(getApplication())
    }

    fun updateSourceGProfile(profile: SourceGProfile) {
        if (!isCloudMutationAllowed()) return
        val saved = KnowledgeGraphManager.updateSourceG(getApplication(), profile)
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val label = saved.displayName(currentLanguage.value == "ar")
            val msg = when (currentLanguage.value) {
                "ar" -> "تم حفظ معلومات $label"
                "fr" -> "Informations de $label enregistrées"
                else -> "Saved $label info"
            }
            emitMessage(msg)
        }
    }

    fun addKnowledgeGraphLink(
        striker: Individual,
        receiver: Individual,
        label: String = "",
        strikeWeight: Int = 1
    ): Boolean {
        if (!isCloudMutationAllowed()) return false
        if (!KnowledgeGraphManager.canLinkIndividuals(striker, receiver)) {
            viewModelScope.launch {
                val msg = when (currentLanguage.value) {
                    "ar" -> "اختر شخصين مختلفين لإنشاء الرابط"
                    "fr" -> "Sélectionnez deux personnes distinctes pour créer un lien"
                    else -> "Select two distinct individuals to create a link"
                }
                emitMessage(msg)
            }
            return false
        }
        val link = KnowledgeGraphManager.addOrUpdateLink(
            context = getApplication(),
            striker = striker,
            receiver = receiver,
            label = label,
            strikeWeight = strikeWeight
        ) ?: return false
        scheduleSubsystemsCloudSync()
        val sameCat = KnowledgeGraphManager.isSameCategory(striker.type, receiver.type)
        viewModelScope.launch {
            val msg = if (sameCat) {
                when (currentLanguage.value) {
                    "ar" -> "تم ربط ${striker.fullName} ↔ ${receiver.fullName} (${striker.type}) ×${link.strikeWeight}"
                    "fr" -> "${striker.fullName} ↔ ${receiver.fullName} (${striker.type}) ×${link.strikeWeight}"
                    else -> "Linked ${striker.fullName} ↔ ${receiver.fullName} (${striker.type}) ×${link.strikeWeight}"
                }
            } else {
                when (currentLanguage.value) {
                    "ar" -> "تم ربط ${striker.fullName} ← ${receiver.fullName} (×${link.strikeWeight})"
                    "fr" -> "${striker.fullName} lié à ${receiver.fullName} (×${link.strikeWeight})"
                    else -> "Linked ${striker.fullName} → ${receiver.fullName} (×${link.strikeWeight})"
                }
            }
            emitMessage(msg)
        }
        return true
    }

    fun removeKnowledgeGraphLink(linkId: String) {
        if (!isCloudMutationAllowed()) return
        KnowledgeGraphManager.removeLink(getApplication(), linkId)
        scheduleSubsystemsCloudSync()
    }

    fun addKnowledgeGraphDoubleStrike(
        strikerA: Individual,
        strikerB: Individual,
        targetG: Individual? = null,
        label: String = "",
        strikeCount: Int = 1
    ): Boolean {
        if (!isCloudMutationAllowed()) return false
        if (strikerA.id == strikerB.id) {
            viewModelScope.launch {
                val msg = when (currentLanguage.value) {
                    "ar" -> "اختر شخصين مختلفين لتسجيل الضربة المزدوجة"
                    "fr" -> "Sélectionnez deux personnes distinctes pour la double frappe"
                    else -> "Select two distinct strikers for a Double Strike"
                }
                emitMessage(msg)
            }
            return false
        }
        if (targetG != null && !KnowledgeGraphManager.isReceiverCategoryG(targetG.type)) {
            viewModelScope.launch {
                val msg = when (currentLanguage.value) {
                    "ar" -> "الهدف المستلم للضربة المزدوجة يجب أن يكون من فئة G أو G المصدر"
                    "fr" -> "La cible doit être de catégorie G ou G Source"
                    else -> "Double Strike target must be category G or Source G"
                }
                emitMessage(msg)
            }
            return false
        }
        if (targetG != null && (targetG.id == strikerA.id || targetG.id == strikerB.id)) {
            viewModelScope.launch {
                val msg = when (currentLanguage.value) {
                    "ar" -> "اختر مستقبلاً من فئة G مختلفاً عن الضاربين"
                    "fr" -> "Choisissez une cible G distincte des deux frappeurs"
                    else -> "Select a G receiver distinct from the two strikers"
                }
                emitMessage(msg)
            }
            return false
        }
        val created = KnowledgeGraphManager.addOrUpdateDoubleStrike(
            context = getApplication(),
            strikerA = strikerA,
            strikerB = strikerB,
            targetG = targetG,
            label = label,
            strikeCount = strikeCount
        ) ?: return false
        scheduleSubsystemsCloudSync()
        val targetName = targetG?.fullName
            ?: KnowledgeGraphManager.state.value.sourceG.displayName(currentLanguage.value == "ar")
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "ضربة مزدوجة: ${strikerA.fullName} ⚡ ${strikerB.fullName} ← $targetName (×${created.strikeCount})"
                "fr" -> "Double frappe : ${strikerA.fullName} ⚡ ${strikerB.fullName} → $targetName (×${created.strikeCount})"
                else -> "Double Strike: ${strikerA.fullName} ⚡ ${strikerB.fullName} → $targetName (×${created.strikeCount})"
            }
            emitMessage(msg)
        }
        return true
    }

    fun removeKnowledgeGraphDoubleStrike(doubleStrikeId: String) {
        if (!isCloudMutationAllowed()) return
        KnowledgeGraphManager.removeDoubleStrike(getApplication(), doubleStrikeId)
        scheduleSubsystemsCloudSync()
    }

    fun addKnowledgeGraphSwapStrike(
        personA: Individual,
        personB: Individual,
        label: String = "",
        strikeCount: Int = 1
    ): Boolean {
        if (!isCloudMutationAllowed()) return false
        if (personA.id == personB.id) {
            viewModelScope.launch {
                val msg = when (currentLanguage.value) {
                    "ar" -> "اختر شخصين مختلفين لتسجيل الضربتين المتبادلتين"
                    "fr" -> "Sélectionnez deux personnes distinctes pour un échange"
                    else -> "Select two distinct individuals for a mutual Swap"
                }
                emitMessage(msg)
            }
            return false
        }
        val created = KnowledgeGraphManager.addOrUpdateSwapStrike(
            context = getApplication(),
            personA = personA,
            personB = personB,
            label = label,
            strikeCount = strikeCount
        ) ?: return false
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "ضربتان متبادلتان: ${personA.fullName} ⇄ ${personB.fullName} (×${created.strikeCount})"
                "fr" -> "Échange : ${personA.fullName} ⇄ ${personB.fullName} (×${created.strikeCount})"
                else -> "Mutual Swap: ${personA.fullName} ⇄ ${personB.fullName} (×${created.strikeCount})"
            }
            emitMessage(msg)
        }
        return true
    }

    fun removeKnowledgeGraphSwapStrike(swapStrikeId: String) {
        if (!isCloudMutationAllowed()) return
        KnowledgeGraphManager.removeSwapStrike(getApplication(), swapStrikeId)
        scheduleSubsystemsCloudSync()
    }

    fun saveKnowledgeGraphNodePosition(nodeKey: String, x: Float, y: Float) {
        if (!isCloudMutationAllowed(emitBlockedMessage = false)) return
        KnowledgeGraphManager.saveNodePosition(getApplication(), nodeKey, x, y)
    }

    fun setFlameScore(score: Double) {
        if (FlameManager.isSimulating.value) {
            FlameManager.previewSimulatedScore(getApplication(), score)
            return
        }
        if (!isCloudMutationAllowed()) return
        val label = if (currentLanguage.value == "ar") "محاكي النقاط التفاعلي" else "Interactive Score Simulator"
        FlameManager.setScore(getApplication(), score, "SIMULATION", label)
        scheduleSubsystemsCloudSync()
    }

    fun clearFlameLogs() {
        if (!isCloudMutationAllowed()) return
        FlameManager.clearLogs(getApplication())
        scheduleSubsystemsCloudSync()
    }

    fun getStreakStartDate(): String? {
        return FlameManager.getStreakStartDate(getApplication())
    }

    fun getStreakEndDate(): String? {
        return FlameManager.getStreakEndDate(getApplication())
    }

    fun getSavedGirlPerMonth(): Int {
        return FlameManager.getSavedGirlPerMonth(getApplication())
    }

    fun getSavedDeflamePerMonth(): Int {
        return FlameManager.getSavedDeflamePerMonth(getApplication())
    }

    fun getSavedRecalculationConfig(): com.example.data.flame.StreakRecalculationConfig {
        return FlameManager.getSavedRecalculationConfig(getApplication())
    }

    fun previewStartDateRecalculation(
        startDateStr: String,
        girlPerMonth: Int = 0,
        deflamePerMonth: Int = 0,
        endDateStr: String? = null,
        inactivityRange: com.example.data.flame.DateRangeConfig? = null,
        strikesRange: com.example.data.flame.DateRangeConfig? = null,
        girlRange: com.example.data.flame.DateRangeConfig? = null,
        deflameRange: com.example.data.flame.DateRangeConfig? = null,
        girlDeductionPerPress: Double = girlDeductionPoints.value
    ): com.example.data.flame.FlameRecalculationResult {
        val eventsForCalc = allStrikeEventsUnlimited.value.ifEmpty { allStrikeEvents.value }
        return FlameManager.previewRecalculation(
            startDateStr = startDateStr,
            strikeEvents = eventsForCalc,
            girlPerMonth = girlPerMonth,
            deflamePerMonth = deflamePerMonth,
            endDateStr = endDateStr,
            inactivityRange = inactivityRange,
            strikesRange = strikesRange,
            girlRange = girlRange,
            deflameRange = deflameRange,
            individuals = allIndividuals.value,
            girlDeductionPerPress = girlDeductionPerPress
        )
    }

    fun recalculateFlameScoreFromStartDate(
        startDateStr: String,
        girlPerMonth: Int = 0,
        deflamePerMonth: Int = 0,
        endDateStr: String? = null,
        inactivityRange: com.example.data.flame.DateRangeConfig? = null,
        strikesRange: com.example.data.flame.DateRangeConfig? = null,
        girlRange: com.example.data.flame.DateRangeConfig? = null,
        deflameRange: com.example.data.flame.DateRangeConfig? = null,
        girlDeductionPerPress: Double = girlDeductionPoints.value
    ): com.example.data.flame.FlameRecalculationResult {
        if (!isCloudMutationAllowed()) {
            return previewStartDateRecalculation(
                startDateStr, girlPerMonth, deflamePerMonth, endDateStr,
                inactivityRange, strikesRange, girlRange, deflameRange, girlDeductionPerPress
            )
        }
        val eventsForCalc = allStrikeEventsUnlimited.value.ifEmpty { allStrikeEvents.value }
        val result = FlameManager.recalculateFromStartDate(
            context = getApplication(),
            startDateStr = startDateStr,
            strikeEvents = eventsForCalc,
            lang = currentLanguage.value,
            girlPerMonth = girlPerMonth,
            deflamePerMonth = deflamePerMonth,
            endDateStr = endDateStr,
            inactivityRange = inactivityRange,
            strikesRange = strikesRange,
            girlRange = girlRange,
            deflameRange = deflameRange,
            individuals = allIndividuals.value,
            girlDeductionPerPress = girlDeductionPerPress
        )
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                XpCalculationEngine.syncRetroactiveTelemetry(
                    context = getApplication(),
                    trackingStartDate = result.startDate,
                    flameLogs = FlameManager.flameLogs.value,
                    strikeEvents = repository.getAllStrikeEventsList(),
                    individuals = repository.getAllIndividualsList(),
                    recalculateExact = true,
                    trackingEndDate = endDateStr?.takeIf { it.isNotBlank() }?.let { result.endDate },
                    strikesStartDate = result.strikesStartDate,
                    strikesEndDate = if (strikesRange?.isCustom == true) result.strikesEndDate else endDateStr?.takeIf { it.isNotBlank() }?.let { result.endDate },
                    girlStartDate = result.girlStartDate,
                    girlEndDate = result.girlEndDate,
                    deflameStartDate = result.deflameStartDate,
                    deflameEndDate = result.deflameEndDate,
                    includeAllHistoricalStrikes = (strikesRange?.isCustom != true),
                    includeAllIndividuals = true,
                    triggerReasonAr = "إعادة حساب تواريخ ومعدلات الشعلة",
                    triggerReasonEn = "Flame streak dates & rates recalculation"
                )
            }
            scheduleSubsystemsCloudSync()
            val formattedScore = if (result.resultingScore % 1.0 == 0.0) "${result.resultingScore.toInt()}" else String.format(Locale.US, "%.1f", result.resultingScore)
            val msg = when (currentLanguage.value) {
                "ar" -> buildString {
                    append("تمت إعادة حساب نقاط الشعلة بنجاح: $formattedScore نقطة (+${result.inactivityPointsAdded.toInt()} خمول، -${String.format(Locale.US, "%.1f", result.totalDeductions)} سترايك")
                    if (result.girlPressesCount > 0) append("، -${result.girlPointsDeducted.toInt()} Girl [×${result.girlPressesCount}]")
                    if (result.deflamePressesCount > 0) append("، -${result.deflamePointsDeducted.toInt()} Deflame [×${result.deflamePressesCount}]")
                    append(")")
                }
                "fr" -> "Score recalculé avec succès : $formattedScore pts"
                else -> buildString {
                    append("Flame score recalculated: $formattedScore pts (+${result.inactivityPointsAdded.toInt()} inactivity, -${String.format(Locale.US, "%.1f", result.totalDeductions)} strikes")
                    if (result.girlPressesCount > 0) append(", -${result.girlPointsDeducted.toInt()} Girl [×${result.girlPressesCount}]")
                    if (result.deflamePressesCount > 0) append(", -${result.deflamePointsDeducted.toInt()} Deflame [×${result.deflamePressesCount}]")
                    append(")")
                }
            }
            emitMessage(msg)
        }
        return result
    }

    fun activateManualShield() {
        if (!isCloudMutationAllowed()) return
        val success = FlameManager.activateManualShield(getApplication(), days = 3)
        if (success) scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            if (success) {
                val msg = when (currentLanguage.value) {
                    "ar" -> "تم تفعيل درع السلسلة بنجاح (3 أيام حماية)"
                    "fr" -> "Bouclier de série activé avec succès (3 jours)"
                    else -> "Streak Shield activated successfully (3 days protection)"
                }
                emitMessage(msg)
            }
        }
    }

    fun activate1DayShield() {
        if (!isCloudMutationAllowed()) return
        val success = FlameManager.activate1DayShield(getApplication())
        if (success) scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            if (success) {
                val msg = when (currentLanguage.value) {
                    "ar" -> "تم تفعيل درع 24 ساعة بنجاح"
                    "fr" -> "Bouclier 24h activé avec succès"
                    else -> "24h Shield activated successfully"
                }
                emitMessage(msg)
            }
        }
    }

    fun activate48hShield() {
        if (!isCloudMutationAllowed()) return
        val success = FlameManager.activate48hShield(getApplication())
        if (success) scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            if (success) {
                val msg = when (currentLanguage.value) {
                    "ar" -> "تم تفعيل درع 48 ساعة بنجاح"
                    "fr" -> "Bouclier 48h activé avec succès"
                    else -> "48h Shield activated successfully"
                }
                emitMessage(msg)
            }
        }
    }

    fun hardResetAllTaskCompletionStates() {
        if (!isCloudMutationAllowed()) return
        RoadmapManager.hardResetAllTaskCompletionStates(getApplication())
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "تم تصفير وإعادة ضبط كافة حالات إنجاز المهام بنجاح! ⚡"
                "fr" -> "Toutes les missions ont été réinitialisées avec succès ! ⚡"
                else -> "All task completion states have been hard-reset! ⚡"
            }
            emitMessage(msg)
        }
    }

    fun grant1DayShield(count: Int = 1) {
        if (!isCloudMutationAllowed()) return
        val newCount = FlameManager.grant1DayShield(getApplication(), count)
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "تمت إضافة درع 1 يوم إلى مخزونك (المتوفر: $newCount)"
                "fr" -> "Bouclier 1 jour ajouté à votre inventaire (Dispo : $newCount)"
                else -> "1-Day Shield added to your inventory (Available: $newCount)"
            }
            emitMessage(msg)
        }
    }

    fun setStreakShieldActive(active: Boolean) {
        if (!isCloudMutationAllowed()) return
        FlameManager.setStreakShieldActive(getApplication(), active)
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> if (active) "تم تفعيل درع السلسلة (إيقاف الخمول مؤقتاً)" else "تم إلغاء درع السلسلة (استئناف الخمول)"
                "fr" -> if (active) "Bouclier de série activé (pause inactivité)" else "Bouclier de série désactivé"
                else -> if (active) "Streak Shield Activated (Inactivity paused)" else "Streak Shield Deactivated"
            }
            emitMessage(msg)
        }
    }

    fun refreshTaskCycles() {
        if (isOfflineBlanked || !_isNetworkOnline.value) return
        RoadmapManager.refreshCyclesIfNeeded(getApplication())
    }

    // 500-Station Wavy Roadmap & Task Actions
    fun claimStation(stationId: Int) {
        if (!isCloudMutationAllowed()) return
        val reward = RoadmapManager.claimStationReward(getApplication(), stationId)
        if (reward != null) {
            scheduleSubsystemsCloudSync()
            val lang = currentLanguage.value
            val localizedTitle = reward.getLocalizedTitle(lang)
            viewModelScope.launch {
                val msg = when (lang) {
                    "ar" -> "تم جني مكافأة المحطة $stationId: $localizedTitle"
                    "fr" -> "Récompense de la station $stationId réclamée : $localizedTitle"
                    else -> "Station $stationId Reward Claimed: $localizedTitle"
                }
                emitMessage(msg)
            }
        }
    }

    fun claimTaskReward(taskId: String) {
        if (!isCloudMutationAllowed()) return
        val success = RoadmapManager.claimTaskReward(getApplication(), taskId)
        if (success) {
            scheduleSubsystemsCloudSync()
            viewModelScope.launch {
                val msg = when (currentLanguage.value) {
                    "ar" -> "تم جمع مكافأة المهمة وإضافة نقاط الـ XP بنجاح! ⚡"
                    "fr" -> "Récompense collectée et XP ajouté avec succès ! ⚡"
                    else -> "Task reward collected and XP awarded! ⚡"
                }
                emitMessage(msg)
            }
        }
    }

    fun completeTask(taskId: String) {
        if (!isCloudMutationAllowed()) return
        val success = RoadmapManager.completeTask(getApplication(), taskId)
        if (success) {
            scheduleSubsystemsCloudSync()
            viewModelScope.launch {
                val msg = when (currentLanguage.value) {
                    "ar" -> "تم إنجاز المهمة وحصد نقاط الـ XP بنجاح! ⚡"
                    "fr" -> "Mission accomplie et XP récolté avec succès ! ⚡"
                    else -> "Task Completed and XP awarded successfully! ⚡"
                }
                emitMessage(msg)
            }
        }
    }

    fun toggleTaskCompletionLedger(taskId: String) {
        if (!isCloudMutationAllowed()) return
        val newCompletedState = RoadmapManager.toggleTaskCompletionPreservingXp(getApplication(), taskId)
        if (newCompletedState != null) {
            scheduleSubsystemsCloudSync()
            viewModelScope.launch {
                val msg = when (currentLanguage.value) {
                    "ar" -> if (newCompletedState) {
                        "تم تعيين المهمة كمنجزة مع الحفاظ الكامل على رصيد XP المكتسب ✓"
                    } else {
                        "تمت إعادة المهمة إلى غير منجزة مع بقاء كامل XP المكتسب محفوظاً ↺"
                    }
                    "fr" -> if (newCompletedState) {
                        "Mission marquée terminée (XP acquis conservé intact) ✓"
                    } else {
                        "Mission remise en attente (XP acquis conservé intact) ↺"
                    }
                    else -> if (newCompletedState) {
                        "Task marked completed (all earned XP kept intact) ✓"
                    } else {
                        "Task marked uncompleted (all earned XP kept intact) ↺"
                    }
                }
                emitMessage(msg)
            }
        }
    }

    fun useSkipKeyForTask(taskId: String) {
        if (!isCloudMutationAllowed()) return
        val allTasks = RoadmapManager.dailyTasks.value + RoadmapManager.weeklyTasks.value + RoadmapManager.monthlyTasks.value + RoadmapManager.yearlyTasks.value
        val task = allTasks.find { it.id == taskId }
        if (task != null && !task.canBeSkipped) {
            viewModelScope.launch {
                val msg = when (currentLanguage.value) {
                    "ar" -> "مهام الأبدية لا تقبل التجاوز بالمفاتيح! تتطلب إنجازاً فعلياً."
                    "fr" -> "Les missions éternelles ne peuvent pas être passées avec des clés !"
                    else -> "Eternal tasks cannot be skipped using keys! Real completion is required."
                }
                emitMessage(msg)
            }
            return
        }
        if (task != null && task.isLocked()) {
            viewModelScope.launch {
                val msg = when (currentLanguage.value) {
                    "ar" -> "هذه المهمة قيد الانتظار حتى موعد منح المهام الجديد"
                    "fr" -> "Cette mission attend le prochain cycle d'attribution"
                    else -> "This task is waiting for its next cycle unlock window"
                }
                emitMessage(msg)
            }
            return
        }

        val success = RoadmapManager.useSkipKeyForTask(getApplication(), taskId)
        if (success) scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            if (success) {
                val msg = when (currentLanguage.value) {
                    "ar" -> "تم استخدام مفتاح التجاوز وحصد نقاط الـ XP فورياً! 🔑"
                    "fr" -> "Clé de passe utilisée et XP récolté immédiatement ! 🔑"
                    else -> "Skip Key used and XP awarded instantly! 🔑"
                }
                emitMessage(msg)
            } else {
                val msg = when (currentLanguage.value) {
                    "ar" -> "لا تملك مفتاح تجاوز مناسباً لهذه المهمة"
                    "fr" -> "Aucune clé de passe correspondante disponible"
                    else -> "No suitable skip key available for this task"
                }
                emitMessage(msg)
            }
        }
    }

    fun addXp(amount: Int) {
        if (!isCloudMutationAllowed()) return
        RoadmapManager.addXp(getApplication(), amount)
        scheduleSubsystemsCloudSync()
    }

    // Security & Fingerprint Authentication Operations
    fun unlockWithFingerprint() {
        _isAppUnlocked.value = true
    }

    fun setFingerprintLockEnabled(enabled: Boolean) {
        securityPrefs.isFingerprintLockEnabled = enabled
        isFingerprintLockEnabled.value = enabled
        _isAppUnlocked.value = true
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val msg = if (enabled) {
                when (currentLanguage.value) {
                    "ar" -> "تم تفعيل قفل البصمة بنجاح"
                    "fr" -> "Verrouillage par empreinte activé avec succès"
                    else -> "Fingerprint authentication enabled"
                }
            } else {
                when (currentLanguage.value) {
                    "ar" -> "تم إلغاء قفل البصمة"
                    "fr" -> "Verrouillage par empreinte désactivé"
                    else -> "Fingerprint authentication disabled"
                }
            }
            emitMessage(msg)
        }
    }

    fun setScreenshotBlockingEnabled(enabled: Boolean) {
        securityPrefs.isScreenshotBlockingEnabled = enabled
        isScreenshotBlockingEnabled.value = enabled
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val msg = if (enabled) {
                when (currentLanguage.value) {
                    "ar" -> "تم تفعيل منع لقطات الشاشة"
                    "fr" -> "Blocage des captures d'écran activé"
                    else -> "Screenshot blocking enabled"
                }
            } else {
                when (currentLanguage.value) {
                    "ar" -> "تم تعطيل منع لقطات الشاشة"
                    "fr" -> "Blocage des captures d'écran désactivé"
                    else -> "Screenshot blocking disabled"
                }
            }
            emitMessage(msg)
        }
    }

    fun notifyMessage(msg: String) {
        viewModelScope.launch {
            emitMessage(msg)
        }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        isHapticFeedbackEnabled.value = enabled
        securityPrefs.isHapticFeedbackEnabled = enabled
        scheduleSubsystemsCloudSync()
        val msg = if (enabled) {
            when (currentLanguage.value) {
                "ar" -> "تم تفعيل الاهتزاز اللمسي"
                "fr" -> "Retour haptique activé"
                else -> "Haptic feedback enabled"
            }
        } else {
            when (currentLanguage.value) {
                "ar" -> "تم تعطيل الاهتزاز اللمسي"
                "fr" -> "Retour haptique désactivé"
                else -> "Haptic feedback disabled"
            }
        }
        viewModelScope.launch {
            emitMessage(msg)
        }
    }

    // In-App Auto-Update Operations (GitHub Releases: charfeddine23/Obsidian)
    fun setAutoUpdateEnabled(enabled: Boolean) {
        isAutoUpdateEnabled.value = enabled
        securityPrefs.isAutoUpdateEnabled = enabled
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val msg = if (enabled) {
                when (currentLanguage.value) {
                    "ar" -> "تم تفعيل التحديث التلقائي من داخل التطبيق"
                    "fr" -> "Mise à jour automatique activée"
                    else -> "Automatic in-app updates enabled"
                }
            } else {
                when (currentLanguage.value) {
                    "ar" -> "تم تعطيل التحقق التلقائي من التحديثات"
                    "fr" -> "Mise à jour automatique désactivée"
                    else -> "Automatic update checks disabled"
                }
            }
            emitMessage(msg)
        }
    }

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

    fun cancelAppUpdateDownload() {
        AppUpdateManager.cancelDownload()
    }

    fun installAppUpdate(apkFile: File) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val compatibility = withContext(Dispatchers.IO) {
                AppUpdateManager.checkApkCompatibility(ctx, apkFile)
            }
            if (compatibility !is AppUpdateManager.ApkCompatibility.Compatible) {
                val msg = when (compatibility) {
                    is AppUpdateManager.ApkCompatibility.DifferentSignature -> when (currentLanguage.value) {
                        "ar" -> "لا يمكن التثبيت فوق النسخة القديمة لأن التحديث موقّع بمفتاح مختلف. احذف النسخة الحالية أولاً ثم ثبّت الجديدة."
                        "fr" -> "Mise à jour impossible : l'APK est signé avec une clé différente. Désinstallez d'abord l'ancienne version."
                        else -> "Cannot install over existing app: update APK is signed with a different key. Uninstall the old version first."
                    }
                    is AppUpdateManager.ApkCompatibility.LowerVersionCode -> when (currentLanguage.value) {
                        "ar" -> "لا يمكن التثبيت لأن رقم إصدار التحديث (${compatibility.apkCode}) أقدم من النسخة المثبّتة (${compatibility.installedCode})."
                        "fr" -> "Impossible d'installer : versionCode inférieur (${compatibility.apkCode} < ${compatibility.installedCode})."
                        else -> "Cannot downgrade: update versionCode (${compatibility.apkCode}) is lower than installed (${compatibility.installedCode})."
                    }
                    is AppUpdateManager.ApkCompatibility.PackageMismatch -> when (currentLanguage.value) {
                        "ar" -> "حزمة ملف التحديث (${compatibility.apkPackage}) لا تطابق التطبيق المثبّت."
                        "fr" -> "Le paquet de mise à jour (${compatibility.apkPackage}) ne correspond pas à l'application installée."
                        else -> "Update package (${compatibility.apkPackage}) does not match installed app."
                    }
                    is AppUpdateManager.ApkCompatibility.InvalidPackage -> when (currentLanguage.value) {
                        "ar" -> "ملف التحديث تالف أو غير صالح للتثبيت. أعد تنزيل التحديث."
                        "fr" -> "Le fichier APK de mise à jour est corrompu ou invalide. Téléchargez-le à nouveau."
                        else -> "Update APK file is corrupted or unreadable. Please download the update again."
                    }
                    is AppUpdateManager.ApkCompatibility.Compatible -> ""
                }
                if (msg.isNotBlank()) emitMessage(msg)
                return@launch
            }

            val launched = AppUpdateManager.installDownloadedApk(ctx, apkFile)
            if (!launched) {
                val msg = when (currentLanguage.value) {
                    "ar" -> "يرجى تفعيل إذن تثبيت التطبيقات ثم الضغط على «تثبيت التحديث الآن»"
                    "fr" -> "Veuillez autoriser l'installation d'applications puis réessayer"
                    else -> "Please allow installing apps from this source, then tap Install again"
                }
                emitMessage(msg)
            }
        }
    }

    fun dismissUpdatePrompt() {
        AppUpdateManager.dismissPrompt()
    }

    fun notifyContactImported(name: String, phone: String = "") {
        viewModelScope.launch {
            val msg = if (phone.isNotBlank()) {
                when (currentLanguage.value) {
                    "ar" -> "تم ربط جهة الاتصال: $name ($phone)"
                    "fr" -> "Contact lié : $name ($phone)"
                    else -> "Contact linked: $name ($phone)"
                }
            } else {
                when (currentLanguage.value) {
                    "ar" -> "تم استيراد جهة الاتصال: $name"
                    "fr" -> "Contact importé : $name"
                    else -> "Contact imported: $name"
                }
            }
            emitMessage(msg)
        }
    }

    fun lockApp() {
        if (isFingerprintLockEnabled.value) {
            _isAppUnlocked.value = false
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSearch() {
        _searchQuery.value = ""
    }

    fun setFilterType(type: String) {
        _filterType.value = type
    }

    fun setStatusFilter(filter: RecordStatusFilter) {
        _statusFilter.value = filter
    }

    fun resetFilters() {
        _searchQuery.value = ""
        _filterType.value = "ALL"
        _statusFilter.value = RecordStatusFilter.ALL
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
        securityPrefs.recordsSortOrderName = order.name
    }

    fun selectStrikeIndividual(id: Long) {
        _selectedStrikeId.value = id
    }

    fun selectPersonA(id: Long) {
        _personAId.value = id
    }

    fun selectPersonB(id: Long) {
        _personBId.value = id
    }

    fun swapComparisonPersons() {
        val a = _personAId.value
        val b = _personBId.value
        _personAId.value = b
        _personBId.value = a
    }

    fun recordStrikesWithLocation(
        id: Long,
        delta: Int = 1,
        isFirstStrike: Boolean = false,
        lat: Double? = null,
        lng: Double? = null,
        placeName: String = ""
    ) {
        if (!isCloudMutationAllowed()) return
        val lang = currentLanguage.value
        val validLat = lat?.takeIf { it.isFinite() && it in -90.0..90.0 }
        val validLng = lng?.takeIf { it.isFinite() && it in -180.0..180.0 }
        val cleanPlace = com.example.data.map.NominatimGeocoder.stripTifinagh(placeName)
        viewModelScope.launch {
            val target = repository.getIndividualById(id)
            val latestBefore = repository.getLatestStrikeDate()
            val eventId = repository.incrementStrike(
                id = id,
                delta = delta,
                isFirstStrike = isFirstStrike,
                lat = validLat,
                lng = validLng,
                placeName = cleanPlace
            )

            if (target != null) {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val strikesToday = repository.getEventsForDate(today)

                val result = FlameManager.onStrikeRegistered(
                    context = getApplication(),
                    strikeDate = today,
                    boost = target.boost,
                    personName = target.fullName,
                    latestDateBeforeInsert = latestBefore,
                    strikesToday = strikesToday,
                    strikeCount = delta
                )
                ProfileManager.recordMidnightWindowStrike(getApplication(), count = delta)
                evaluateMapAndStrikeSpecialFrames()

                if (result.penaltyDeducted > 0.0 || result.cryoBonusApplied > 0.0) {
                    val notesStr = buildString {
                        append("PENALTY:${result.penaltyDeducted}")
                        if (result.cryoBonusApplied > 0.0) {
                            append("|CRYO:${result.cryoBonusApplied}")
                        }
                        append("|RULE:${result.ruleApplied}")
                    }
                    repository.updateEventNotes(eventId, notesStr)
                }

                val typeTag = if (isFirstStrike) {
                    when (lang) {
                        "ar" -> "First Strike"
                        "fr" -> "Premier Strike"
                        else -> "First Strike"
                    }
                } else {
                    when (lang) {
                        "ar" -> "سترايك روتيني"
                        "fr" -> "Strike routinier"
                        else -> "Routine Strike"
                    }
                }
                val placeSuffix = if (validLat != null && validLng != null) {
                    " • ${cleanPlace.ifBlank { String.format(Locale.US, "%.4f, %.4f", validLat, validLng) }}"
                } else {
                    ""
                }

                val msg = when (result.ruleApplied) {
                    "DOUBLE_STRIKE" -> {
                        when (lang) {
                            "ar" -> "عقوبة الضربة المزدوجة! (-${String.format(Locale.US, "%.1f", result.penaltyDeducted)} نقطة) وفتح درع 3 أيام$placeSuffix"
                            "fr" -> "Pénalité Double Strike ! (-${String.format(Locale.US, "%.1f", result.penaltyDeducted)} pts) & Bouclier 3j débloqué$placeSuffix"
                            else -> "Double Strike Penalty! (-${String.format(Locale.US, "%.1f", result.penaltyDeducted)} pts) & 3-Day Shield unlocked$placeSuffix"
                        }
                    }
                    "MULTI_STRIKE_COMBO" -> {
                        when (lang) {
                            "ar" -> "كومبو ضربات متعددة! (-${String.format(Locale.US, "%.1f", result.penaltyDeducted)} نقطة) وتفعيل درع 7 أيام تلقائياً$placeSuffix"
                            "fr" -> "Combo Multi-Strikes ! (-${String.format(Locale.US, "%.1f", result.penaltyDeducted)} pts) & Bouclier 7j activé$placeSuffix"
                            else -> "Multi-Strike Combo! (-${String.format(Locale.US, "%.1f", result.penaltyDeducted)} pts) & 7-Day Shield auto-activated$placeSuffix"
                        }
                    }
                    "EXTREME_OVERLOAD" -> {
                        when (lang) {
                            "ar" -> "تحميل زائد أقصى! تم تصفير نقاط الشعلة إلى 0 وتجميد النار"
                            "fr" -> "Surcharge Extrême ! Score réinitialisé à 0 et flamme gelée"
                            else -> "Extreme System Overload! Flame score reset to 0 & flame frozen"
                        }
                    }
                    else -> when (lang) {
                        "ar" -> "تم تسجيل +$delta ($typeTag - ${target.fullName})$placeSuffix"
                        "fr" -> "Enregistré +$delta ($typeTag - ${target.fullName})$placeSuffix"
                        else -> "Recorded +$delta ($typeTag - ${target.fullName})$placeSuffix"
                    }
                }
                emitMessage(msg)
                syncStrikeEventAndPersonAsync(id, eventId)
                scheduleSubsystemsCloudSync()
            }
        }
    }

    fun addHistoricalYearEntry(year: Int, count: Int) {
        if (year !in 1950..2100 || count <= 0) return
        hasEditedHistoricalEntriesInForm = true
        val current = formHistoricalEntries.value.toMutableList()
        val existingIndex = current.indexOfFirst { it.first == year }
        if (existingIndex >= 0) {
            val updated = current[existingIndex].second + count
            current[existingIndex] = Pair(year, updated)
        } else {
            current.add(Pair(year, count))
        }
        formHistoricalEntries.value = current.sortedByDescending { it.first }
    }

    fun setHistoricalYearEntry(year: Int, count: Int) {
        if (year !in 1950..2100) return
        hasEditedHistoricalEntriesInForm = true
        val current = formHistoricalEntries.value.toMutableList()
        val existingIndex = current.indexOfFirst { it.first == year }
        if (count <= 0) {
            if (existingIndex >= 0) current.removeAt(existingIndex)
        } else if (existingIndex >= 0) {
            current[existingIndex] = Pair(year, count)
        } else {
            current.add(Pair(year, count))
        }
        formHistoricalEntries.value = current.sortedByDescending { it.first }
    }

    fun updateHistoricalYearEntry(oldYear: Int, newYear: Int, newCount: Int) {
        if (newYear !in 1950..2100) return
        hasEditedHistoricalEntriesInForm = true
        val current = formHistoricalEntries.value.toMutableList()
        current.removeAll { it.first == oldYear }
        if (newCount > 0) {
            val dupIdx = current.indexOfFirst { it.first == newYear }
            if (dupIdx >= 0) {
                current[dupIdx] = Pair(newYear, current[dupIdx].second + newCount)
            } else {
                current.add(Pair(newYear, newCount))
            }
        }
        formHistoricalEntries.value = current.sortedByDescending { it.first }
    }

    fun removeHistoricalYearEntry(index: Int) {
        val current = formHistoricalEntries.value.toMutableList()
        if (index in current.indices) {
            hasEditedHistoricalEntriesInForm = true
            current.removeAt(index)
            formHistoricalEntries.value = current
        }
    }

    suspend fun loadHistoricalStrikesByYear(individualId: Long): List<Pair<Int, Int>> {
        return withContext(Dispatchers.IO) {
            repository.getHistoricalStrikesByYear(individualId)
        }
    }

    fun saveHistoricalStrikesForPerson(
        individualId: Long,
        entries: List<Pair<Int, Int>>,
        onSuccess: () -> Unit = {}
    ) {
        if (!isCloudMutationAllowed()) return
        val lang = currentLanguage.value
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val appCtx = getApplication<Application>()
                    val oldHistTotal = repository.getHistoricalStrikesByYear(individualId).sumOf { it.second.coerceAtLeast(0) }
                    val newHistTotal = entries.filter { it.first in 1950..2100 && it.second > 0 }.sumOf { it.second }
                    val addedHistUnits = (newHistTotal - oldHistTotal).coerceAtLeast(0)
                    val personName = repository.getIndividualById(individualId)?.fullName
                    repository.replaceHistoricalStrikesForIndividual(individualId, entries, lang)
                    try {
                        if (addedHistUnits > 0 && XpCalculationEngine.isBaselineResetActive(appCtx)) {
                            XpCalculationEngine.onStrikeRecorded(appCtx, addedHistUnits, personName)
                            RoadmapManager.advanceEternalActionBy(appCtx, "STRIKE", addedHistUnits)
                        } else {
                            syncTelemetryWithEngine(
                                recalculateExactIfDated = false,
                                triggerPersonName = personName,
                                triggerReasonAr = if (addedHistUnits > 0) {
                                    "إضافة $addedHistUnits ضربة تاريخية سنوية"
                                } else {
                                    "تحديث سجل الضربات السنوية"
                                },
                                triggerReasonEn = if (addedHistUnits > 0) {
                                    "Added $addedHistUnits yearly historical strikes"
                                } else {
                                    "Updated yearly historical strikes"
                                }
                            )
                        }
                    } catch (e: Exception) {
                        Log.w("IndividualViewModel", "Telemetry sync skipped after historical strike update (${e.javaClass.simpleName})")
                    }
                }
                val msg = when (lang) {
                    "ar" -> "تم تحديث سجل الضربات السنوية وحفظه"
                    "fr" -> "Strikes historiques par année mis à jour"
                    else -> "Historical strikes by year saved"
                }
                emitMessage(msg)
                if (isAutoCloudSyncEnabled.value && cloudRepository?.currentUidOrNull() != null) {
                    syncAllToCloud(silent = true)
                }
                onSuccess()
            } catch (e: Exception) {
                val errMsg = when (lang) {
                    "ar" -> "تعذر حفظ الضربات التاريخية: ${e.localizedMessage ?: "خطأ غير متوقع"}"
                    "fr" -> "Impossible d'enregistrer les strikes historiques : ${e.localizedMessage ?: "Erreur"}"
                    else -> "Could not save historical strikes: ${e.localizedMessage ?: "Unexpected error"}"
                }
                emitMessage(errMsg)
            }
        }
    }

    private var formHistoricalBaselineForEdit: List<Pair<Int, Int>> = emptyList()
    private var hasEditedHistoricalEntriesInForm: Boolean = false

    fun openDataEntryForNew() {
        initFormForNew()
        _isDataEntryOpen.value = true
    }

    fun openDataEntryForEdit(individual: Individual) {
        initFormForEdit(individual)
        _isDataEntryOpen.value = true
    }

    fun closeDataEntry() {
        _isDataEntryOpen.value = false
    }

    fun toggleSButton(buttonLabel: String) {
        if (buttonLabel !in Individual.S_SCORE_BUTTONS) return
        _isSLegacyManual.value = false
        val updated = formSelectedSButtons.value.toMutableSet().apply {
            if (!add(buttonLabel)) remove(buttonLabel)
        }
        formSelectedSButtons.value = updated
        formSScore.value = updated.size.toString()
    }

    fun toggleCButton(buttonLabel: String) {
        if (buttonLabel !in Individual.C_SCORE_BUTTONS) return
        _isCLegacyManual.value = false
        val updated = formSelectedCButtons.value.toMutableSet().apply {
            if (!add(buttonLabel)) remove(buttonLabel)
        }
        formSelectedCButtons.value = updated
        formCScore.value = updated.size.toString()
    }

    fun toggleFButton(buttonLabel: String) {
        if (buttonLabel !in Individual.F_SCORE_BUTTONS) return
        _isFLegacyManual.value = false
        val updated = formSelectedFButtons.value.toMutableSet().apply {
            if (!add(buttonLabel)) remove(buttonLabel)
        }
        formSelectedFButtons.value = updated
        formFScore.value = updated.size.toString()
    }

    fun initFormForNew() {
        editingId = null
        formName.value = ""
        formPhoneNumber.value = ""
        formType.value = "M"
        formLength.value = "25.0"
        formWidth.value = "12.0"
        formDType.value = ""
        _isSLegacyManual.value = false
        _isCLegacyManual.value = false
        _isFLegacyManual.value = false
        formSelectedSButtons.value = emptySet()
        formSelectedCButtons.value = emptySet()
        formSelectedFButtons.value = emptySet()
        formSScore.value = "0"
        formFScore.value = "0"
        formCScore.value = "0"
        formError.value = null
        formFirstStrikeLat.value = null
        formFirstStrikeLng.value = null
        formFirstStrikePlaceName.value = ""
        hasEditedHistoricalEntriesInForm = false
        formHistoricalBaselineForEdit = emptyList()
        formHistoricalEntries.value = emptyList()
    }

    fun initFormForEdit(individual: Individual) {
        editingId = individual.id
        formName.value = individual.fullName
        formPhoneNumber.value = individual.phoneNumber
        formType.value = individual.type
        formLength.value = individual.length.toString()
        formWidth.value = individual.width.toString()
        formDType.value = individual.dType
        val parsedS = Individual.parseScoreTags(individual.sTags, Individual.S_SCORE_BUTTONS)
        val parsedC = Individual.parseScoreTags(individual.cTags, Individual.C_SCORE_BUTTONS)
        val parsedF = Individual.parseScoreTags(individual.fTags, Individual.F_SCORE_BUTTONS)
        val legacyS = parsedS.isEmpty() && individual.sScore > 0.0
        val legacyC = parsedC.isEmpty() && individual.cScore > 0.0
        val legacyF = parsedF.isEmpty() && individual.fScore > 0.0
        _isSLegacyManual.value = legacyS
        _isCLegacyManual.value = legacyC
        _isFLegacyManual.value = legacyF
        formSelectedSButtons.value = parsedS
        formSelectedCButtons.value = parsedC
        formSelectedFButtons.value = parsedF
        formSScore.value = if (legacyS) individual.sScore.toString() else parsedS.size.toString()
        formFScore.value = if (legacyF) individual.fScore.toString() else parsedF.size.toString()
        formCScore.value = if (legacyC) individual.cScore.toString() else parsedC.size.toString()
        formFirstStrikeLat.value = individual.firstStrikeLat
        formFirstStrikeLng.value = individual.firstStrikeLng
        formFirstStrikePlaceName.value = individual.firstStrikePlaceName
        formError.value = null
        hasEditedHistoricalEntriesInForm = false

        val quickFromSql = historicalStrikesByIndividual.value[individual.id].orEmpty()
        val quickSnapshot = if (quickFromSql.isNotEmpty()) {
            quickFromSql
        } else {
            allStrikeEvents.value
                .filter { it.individualId == individual.id && IndividualRepository.isHistoricalStrikeType(it.strikeType) }
                .groupBy { it.year }
                .mapValues { (_, rows) -> rows.sumOf { it.count.coerceAtLeast(1) } }
                .entries
                .filter { it.value > 0 }
                .sortedByDescending { it.key }
                .map { it.key to it.value }
        }
        formHistoricalBaselineForEdit = quickSnapshot
        formHistoricalEntries.value = quickSnapshot

        val targetId = individual.id
        viewModelScope.launch {
            val exactDbList = withContext(Dispatchers.IO) {
                repository.getHistoricalStrikesByYear(targetId)
            }
            if (editingId == targetId && !hasEditedHistoricalEntriesInForm) {
                formHistoricalBaselineForEdit = exactDbList
                formHistoricalEntries.value = exactDbList
            }
        }
    }

    fun saveCurrentForm(onSuccess: () -> Unit) {
        if (_isSavingForm.value) return
        if (!isCloudMutationAllowed()) return

        val lang = currentLanguage.value
        val name = formName.value.trim()
        val phone = formPhoneNumber.value.trim()
        if (name.isEmpty()) {
            formError.value = when (lang) {
                "ar" -> "الاسم واللقب حقل إلزامي."
                "fr" -> "Le nom complet est obligatoire."
                else -> "Full name is required."
            }
            return
        }

        val length = parseLocalizedDouble(formLength.value)
        val width = parseLocalizedDouble(formWidth.value)
        val s = parseLocalizedDouble(formSScore.value)
        val f = parseLocalizedDouble(formFScore.value)
        val c = parseLocalizedDouble(formCScore.value)

        if (length == null || length <= 0 || !length.isFinite() || width == null || width <= 0 || !width.isFinite()) {
            formError.value = when (lang) {
                "ar" -> "يجب إدخال أبعاد موجبة صحيحة."
                "fr" -> "Veuillez entrer des dimensions valides et positives."
                else -> "Please enter valid positive dimensions."
            }
            return
        }
        if (s == null || !s.isFinite() || f == null || !f.isFinite() || c == null || !c.isFinite()) {
            formError.value = when (lang) {
                "ar" -> "يرجى إدخال قيم صحيحة للدرجات (S, F, C)."
                "fr" -> "Veuillez entrer des scores valides (S, F, C)."
                else -> "Please enter valid score values (S, F, C)."
            }
            return
        }

        formError.value = null
        _isSavingForm.value = true

        val currentEditingId = editingId
        val isNewRecord = currentEditingId == null || currentEditingId == 0L
        val historicalSnapshot = formHistoricalEntries.value.toList()
        val historicalChanged = !isNewRecord &&
            (hasEditedHistoricalEntriesInForm || historicalSnapshot != formHistoricalBaselineForEdit)
        val historicalStrikesTotal = historicalSnapshot.sumOf { it.second.toLong().coerceAtLeast(0L) }
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val safeType = formType.value.takeIf { it in Individual.VALID_TYPES } ?: "M"
        val calculatedSize = Individual.calculateSize(length, width)
        val calculatedBoost = Individual.calculateBoost(s, f, c, calculatedSize)

        val existingStrikeCount = if (!isNewRecord) {
            allIndividuals.value.find { it.id == currentEditingId }?.strikeCount ?: 0
        } else {
            0
        }
        val effectiveStrikeCount = if (!isNewRecord) {
            existingStrikeCount
        } else {
            historicalStrikesTotal
        }

        val locLat = formFirstStrikeLat.value?.takeIf { it.isFinite() && it in -90.0..90.0 }
        val locLng = formFirstStrikeLng.value?.takeIf { it.isFinite() && it in -180.0..180.0 }
        val cleanPlace = com.example.data.map.NominatimGeocoder.stripTifinagh(formFirstStrikePlaceName.value)

        val individualToSave = Individual(
            id = currentEditingId ?: 0L,
            fullName = name,
            phoneNumber = phone,
            type = safeType,
            length = length,
            width = width,
            size = calculatedSize,
            sScore = s,
            fScore = f,
            cScore = c,
            boost = calculatedBoost,
            strikeCount = effectiveStrikeCount,
            firstStrikeLat = if (locLat != null && locLng != null) locLat else null,
            firstStrikeLng = if (locLat != null && locLng != null) locLng else null,
            firstStrikePlaceName = cleanPlace,
            sTags = if (_isSLegacyManual.value) "" else Individual.encodeScoreTags(
                formSelectedSButtons.value,
                Individual.S_SCORE_BUTTONS
            ),
            cTags = if (_isCLegacyManual.value) "" else Individual.encodeScoreTags(
                formSelectedCButtons.value,
                Individual.C_SCORE_BUTTONS
            ),
            fTags = if (_isFLegacyManual.value) "" else Individual.encodeScoreTags(
                formSelectedFButtons.value,
                Individual.F_SCORE_BUTTONS
            ),
            dType = formDType.value.trim().take(80)
        )

        viewModelScope.launch {
            try {
                var savedEffectiveId: Long? = null
                withContext(Dispatchers.IO) {
                    val activeEditingId = currentEditingId?.takeIf { !isNewRecord }
                    val preparedIndividual = if (activeEditingId != null) {
                        val dbPerson = repository.getIndividualById(activeEditingId)
                        if (dbPerson != null) {
                            individualToSave.copy(strikeCount = dbPerson.strikeCount)
                        } else {
                            individualToSave
                        }
                    } else {
                        individualToSave
                    }
                    val savedId = repository.save(preparedIndividual)
                    val effectiveId = activeEditingId ?: savedId
                    savedEffectiveId = effectiveId

                    val appCtx = getApplication<Application>()
                    val oldHistTotalForSave = if (activeEditingId != null && historicalChanged) {
                        repository.getHistoricalStrikesByYear(activeEditingId).sumOf { it.second.coerceAtLeast(0) }
                    } else {
                        0
                    }

                    if (isNewRecord) {
                        if (historicalSnapshot.isNotEmpty()) {
                            repository.recordHistoricalStrikes(effectiveId, historicalSnapshot, lang)
                        }
                    } else if (historicalChanged) {
                        repository.replaceHistoricalStrikesForIndividual(effectiveId, historicalSnapshot, lang)
                    }

                    if (isNewRecord) {
                        RoadmapManager.onActionOccurred(appCtx, "PERSON")
                        XpCalculationEngine.onNewPersonAdded(
                            context = appCtx,
                            size = preparedIndividual.size,
                            personName = preparedIndividual.fullName
                        )
                    } else {
                        XpCalculationEngine.excludeBaselinePersonIdIfResetActive(appCtx, effectiveId)
                    }

                    if ((isNewRecord && historicalSnapshot.isNotEmpty()) || historicalChanged) {
                        try {
                            val newHistTotal = historicalSnapshot.filter { it.first in 1950..2100 && it.second > 0 }.sumOf { it.second }
                            val addedHistUnits = (newHistTotal - oldHistTotalForSave).coerceAtLeast(0)
                            if (addedHistUnits > 0 && XpCalculationEngine.isBaselineResetActive(appCtx)) {
                                XpCalculationEngine.onStrikeRecorded(appCtx, addedHistUnits, preparedIndividual.fullName)
                                RoadmapManager.advanceEternalActionBy(appCtx, "STRIKE", addedHistUnits)
                            } else {
                                syncTelemetryWithEngine(
                                    recalculateExactIfDated = false,
                                    triggerPersonName = preparedIndividual.fullName,
                                    triggerReasonAr = if (isNewRecord) {
                                        "إضافة $addedHistUnits ضربة تاريخية مع الفرد الجديد"
                                    } else if (addedHistUnits > 0) {
                                        "إضافة $addedHistUnits ضربة تاريخية أثناء تعديل السجل"
                                    } else {
                                        "تحديث الضربات التاريخية للفرد"
                                    },
                                    triggerReasonEn = if (isNewRecord) {
                                        "Added $addedHistUnits historical strikes with new person"
                                    } else if (addedHistUnits > 0) {
                                        "Added $addedHistUnits historical strikes while editing record"
                                    } else {
                                        "Updated historical strikes for person"
                                    }
                                )
                            }
                        } catch (e: Exception) {
                            Log.w("IndividualViewModel", "Telemetry sync skipped after save (${e.javaClass.simpleName})")
                        }
                    }
                }

                val savedMsg = when (lang) {
                    "ar" -> "تم حفظ السجل بنجاح"
                    "fr" -> "Enregistrement sauvegardé avec succès"
                    else -> "Record saved successfully"
                }
                val savedId = savedEffectiveId ?: 0L
                emitMessage(savedMsg)
                _isDataEntryOpen.value = false
                if (!historicalChanged && savedId > 0L) {
                    syncIndividualToCloudAsync(savedId)
                    scheduleSubsystemsCloudSync()
                } else if (isAutoCloudSyncEnabled.value && cloudRepository?.currentUidOrNull() != null) {
                    syncAllToCloud(silent = true)
                }
                onSuccess()
            } catch (e: Exception) {
                formError.value = when (lang) {
                    "ar" -> "تعذر حفظ السجل: ${e.localizedMessage ?: "خطأ غير متوقع"}"
                    "fr" -> "Impossible d'enregistrer : ${e.localizedMessage ?: "Erreur inattendue"}"
                    else -> "Could not save record: ${e.localizedMessage ?: "Unexpected error"}"
                }
            } finally {
                _isSavingForm.value = false
            }
        }
    }

    fun deleteIndividual(individual: Individual) {
        if (!isCloudMutationAllowed()) return
        viewModelScope.launch {
            val eventIds = withContext(Dispatchers.IO) {
                repository.getEventsForIndividualList(individual.id).map { it.id }
            }
            repository.delete(individual)
            cloudRepository?.takeIf { isAutoCloudSyncEnabled.value && it.currentUidOrNull() != null }
                ?.let { repo ->
                    withContext(Dispatchers.IO) {
                        val ok = repo.deleteIndividualAndEvents(individual.id, eventIds)
                        if (ok) {
                            lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                        } else {
                            enqueueCloudRetry(deleteIndividualEvents = mapOf(individual.id to eventIds))
                        }
                    }
                }
            if (_selectedStrikeId.value == individual.id) {
                _selectedStrikeId.value = null
            }
            if (_personAId.value == individual.id) {
                _personAId.value = null
            }
            if (_personBId.value == individual.id) {
                _personBId.value = null
            }
            val msg = when (currentLanguage.value) {
                "ar" -> "تم حذف السجل وكافة الضربات المرتبطة به (${individual.fullName})"
                "fr" -> "Enregistrement et tous les strikes associés supprimés (${individual.fullName})"
                else -> "Record and all associated strikes deleted (${individual.fullName})"
            }
            emitMessage(msg)
        }
    }

    fun updatePersonFirstStrikeLocation(
        individualId: Long,
        lat: Double?,
        lng: Double?,
        placeName: String
    ) {
        if (!isCloudMutationAllowed()) return
        val lang = currentLanguage.value
        val validCoords = lat != null && lng != null && lat.isFinite() && lng.isFinite()
        val cleanPlace = com.example.data.map.NominatimGeocoder.stripTifinagh(placeName)
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.updateFirstStrikeLocation(
                    individualId = individualId,
                    lat = if (validCoords) lat else null,
                    lng = if (validCoords) lng else null,
                    placeName = if (validCoords) cleanPlace else ""
                )
                if (validCoords) {
                    evaluateMapAndStrikeSpecialFrames()
                }
            }
            syncIndividualToCloudAsync(individualId)
            val msg = if (validCoords) {
                when (lang) {
                    "ar" -> "تم حفظ موقع الضربة الأولى: ${cleanPlace.ifBlank { "%.4f, %.4f".format(Locale.US, lat, lng) }}"
                    "fr" -> "Lieu du premier strike enregistré : ${cleanPlace.ifBlank { "%.4f, %.4f".format(Locale.US, lat, lng) }}"
                    else -> "First-strike location saved: ${cleanPlace.ifBlank { "%.4f, %.4f".format(Locale.US, lat, lng) }}"
                }
            } else {
                when (lang) {
                    "ar" -> "تم مسح موقع الضربة الأولى"
                    "fr" -> "Lieu du premier strike effacé"
                    else -> "First-strike location cleared"
                }
            }
            emitMessage(msg)
        }
    }

    fun updateIndividualScoreCategory(
        individualId: Long,
        categoryKey: String,
        selectedButtons: Set<String>
    ) {
        if (!isCloudMutationAllowed()) return
        val lang = currentLanguage.value
        val key = categoryKey.uppercase(Locale.US)
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val existing = repository.getIndividualById(individualId) ?: return@withContext
                val updated = when (key) {
                    "S" -> {
                        val valid = selectedButtons.filter { it in Individual.S_SCORE_BUTTONS }.toSet()
                        existing.copy(
                            sScore = valid.size.toDouble(),
                            sTags = Individual.encodeScoreTags(valid, Individual.S_SCORE_BUTTONS)
                        )
                    }
                    "C" -> {
                        val valid = selectedButtons.filter { it in Individual.C_SCORE_BUTTONS }.toSet()
                        existing.copy(
                            cScore = valid.size.toDouble(),
                            cTags = Individual.encodeScoreTags(valid, Individual.C_SCORE_BUTTONS)
                        )
                    }
                    "F" -> {
                        val valid = selectedButtons.filter { it in Individual.F_SCORE_BUTTONS }.toSet()
                        existing.copy(
                            fScore = valid.size.toDouble(),
                            fTags = Individual.encodeScoreTags(valid, Individual.F_SCORE_BUTTONS)
                        )
                    }
                    else -> existing
                }
                repository.save(updated)
            }
            syncIndividualToCloudAsync(individualId)
            val msg = when (lang) {
                "ar" -> "تم تحديث نقاط الفئة $key بنجاح"
                "fr" -> "Score $key mis à jour"
                else -> "$key score updated"
            }
            emitMessage(msg)
        }
    }

    fun updateIndividualDimensions(
        individualId: Long,
        length: Double,
        width: Double,
        dType: String? = null
    ) {
        if (!isCloudMutationAllowed()) return
        if (!length.isFinite() || length <= 0.0 || !width.isFinite() || width <= 0.0) return
        val lang = currentLanguage.value
        val cleanedDType = dType?.trim()?.take(80)
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val existing = repository.getIndividualById(individualId) ?: return@withContext
                repository.save(
                    existing.copy(
                        length = length,
                        width = width,
                        dType = cleanedDType ?: existing.dType
                    )
                )
            }
            syncIndividualToCloudAsync(individualId)
            val msg = when (lang) {
                "ar" -> "تم تحديث الأبعاد وحساب الحجم وBOOST تلقائياً"
                "fr" -> "Dimensions et BOOST mis à jour"
                else -> "Dimensions and BOOST updated"
            }
            emitMessage(msg)
        }
    }

    fun updateIndividualPhone(
        individualId: Long,
        phoneNumber: String
    ) {
        if (!isCloudMutationAllowed()) return
        val lang = currentLanguage.value
        val cleaned = phoneNumber.trim()
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val existing = repository.getIndividualById(individualId) ?: return@withContext
                repository.save(existing.copy(phoneNumber = cleaned))
            }
            syncIndividualToCloudAsync(individualId)
            val msg = when {
                cleaned.isBlank() && lang == "ar" -> "تم مسح رقم الهاتف"
                cleaned.isBlank() && lang == "fr" -> "Numéro supprimé"
                cleaned.isBlank() -> "Phone number cleared"
                lang == "ar" -> "تم حفظ رقم الهاتف"
                lang == "fr" -> "Numéro enregistré"
                else -> "Phone number saved"
            }
            emitMessage(msg)
        }
    }

    fun updateStrikeEventLocation(
        eventId: Long,
        lat: Double?,
        lng: Double?,
        placeName: String,
        isFirstStrike: Boolean
    ) {
        if (!isCloudMutationAllowed()) return
        val lang = currentLanguage.value
        val validCoords = lat != null && lng != null && lat.isFinite() && lng.isFinite()
        val cleanPlace = com.example.data.map.NominatimGeocoder.stripTifinagh(placeName)
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.updateStrikeEventLocationAndCategory(
                    eventId = eventId,
                    lat = if (validCoords) lat else null,
                    lng = if (validCoords) lng else null,
                    placeName = if (validCoords) cleanPlace else "",
                    isFirstStrike = isFirstStrike
                )
                val repo = cloudRepository
                if (repo != null && isAutoCloudSyncEnabled.value && repo.currentUidOrNull() != null && _isNetworkOnline.value && !isOfflineBlanked) {
                    val updatedEvent = repository.getStrikeEventById(eventId)
                    if (updatedEvent != null) {
                        val owner = repository.getIndividualById(updatedEvent.individualId)
                        val ok = repo.upsertBatch(
                            individuals = listOfNotNull(owner),
                            strikeEvents = listOf(updatedEvent)
                        )
                        if (ok) {
                            lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                        } else {
                            enqueueCloudRetry(
                                individualIds = listOfNotNull(owner?.id),
                                eventIds = listOf(updatedEvent.id)
                            )
                        }
                    }
                }
                if (validCoords && isFirstStrike) {
                    evaluateMapAndStrikeSpecialFrames()
                }
            }
            val msg = if (validCoords) {
                when (lang) {
                    "ar" -> "تم حفظ موقع السترايك على الخريطة: ${cleanPlace.ifBlank { "%.4f, %.4f".format(Locale.US, lat, lng) }}"
                    "fr" -> "Lieu du strike enregistré : ${cleanPlace.ifBlank { "%.4f, %.4f".format(Locale.US, lat, lng) }}"
                    else -> "Strike location pinned on map: ${cleanPlace.ifBlank { "%.4f, %.4f".format(Locale.US, lat, lng) }}"
                }
            } else {
                when (lang) {
                    "ar" -> "تم مسح موقع السترايك"
                    "fr" -> "Lieu du strike effacé"
                    else -> "Strike location cleared"
                }
            }
            emitMessage(msg)
        }
    }

    fun updateStrikeEventsLocationBatch(
        eventIds: List<Long>,
        lat: Double?,
        lng: Double?,
        placeName: String
    ) {
        if (!isCloudMutationAllowed()) return
        val uniqueIds = eventIds.distinct()
        if (uniqueIds.isEmpty()) return
        val lang = currentLanguage.value
        val validCoords = lat != null && lng != null && lat.isFinite() && lng.isFinite()
        val cleanPlace = com.example.data.map.NominatimGeocoder.stripTifinagh(placeName).trim()
        viewModelScope.launch {
            val updatedEvents = withContext(Dispatchers.IO) {
                val updated = repository.updateStrikeEventsLocationBatch(
                    eventIds = uniqueIds,
                    lat = if (validCoords) lat else null,
                    lng = if (validCoords) lng else null,
                    placeName = if (validCoords) cleanPlace else ""
                )
                val repo = cloudRepository
                if (repo != null && isAutoCloudSyncEnabled.value && repo.currentUidOrNull() != null && _isNetworkOnline.value && !isOfflineBlanked && updated.isNotEmpty()) {
                    val owners = updated.map { it.individualId }.distinct().mapNotNull { repository.getIndividualById(it) }
                    val ok = repo.upsertBatch(individuals = owners, strikeEvents = updated)
                    if (ok) {
                        lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                    } else {
                        enqueueCloudRetry(
                            individualIds = owners.map { it.id },
                            eventIds = updated.map { it.id }
                        )
                    }
                }
                if (validCoords && updated.any { it.isFirstStrike }) {
                    evaluateMapAndStrikeSpecialFrames()
                }
                updated
            }
            if (updatedEvents.isNotEmpty()) {
                val count = updatedEvents.size
                val label = cleanPlace.ifBlank {
                    if (validCoords) "%.4f, %.4f".format(Locale.US, lat, lng) else ""
                }
                emitMessage(
                    if (validCoords) {
                        when (lang) {
                            "ar" -> "تم تعيين الموقع ($label) لـ $count ضربات"
                            "fr" -> "Lieu ($label) appliqué à $count strikes"
                            else -> "Location ($label) assigned to $count strike(s)"
                        }
                    } else {
                        when (lang) {
                            "ar" -> "تم مسح الموقع لـ $count ضربات"
                            "fr" -> "Lieu effacé pour $count strikes"
                            else -> "Location cleared for $count strike(s)"
                        }
                    }
                )
            }
        }
    }

    fun linkLocationsToRegion(eventIds: List<Long>, regionName: String) {
        if (!isCloudMutationAllowed()) return
        val lang = currentLanguage.value
        val cleanRegion = com.example.data.map.NominatimGeocoder.stripTifinagh(regionName)
            .trim()
            .take(120)
        if (eventIds.isEmpty() || cleanRegion.isBlank()) return
        viewModelScope.launch {
            val updatedEvents = withContext(Dispatchers.IO) {
                val updated = repository.linkStrikeEventsToRegion(eventIds, cleanRegion)
                val repo = cloudRepository
                if (repo != null && isAutoCloudSyncEnabled.value && repo.currentUidOrNull() != null && _isNetworkOnline.value && !isOfflineBlanked && updated.isNotEmpty()) {
                    val ok = repo.upsertBatch(strikeEvents = updated)
                    if (ok) {
                        lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                    } else {
                        enqueueCloudRetry(eventIds = updated.map { it.id })
                    }
                }
                if (updated.isNotEmpty()) {
                    evaluateMapAndStrikeSpecialFrames()
                }
                updated
            }
            if (updatedEvents.isNotEmpty()) {
                val count = updatedEvents.size
                emitMessage(
                    when (lang) {
                        "ar" -> "تم ربط $count موقع بمنطقة: $cleanRegion"
                        "fr" -> "$count lieux liés à la zone : $cleanRegion"
                        else -> "$count location(s) linked to region: $cleanRegion"
                    }
                )
            }
        }
    }

    fun unlinkLocationFromRegion(eventId: Long) {
        if (!isCloudMutationAllowed()) return
        val lang = currentLanguage.value
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val updated = repository.unlinkStrikeEventRegion(eventId)
                val repo = cloudRepository
                if (updated != null && repo != null && isAutoCloudSyncEnabled.value && repo.currentUidOrNull() != null && _isNetworkOnline.value && !isOfflineBlanked) {
                    val ok = repo.upsertStrikeEvent(updated)
                    if (ok) {
                        lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                    } else {
                        enqueueCloudRetry(eventIds = listOf(updated.id))
                    }
                }
            }
            emitMessage(
                when (lang) {
                    "ar" -> "تم فك ربط الموقع من المنطقة"
                    "fr" -> "Lieu dissocié de la zone"
                    else -> "Location unlinked from region"
                }
            )
        }
    }

    fun dissolveLocationRegion(individualId: Long, regionName: String) {
        if (!isCloudMutationAllowed()) return
        val lang = currentLanguage.value
        val clean = regionName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val updated = repository.dissolveRegionForIndividual(individualId, clean)
                val repo = cloudRepository
                if (repo != null && isAutoCloudSyncEnabled.value && repo.currentUidOrNull() != null && _isNetworkOnline.value && !isOfflineBlanked && updated.isNotEmpty()) {
                    val ok = repo.upsertBatch(strikeEvents = updated)
                    if (ok) {
                        lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                    } else {
                        enqueueCloudRetry(eventIds = updated.map { it.id })
                    }
                }
            }
            emitMessage(
                when (lang) {
                    "ar" -> "تم فك ربط جميع مواقع منطقة: $clean"
                    "fr" -> "Zone dissociée : $clean"
                    else -> "Region unlinked: $clean"
                }
            )
        }
    }

    fun renameLocationRegion(individualId: Long, oldName: String, newName: String) {
        if (!isCloudMutationAllowed()) return
        val lang = currentLanguage.value
        val cleanNew = com.example.data.map.NominatimGeocoder.stripTifinagh(newName).trim().take(120)
        if (oldName.isBlank() || cleanNew.isBlank()) return
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) {
                val list = repository.renameRegionForIndividual(individualId, oldName, cleanNew)
                val repo = cloudRepository
                if (repo != null && isAutoCloudSyncEnabled.value && repo.currentUidOrNull() != null && _isNetworkOnline.value && !isOfflineBlanked && list.isNotEmpty()) {
                    val ok = repo.upsertBatch(strikeEvents = list)
                    if (ok) {
                        lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                    } else {
                        enqueueCloudRetry(eventIds = list.map { it.id })
                    }
                }
                list
            }
            if (updated.isNotEmpty()) {
                emitMessage(
                    when (lang) {
                        "ar" -> "تم تحديث اسم المنطقة إلى: $cleanNew"
                        "fr" -> "Zone renommée en : $cleanNew"
                        else -> "Region renamed to: $cleanNew"
                    }
                )
            }
        }
    }

    /**
     * When a strike is deleted, it automatically retrieves its penalty value,
     * adds it back to the current Flame Score (Flame Score + penaltyValue),
     * and updates both the database and the UI instantly.
     */
    fun deleteStrikeEvent(event: StrikeEvent) {
        if (!isCloudMutationAllowed()) return
        viewModelScope.launch {
            val isHistoricalWithoutPenalty = IndividualRepository.isHistoricalStrikeType(event.strikeType) &&
                !event.notes.contains("PENALTY:")
            val penaltyValue = if (isHistoricalWithoutPenalty) {
                0.0
            } else {
                val effective = event.getEffectivePenalty()
                if (effective > 0.0) {
                    effective
                } else if (event.performanceValue > 0.0) {
                    event.performanceValue
                } else {
                    repository.getIndividualById(event.individualId)?.boost ?: 0.0
                }
            }

            // 1. Update database
            repository.deleteStrikeEvent(event)
            cloudRepository?.takeIf { isAutoCloudSyncEnabled.value && it.currentUidOrNull() != null && _isNetworkOnline.value && !isOfflineBlanked }
                ?.let { repo ->
                    withContext(Dispatchers.IO) {
                        val delOk = repo.deleteStrikeEvent(event.id)
                        val person = repository.getIndividualById(event.individualId)
                        val personOk = person?.let { repo.upsertIndividual(it) } ?: true
                        if (delOk && personOk) {
                            lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                        } else {
                            enqueueCloudRetry(
                                individualIds = if (!personOk) listOfNotNull(person?.id) else emptyList(),
                                deleteEventIds = if (!delOk) listOf(event.id) else emptyList()
                            )
                        }
                    }
                }

            // 2. Automatically add penalty value back to the Flame Score (Flame Score + penaltyValue) & update UI
            if (penaltyValue > 0.0) {
                FlameManager.onStrikeDeleted(
                    context = getApplication(),
                    penaltyValue = penaltyValue,
                    personName = event.individualName,
                    strikeDate = event.date
                )
            }
            scheduleSubsystemsCloudSync()

            val msg = if (penaltyValue > 0.0) {
                when (currentLanguage.value) {
                    "ar" -> "تم حذف الضربة واستعادة نقاط الشعلة (+${String.format(Locale.US, "%.1f", penaltyValue)})"
                    "fr" -> "Strike supprimé et points de flamme restitués (+${String.format(Locale.US, "%.1f", penaltyValue)})"
                    else -> "Strike deleted & flame points restored (+${String.format(Locale.US, "%.1f", penaltyValue)})"
                }
            } else {
                when (currentLanguage.value) {
                    "ar" -> "تم حذف الضربة دون تغيير نقاط الشعلة"
                    "fr" -> "Strike supprimé sans modifier le score de flamme"
                    else -> "Strike deleted without altering flame score"
                }
            }
            val undoLabel = when (currentLanguage.value) {
                "ar" -> "تراجع"
                "fr" -> "Annuler"
                else -> "Undo"
            }
            _uiEvents.emit(
                UiEvent.ShowUndoSnackbar(
                    message = msg,
                    actionLabel = undoLabel,
                    strikeEvent = event
                )
            )
        }
    }

    fun undoDeleteStrikeEvent(event: StrikeEvent) {
        if (!isCloudMutationAllowed()) return
        viewModelScope.launch {
            val isHistoricalWithoutPenalty = IndividualRepository.isHistoricalStrikeType(event.strikeType) &&
                !event.notes.contains("PENALTY:")
            val penaltyValue = if (isHistoricalWithoutPenalty) {
                0.0
            } else {
                val effective = event.getEffectivePenalty()
                if (effective > 0.0) {
                    effective
                } else if (event.performanceValue > 0.0) {
                    event.performanceValue
                } else {
                    repository.getIndividualById(event.individualId)?.boost ?: 0.0
                }
            }

            // 1. Restore to database
            val restoredId = repository.restoreStrikeEvent(event)
            syncStrikeEventAndPersonAsync(event.individualId, restoredId)

            // 2. Re-apply penalty deduction to Flame Score
            if (penaltyValue > 0.0) {
                FlameManager.onStrikeRestoredAfterUndo(
                    context = getApplication(),
                    penaltyValue = penaltyValue,
                    personName = event.individualName
                )
            }
            scheduleSubsystemsCloudSync()

            val msg = when (currentLanguage.value) {
                "ar" -> "تمت استعادة الضربة بنجاح (+${event.count} - ${event.individualName})"
                "fr" -> "Strike restauré avec succès (+${event.count} - ${event.individualName})"
                else -> "Strike restored successfully (+${event.count} - ${event.individualName})"
            }
            emitMessage(msg)
        }
    }

    fun setLanguage(lang: String) {
        _currentLanguage.value = lang
        securityPrefs.selectedLanguage = lang
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val msg = when (lang) {
                "ar" -> "تم تغيير اللغة إلى العربية"
                "fr" -> "Langue changée en Français"
                else -> "Language changed to English"
            }
            emitMessage(msg)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        if (_themeMode.value == mode) return
        _themeMode.value = mode
        securityPrefs.themeMode = mode
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val lang = currentLanguage.value
            val msg = when (mode) {
                AppThemeMode.SYSTEM -> when (lang) {
                    "ar" -> "تم ضبط المظهر على التلقائي (حسب النظام)"
                    "fr" -> "Apparence définie sur Automatique"
                    else -> "Theme set to System Auto"
                }
                AppThemeMode.LIGHT -> when (lang) {
                    "ar" -> "تم تفعيل الوضع النهاري"
                    "fr" -> "Mode Jour activé"
                    else -> "Day Mode enabled"
                }
                AppThemeMode.DARK -> when (lang) {
                    "ar" -> "تم تفعيل الوضع الليلي"
                    "fr" -> "Mode Nuit activé"
                    else -> "Night Mode enabled"
                }
            }
            emitMessage(msg)
        }
    }

    fun setCustomGlassEnabled(enabled: Boolean) {
        val updated = _liquidGlassConfig.value.copy(customGlassEnabled = enabled).clamped()
        if (_liquidGlassConfig.value == updated) return
        _liquidGlassConfig.value = updated
        securityPrefs.liquidGlassConfig = updated
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val lang = currentLanguage.value
            val msg = if (enabled) {
                when (lang) {
                    "ar" -> "تم تفعيل وضع الزجاج السائل على الشريط السفلي للتطبيق"
                    "fr" -> "Verre Liquide activé sur la barre de navigation inférieure"
                    else -> "Liquid Glass enabled for bottom navigation bar"
                }
            } else {
                when (lang) {
                    "ar" -> "تم تعطيل وضع الزجاج المخصص على الشريط السفلي"
                    "fr" -> "Verre Liquide désactivé sur la barre inférieure"
                    else -> "Bottom bar Liquid Glass disabled"
                }
            }
            emitMessage(msg)
        }
    }

    fun updateLiquidGlassConfig(transform: (LiquidGlassConfig) -> LiquidGlassConfig) {
        val updated = transform(_liquidGlassConfig.value).clamped()
        if (updated == _liquidGlassConfig.value) return
        _liquidGlassConfig.value = updated
        securityPrefs.liquidGlassConfig = updated
        scheduleSubsystemsCloudSync()
    }

    fun resetLiquidGlassOptics() {
        val updated = _liquidGlassConfig.value.resetOpticsDefaults()
        _liquidGlassConfig.value = updated
        securityPrefs.liquidGlassConfig = updated
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "تمت إعادة ضبط كافة معاملات البصريات والـ AGSL للقيم الافتراضية"
                "fr" -> "Contrôles optiques et AGSL réinitialisés par défaut"
                else -> "Optics & Shader Controls reset to defaults"
            }
            emitMessage(msg)
        }
    }

    /**
     * Literally resets all game levels, consumables, unlocked titles, and unlocked avatars
     * back to their initial base state WITHOUT touching individuals or strike records.
     */
    fun resetAllGameLevelsToZero() {
        if (!isCloudMutationAllowed()) return
        val app = getApplication<android.app.Application>()
        viewModelScope.launch {
            val existingIds = withContext(Dispatchers.IO) {
                repository.getAllIndividualsList().map { it.id }.toSet()
            }
            RoadmapManager.resetAllLevelsToZero(app, existingIds)
            FlameManager.resetAllLevelsToZero(app)
            ProfileManager.resetAllProgressToZero(app)
            scheduleSubsystemsCloudSync()
            val msg = when (currentLanguage.value) {
                "ar" -> "تم تصفير كافة المستويات والمخزون وإعادة قفل الألقاب والأفاتارات إلى حالتها الأولية (مع الحفاظ على الأفراد وسجلات السترايك)!"
                "fr" -> "Tous les niveaux, consommables, titres et avatars ont été réinitialisés à l'état initial (individus et strikes conservés) !"
                else -> "All game levels, consumables, titles & avatars reset to initial state (individuals & strike logs preserved)!"
            }
            emitMessage(msg)
        }
    }

    /**
     * Resets an unlocked Title back to Locked so the user must re-earn XP/Flame points
     * to unlock it again (triggered ONLY after a 10-second continuous hold on Profile titles).
     */
    fun resetTitleForReGrind(titleId: Int) {
        if (!isCloudMutationAllowed()) return
        val app = getApplication<Application>()
        val target = ProfileManager.resetTitleForReGrind(app, titleId) ?: return
        scheduleSubsystemsCloudSync()
        val titleSpec = if (titleId == com.example.data.profile.ProfileMasterInventory.MILESTONE_PEAK_TITLE.id) {
            com.example.data.profile.ProfileMasterInventory.MILESTONE_PEAK_TITLE
        } else {
            com.example.data.profile.ProfileMasterInventory.MASTER_TITLES.find { it.id == titleId }
        }
        val titleName = titleSpec?.getLocalizedTitle(currentLanguage.value).orEmpty()
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> if (titleId == com.example.data.profile.ProfileMasterInventory.MILESTONE_PEAK_TITLE.id) {
                    "تم تصفير اللقب «$titleName»! اكسب ${target.requiredGain} نقطة شعلة وبلغ 20,000 لاستعادته."
                } else {
                    "تم تصفير اللقب «$titleName»! اجمع ${target.requiredGain} XP جديدة لاستعادته."
                }
                "fr" -> if (titleId == com.example.data.profile.ProfileMasterInventory.MILESTONE_PEAK_TITLE.id) {
                    "Titre « $titleName » réinitialisé ! Gagnez ${target.requiredGain} pts de flamme à 20 000 pts."
                } else {
                    "Titre « $titleName » réinitialisé ! Gagnez ${target.requiredGain} XP pour le regagner."
                }
                else -> if (titleId == com.example.data.profile.ProfileMasterInventory.MILESTONE_PEAK_TITLE.id) {
                    "Title \"$titleName\" reset! Gain ${target.requiredGain} flame pts (at 20k+) to re-unlock."
                } else {
                    "Title \"$titleName\" reset! Earn ${target.requiredGain} XP to re-unlock."
                }
            }
            emitMessage(msg)
        }
    }

    /**
     * Retroactively unlocks any locked title & its avatar frame via the 10-second continuous hold gesture.
     * For same-day multi-strike titles (101/104/105), attempts to bind the matching striker name from history.
     */
    fun claimPastTitle(titleId: Int) {
        if (!isCloudMutationAllowed()) return
        val app = getApplication<Application>()
        val strikeThreshold = when (titleId) {
            com.example.data.profile.ProfileMasterInventory.TITLE_ID_TRIPLE_SAME_STRIKER -> 3
            com.example.data.profile.ProfileMasterInventory.TITLE_ID_QUAD_SAME_STRIKER -> 4
            com.example.data.profile.ProfileMasterInventory.TITLE_ID_PENTA_SAME_STRIKER -> 5
            else -> null
        }

        val matchedStrikerName = if (strikeThreshold != null) {
            val events = allStrikeEventsUnlimited.value.ifEmpty { allStrikeEvents.value }
            val bestSameDayEventGroup = events
                .filter { it.individualName.isNotBlank() }
                .groupBy { ev ->
                    val key = if (ev.individualId > 0L) "id:${ev.individualId}" else "name:${ev.individualName.trim().lowercase(Locale.ROOT)}"
                    ev.date to key
                }
                .values
                .mapNotNull { group ->
                    val totalCount = group.sumOf { it.count.coerceAtLeast(1) }
                    if (totalCount >= strikeThreshold) {
                        val displayName = group.lastOrNull { it.individualName.isNotBlank() }?.individualName?.trim().orEmpty()
                        val dateStr = group.maxOfOrNull { it.date }.orEmpty()
                        Triple(dateStr, totalCount, displayName)
                    } else null
                }
                .maxWithOrNull(compareBy<Triple<String, Int, String>> { it.first }.thenBy { it.second })

            bestSameDayEventGroup?.third?.takeIf { it.isNotBlank() }
                ?: allIndividuals.value
                    .filter { it.strikeCount >= strikeThreshold && it.fullName.isNotBlank() }
                    .maxByOrNull { it.strikeCount }
                    ?.fullName
                    ?.trim()
        } else null

        val claimed = ProfileManager.claimPastTitle(app, titleId, matchedStrikerName) ?: return
        scheduleSubsystemsCloudSync()
        val titleName = claimed.getLocalizedTitle(currentLanguage.value)
        val frameName = com.example.data.profile.TitleFrameCatalog.frameForTitle(claimed).getLocalizedFrameName(currentLanguage.value)
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "تمت المطالبة بـ «$titleName» وإطار «$frameName» بنجاح!"
                "fr" -> "Titre « $titleName » et cadre « $frameName » réclamés !"
                else -> "Claimed \"$titleName\" & frame \"$frameName\"!"
            }
            emitMessage(msg)
        }
    }

    fun exportBackup(context: Context, destinationUri: Uri, onResult: ((BackupResult) -> Unit)? = null) {
        viewModelScope.launch {
            val lang = currentLanguage.value
            val result = backupManager.exportBackup(context, destinationUri, lang)
            emitMessage(result.message)
            onResult?.invoke(result)
        }
    }

    fun importBackup(
        context: Context,
        sourceUri: Uri,
        replaceExisting: Boolean,
        onResult: ((BackupResult) -> Unit)? = null
    ) {
        if (!isCloudMutationAllowed()) return
        viewModelScope.launch {
            val lang = currentLanguage.value
            val result = backupManager.importBackup(context, sourceUri, replaceExisting, lang)
            if (result.success) {
                _currentLanguage.value = securityPrefs.selectedLanguage
                _themeMode.value = securityPrefs.themeMode
                _sortOrder.value = runCatching { SortOrder.valueOf(securityPrefs.recordsSortOrderName) }
                    .getOrDefault(SortOrder.SCORE_DESC)
                _liquidGlassConfig.value = securityPrefs.liquidGlassConfig
                isFingerprintLockEnabled.value = securityPrefs.isFingerprintLockEnabled
                isScreenshotBlockingEnabled.value = securityPrefs.isScreenshotBlockingEnabled
                isHapticFeedbackEnabled.value = securityPrefs.isHapticFeedbackEnabled
                isAutoUpdateEnabled.value = securityPrefs.isAutoUpdateEnabled
                _isAppUnlocked.value = true
                withContext(Dispatchers.IO) {
                    syncTelemetryWithEngine(
                        recalculateExactIfDated = false,
                        triggerReasonAr = "مزامنة السجلات بعد استعادة النسخة الاحتياطية",
                        triggerReasonEn = "Sync after backup restore"
                    )
                }
            }
            emitMessage(result.message)
            if (result.success && isAutoCloudSyncEnabled.value && cloudRepository?.currentUidOrNull() != null) {
                syncAllToCloud(silent = true)
            }
            onResult?.invoke(result)
        }
    }

    companion object {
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
