package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.data.local.SecurityPreferences
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.repository.IndividualRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal suspend fun FirestoreCloudRepository.performInitialSyncOnSignIn(
    appContext: Context,
    db: FirebaseFirestore,
    knownCache: FirestoreKnownIdsCache,
    tag: String,
    localRepo: IndividualRepository,
    lang: String = "ar"
): CloudSyncResult = withContext(Dispatchers.IO) {
    val prefs = SecurityPreferences(appContext)
    try {
        val uid = currentUidOrNull() ?: throw IllegalStateException("Authenticated user required")
        val user = Firebase.auth.currentUser

        val indSnap = awaitFirestoreTask(db.individualsCol(uid).get(Source.SERVER))
        val evtSnap = awaitFirestoreTask(db.strikeEventsCol(uid).get(Source.SERVER))
        val stateSnap = awaitFirestoreTask(db.cloudStatesCol(uid).get(Source.SERVER))

        knownCache.replaceKnown(uid, knownCache.individuals, indSnap.documents.map { it.id })
        knownCache.replaceKnown(uid, knownCache.events, evtSnap.documents.map { it.id })
        knownCache.replaceKnown(uid, knownCache.states, stateSnap.documents.map { it.id })

        val cloudInds = indSnap.documents.mapNotNull { doc ->
            val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
            CloudModelMapper.mapToIndividual(data)
        }
        val cloudEvts = evtSnap.documents.mapNotNull { doc ->
            val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
            CloudModelMapper.mapToStrikeEvent(data)
        }
        val cloudStatesMap = linkedMapOf<String, JSONObject>()
        var maxCloudStateClientUpdatedAt = 0L
        for (doc in stateSnap.documents) {
            val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: continue
            val clientTs = (data["clientUpdatedAt"] as? Number)?.toLong() ?: 0L
            if (clientTs > maxCloudStateClientUpdatedAt) {
                maxCloudStateClientUpdatedAt = clientTs
            }
            val payload = data["payload"] as? Map<*, *> ?: continue
            cloudStatesMap[doc.id] = CloudModelMapper.firestoreMapToJsonObject(payload)
        }

        if (user != null) {
            val cloudPrefs = cloudStatesMap[FirestoreCloudRepository.STATE_PREFS]
            val effectiveLang = cloudPrefs?.optString("selectedLanguage")
                ?.takeIf { it in setOf("ar", "fr", "en") } ?: prefs.selectedLanguage
            val effectiveTheme = cloudPrefs?.optString("themeMode")
                ?.takeIf { it.isNotBlank() } ?: prefs.themeMode.prefValue
            val effectiveAutoSync = if (cloudPrefs != null && cloudPrefs.has("isAutoCloudSyncEnabled")) {
                cloudPrefs.optBoolean("isAutoCloudSyncEnabled", prefs.isAutoCloudSyncEnabled)
            } else {
                prefs.isAutoCloudSyncEnabled
            }
            ensureUserAccountDocument(
                user = user,
                selectedLanguage = effectiveLang,
                themeModePref = effectiveTheme,
                autoCloudSyncEnabled = effectiveAutoSync
            )
        }

        val localInds = localRepo.getAllIndividualsList()
        val localEvts = localRepo.getAllStrikeEventsList()

        val cloudHasData = cloudInds.isNotEmpty() || cloudEvts.isNotEmpty() || cloudStatesMap.isNotEmpty()
        val localHasData = localInds.isNotEmpty() || localEvts.isNotEmpty()
        val switchedAccount = prefs.lastCloudUid.isNotBlank() && prefs.lastCloudUid != uid

        return@withContext when {
            (switchedAccount || !localHasData) && cloudHasData -> {
                val restored = localRepo.restoreBackup(cloudInds, cloudEvts, replaceExisting = true)
                applyCloudStatesToLocalManagers(appContext, cloudStatesMap, replaceExisting = true)
                prefs.lastCloudSyncAtMillis = System.currentTimeMillis()
                prefs.lastCloudUid = uid
                val msg = when (lang) {
                    "ar" -> "تمت استعادة البيانات من السحابة (${restored.first} فرد، ${restored.second} سترايك)"
                    "fr" -> "Données restaurées depuis le cloud (${restored.first} profils, ${restored.second} strikes)"
                    else -> "Restored from Firebase Cloud (${restored.first} profiles, ${restored.second} strikes)"
                }
                CloudSyncResult(
                    success = true,
                    individualsCount = restored.first,
                    strikeEventsCount = restored.second,
                    statesCount = cloudStatesMap.size,
                    restoredFromCloud = true,
                    cloudWasEmpty = false,
                    message = msg
                )
            }

            localHasData && !cloudHasData -> {
                pushFullBackupToCloud(localRepo, lang = lang, pruneDeleted = false)
            }

            localHasData && cloudHasData -> {
                val localIndById = localInds.associateBy { it.id }
                val cloudIndById = cloudInds.associateBy { it.id }
                val allIndIds = (localIndById.keys + cloudIndById.keys).sorted()

                val mergedInds = ArrayList<Individual>(allIndIds.size)
                val indsToUpload = ArrayList<Individual>()
                var localChangedFromCloud = false

                for (id in allIndIds) {
                    val loc = localIndById[id]
                    val cld = cloudIndById[id]
                    when {
                        loc != null && cld == null -> {
                            mergedInds.add(loc)
                            indsToUpload.add(loc)
                        }
                        loc == null && cld != null -> {
                            mergedInds.add(cld)
                            localChangedFromCloud = true
                        }
                        loc != null && cld != null -> {
                            if (cld.updatedAt > loc.updatedAt) {
                                mergedInds.add(cld)
                                if (cld != loc) localChangedFromCloud = true
                            } else if (loc.updatedAt > cld.updatedAt) {
                                mergedInds.add(loc)
                                indsToUpload.add(loc)
                            } else {
                                // Same updatedAt timestamp: keep whichever reflects more strikes
                                if (cld.strikeCount > loc.strikeCount) {
                                    mergedInds.add(cld)
                                    localChangedFromCloud = true
                                } else {
                                    mergedInds.add(loc)
                                    if (loc != cld) indsToUpload.add(loc)
                                }
                            }
                        }
                    }
                }

                val localEvtById = localEvts.associateBy { it.id }
                val cloudEvtById = cloudEvts.associateBy { it.id }
                val allEvtIds = (localEvtById.keys + cloudEvtById.keys).sorted()

                val mergedEvts = ArrayList<StrikeEvent>(allEvtIds.size)
                val evtsToUpload = ArrayList<StrikeEvent>()

                for (id in allEvtIds) {
                    val loc = localEvtById[id]
                    val cld = cloudEvtById[id]
                    when {
                        loc != null && cld == null -> {
                            mergedEvts.add(loc)
                            evtsToUpload.add(loc)
                        }
                        loc == null && cld != null -> {
                            mergedEvts.add(cld)
                            localChangedFromCloud = true
                        }
                        loc != null && cld != null -> {
                            if (cld.timestamp > loc.timestamp) {
                                mergedEvts.add(cld)
                                if (cld != loc) localChangedFromCloud = true
                            } else if (loc.timestamp > cld.timestamp) {
                                mergedEvts.add(loc)
                                evtsToUpload.add(loc)
                            } else {
                                if (cld != loc && (cld.hasLocation && !loc.hasLocation || (cld.regionName.isNotBlank() && loc.regionName.isBlank()))) {
                                    mergedEvts.add(cld)
                                    localChangedFromCloud = true
                                } else {
                                    mergedEvts.add(loc)
                                    if (loc != cld) evtsToUpload.add(loc)
                                }
                            }
                        }
                    }
                }

                if (localChangedFromCloud) {
                    localRepo.restoreBackup(mergedInds, mergedEvts, replaceExisting = true)
                }

                val lastSyncAt = prefs.lastCloudSyncAtMillis
                val shouldPullCloudStates = maxCloudStateClientUpdatedAt > lastSyncAt || cloudStatesMap.size > 0 && lastSyncAt == 0L
                if (shouldPullCloudStates && cloudStatesMap.isNotEmpty()) {
                    applyCloudStatesToLocalManagers(appContext, cloudStatesMap, replaceExisting = false)
                    localChangedFromCloud = true
                }

                var uploadedDiff = false
                if (indsToUpload.isNotEmpty() || evtsToUpload.isNotEmpty()) {
                    uploadedDiff = upsertBatch(indsToUpload, evtsToUpload)
                }

                prefs.lastCloudSyncAtMillis = System.currentTimeMillis()
                prefs.lastCloudUid = uid
                CloudSyncResult(
                    success = true,
                    individualsCount = mergedInds.size,
                    strikeEventsCount = mergedEvts.size,
                    statesCount = cloudStatesMap.size,
                    restoredFromCloud = localChangedFromCloud,
                    uploadedToCloud = uploadedDiff,
                    cloudWasEmpty = false,
                    message = ""
                )
            }

            else -> {
                prefs.lastCloudUid = uid
                CloudSyncResult(
                    success = true,
                    individualsCount = 0,
                    strikeEventsCount = 0,
                    statesCount = 0,
                    cloudWasEmpty = true,
                    message = ""
                )
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(tag, "Initial cloud sync warning: ${e.localizedMessage}")
        CloudSyncResult(success = false, message = e.localizedMessage ?: "Sync error")
    }
}

internal fun attachFirestoreRealtimeListeners(
    db: FirebaseFirestore,
    knownCache: FirestoreKnownIdsCache,
    uid: String,
    onRemoteChanged: (collectionName: String) -> Unit
): () -> Unit {
    if (uid.isBlank()) return {}
    var indInitialized = false
    var evtInitialized = false
    var statesInitialized = false

    val regs = mutableListOf<ListenerRegistration>()

    regs += db.individualsCol(uid).addSnapshotListener(MetadataChanges.EXCLUDE) { snap, err ->
        if (err != null || snap == null) return@addSnapshotListener
        if (snap.metadata.hasPendingWrites() || snap.metadata.isFromCache) return@addSnapshotListener
        knownCache.replaceKnown(uid, knownCache.individuals, snap.documents.map { it.id })
        if (!indInitialized) {
            indInitialized = true
        } else {
            onRemoteChanged("individuals")
        }
    }

    regs += db.strikeEventsCol(uid).addSnapshotListener(MetadataChanges.EXCLUDE) { snap, err ->
        if (err != null || snap == null) return@addSnapshotListener
        if (snap.metadata.hasPendingWrites() || snap.metadata.isFromCache) return@addSnapshotListener
        knownCache.replaceKnown(uid, knownCache.events, snap.documents.map { it.id })
        if (!evtInitialized) {
            evtInitialized = true
        } else {
            onRemoteChanged("strike_events")
        }
    }

    regs += db.cloudStatesCol(uid).addSnapshotListener(MetadataChanges.EXCLUDE) { snap, err ->
        if (err != null || snap == null) return@addSnapshotListener
        if (snap.metadata.hasPendingWrites() || snap.metadata.isFromCache) return@addSnapshotListener
        knownCache.replaceKnown(uid, knownCache.states, snap.documents.map { it.id })
        if (!statesInitialized) {
            statesInitialized = true
        } else {
            onRemoteChanged("cloud_states")
        }
    }

    return {
        regs.forEach { reg ->
            runCatching { reg.remove() }
        }
    }
}
