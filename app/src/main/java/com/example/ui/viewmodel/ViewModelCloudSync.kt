package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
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

internal fun IndividualViewModel.onUserAuthenticatedImpl(uid: String) {
    val repo = cloudRepository ?: return
    if (uid.isBlank()) return
    if (!_isNetworkOnline.value || isOfflineBlanked) {
        _cloudSyncStatus.value = CloudSyncStatus.Error(offlineModeErrorMessage(currentLanguage.value))
        return
    }
    isSigningOutSession = false
    val activeWfId = com.example.data.workflow.WorkflowSessionManager.activeWorkflowIdOrNull(getApplication()).orEmpty()
    val sessionKey = "$uid|$activeWfId"
    if (syncedSessionUid == sessionKey) return
    syncedSessionUid = sessionKey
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

internal fun IndividualViewModel.prepareForSignOutImpl() {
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

internal suspend fun IndividualViewModel.syncAllBeforeSignOutImpl(): IndividualViewModel.SignOutSyncResult {
    val lang = currentLanguage.value
    if (!_isNetworkOnline.value || isOfflineBlanked) {
        val msg = signOutBlockedOfflineMessage(lang)
        _cloudSyncStatus.value = CloudSyncStatus.Error(msg)
        return IndividualViewModel.SignOutSyncResult.Blocked(msg)
    }
    val repo = cloudRepository ?: return IndividualViewModel.SignOutSyncResult.Allowed
    val uid = repo.currentUidOrNull() ?: return IndividualViewModel.SignOutSyncResult.Allowed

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
            pruneDeleted = false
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
            IndividualViewModel.SignOutSyncResult.Allowed
        } else {
            val err = if (!_isNetworkOnline.value) {
                signOutBlockedOfflineMessage(lang)
            } else {
                signOutBlockedFailedMessage(lang, result.message.ifBlank { "Sync incomplete" })
            }
            _cloudSyncStatus.value = CloudSyncStatus.Error(err)
            IndividualViewModel.SignOutSyncResult.Blocked(err)
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        val err = signOutBlockedFailedMessage(lang, t.localizedMessage ?: "Network error")
        _cloudSyncStatus.value = CloudSyncStatus.Error(err)
        IndividualViewModel.SignOutSyncResult.Blocked(err)
    }
}

internal suspend fun IndividualViewModel.wipeAllLocalDataAfterSignOutImpl() {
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
            com.example.data.profile.StrikerDossierBackgroundPrefs.clearForOfflineState(appCtx)
            listOf(
                "strikepulse_profile_prefs",
                "strikepulse_flame_prefs",
                "strikepulse_roadmap_prefs",
                "strikepulse_xp_engine_prefs",
                "strikepulse_knowledge_graph_prefs",
                "strikepulse_dossier_bg_prefs"
            ).forEach { prefsName ->
                runCatching {
                    appCtx.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                        .edit()
                        .clear()
                        .commit()
                }
            }
            securityPrefs.clearAccountScopedPreferences()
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

internal fun IndividualViewModel.setAutoCloudSyncEnabledImpl(enabled: Boolean) {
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

internal fun IndividualViewModel.syncAllToCloudImpl(silent: Boolean = false) {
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
    if (isApplyingCloudSnapshot) {
        if (!silent) {
            viewModelScope.launch {
                val msg = when (currentLanguage.value) {
                    "ar" -> "يرجى الانتظار حتى تكتمل استعادة البيانات من السحابة."
                    "fr" -> "Veuillez patienter pendant la restauration cloud."
                    else -> "Please wait until the cloud restore finishes."
                }
                emitMessage(msg)
            }
        }
        return
    }
    cloudSubsystemsDebounceJob?.cancel()
    cloudSubsystemsDebounceJob = null
    realtimePullDebounceJob?.cancel()
    realtimePullDebounceJob = null
    cloudRetryJob?.cancel()
    cloudRetryJob = null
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
            val result = repo.pushFullBackupToCloud(
                localRepo = repository,
                lang = currentLanguage.value,
                pruneDeleted = false
            )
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

internal fun IndividualViewModel.restoreFromCloudImpl(replaceExisting: Boolean = false) {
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

internal fun IndividualViewModel.scheduleSubsystemsCloudSync() {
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

internal fun IndividualViewModel.syncIndividualToCloudAsync(individualId: Long) {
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

internal fun IndividualViewModel.syncStrikeEventAndPersonAsync(individualId: Long, eventId: Long) {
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
