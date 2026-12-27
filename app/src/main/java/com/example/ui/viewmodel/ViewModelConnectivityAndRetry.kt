package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.example.data.flame.FlameManager
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.profile.ProfileManager
import com.example.data.remote.CloudSyncStatus
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.XpCalculationEngine
import com.example.ui.map.isRobolectricRuntime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun computeInitialNetworkOnline(app: Application, testOverride: Boolean? = null): Boolean {
    testOverride?.let { return it }
    if (isRobolectricRuntime()) return true
    val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    return runCatching {
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
}

internal fun offlineModeErrorMessage(lang: String): String = when (lang) {
    "ar" -> "لا يوجد اتصال بالإنترنت — التطبيق في وضع السحابة ولا يعرض أي بيانات بدون اتصال."
    "fr" -> "Hors ligne — Mode cloud actif, aucune donnée disponible sans Internet."
    else -> "Offline — Cloud-only mode shows no data without Internet."
}

internal fun offlineMutationBlockedMessage(lang: String): String = when (lang) {
    "ar" -> "يتطلب التعديل اتصالاً بالإنترنت (الوضع السحابي الكامل)."
    "fr" -> "Connexion Internet requise pour modifier les données cloud."
    else -> "Internet connection required in Cloud-only mode."
}

internal fun IndividualViewModel.registerConnectivityObserver(app: Application) {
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

internal fun IndividualViewModel.handleNetworkStateTransition(online: Boolean) {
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

internal fun IndividualViewModel.clearPendingCloudRetries() {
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

internal fun IndividualViewModel.enqueueCloudRetry(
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

internal fun IndividualViewModel.schedulePendingCloudRetryLocked() {
    val repo = cloudRepository ?: return
    if (!_isNetworkOnline.value || isOfflineBlanked || isSigningOutSession || repo.currentUidOrNull() == null) return
    if (cloudRetryJob?.isActive == true) return
    cloudRetryJob = viewModelScope.launch(Dispatchers.IO) {
        delay(3_000L)
        flushPendingCloudRetries()
    }
}

internal suspend fun IndividualViewModel.flushPendingCloudRetries() {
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

internal fun IndividualViewModel.enterOfflineBlankState() {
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

internal fun IndividualViewModel.recoverOnlineCloudState() {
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

internal fun IndividualViewModel.startCloudRealtimeSync(uid: String) {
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
            val hasPendingLocalSync = synchronized(retryLock) {
                pendingUpsertIndividualIds.isNotEmpty() ||
                    pendingUpsertEventIds.isNotEmpty() ||
                    pendingDeleteEventIds.isNotEmpty() ||
                    pendingDeleteIndividualEvents.isNotEmpty() ||
                    pendingSubsystemsDirty
            }
            if (hasPendingLocalSync || manualCloudSyncJob?.isActive == true || cloudSubsystemsDebounceJob?.isActive == true) {
                return@launch
            }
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

internal fun IndividualViewModel.refreshLocalPreferencesIntoState() {
    _currentLanguage.value = securityPrefs.selectedLanguage
    _themeMode.value = securityPrefs.themeMode
    _liquidGlassConfig.value = securityPrefs.liquidGlassConfig
    isFingerprintLockEnabled.value = securityPrefs.isFingerprintLockEnabled
    isScreenshotBlockingEnabled.value = securityPrefs.isScreenshotBlockingEnabled
    isHapticFeedbackEnabled.value = securityPrefs.isHapticFeedbackEnabled
    isAutoUpdateEnabled.value = securityPrefs.isAutoUpdateEnabled
    isAutoCloudSyncEnabled.value = securityPrefs.isAutoCloudSyncEnabled
    lastCloudSyncAtMillis.value = securityPrefs.lastCloudSyncAtMillis
    _isRecordsGridView.value = securityPrefs.recordsIsGridView
}
