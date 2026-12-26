package com.example.data.remote

import android.content.Context
import com.example.data.flame.FlameManager
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.local.SecurityPreferences
import com.example.data.profile.ProfileManager
import com.example.data.repository.IndividualRepository
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.XpCalculationEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal fun applyCloudStatesToLocalManagers(
    appContext: Context,
    statesMap: Map<String, JSONObject>,
    replaceExisting: Boolean
) {
    statesMap[FirestoreCloudRepository.STATE_PROFILE]?.let { ProfileManager.restoreSnapshot(appContext, it, replaceExisting) }
    statesMap[FirestoreCloudRepository.STATE_FLAME]?.let { FlameManager.restoreSnapshot(appContext, it, replaceExisting) }
    statesMap[FirestoreCloudRepository.STATE_ROADMAP]?.let { RoadmapManager.restoreSnapshot(appContext, it, replaceExisting) }
    statesMap[FirestoreCloudRepository.STATE_XP_ENGINE]?.let { XpCalculationEngine.restoreSnapshot(appContext, it, replaceExisting) }
    statesMap[FirestoreCloudRepository.STATE_KNOWLEDGE_GRAPH]?.let { KnowledgeGraphManager.restoreSnapshot(appContext, it, replaceExisting) }
    statesMap[FirestoreCloudRepository.STATE_PREFS]?.let { SecurityPreferences(appContext).restoreSnapshot(it, replaceExisting) }
}

internal suspend fun FirestoreCloudRepository.performPushFullBackupToCloud(
    appContext: Context,
    db: FirebaseFirestore,
    knownCache: FirestoreKnownIdsCache,
    batchChunkLimit: Int,
    localRepo: IndividualRepository,
    lang: String = "ar",
    pruneDeleted: Boolean = false
): CloudSyncResult = withContext(Dispatchers.IO) {
    val prefs = SecurityPreferences(appContext)
    try {
        val uid = currentUidOrNull() ?: throw IllegalStateException("Authenticated user required")
        val user = Firebase.auth.currentUser
        val userDocReady = if (user != null) {
            ensureUserAccountDocument(
                user = user,
                selectedLanguage = prefs.selectedLanguage,
                themeModePref = prefs.themeMode.prefValue,
                autoCloudSyncEnabled = prefs.isAutoCloudSyncEnabled
            )
        } else {
            false
        }

        val individuals = localRepo.getAllIndividualsList()
        val strikeEvents = localRepo.getAllStrikeEventsList()

        val existingIndSnap = awaitFirestoreTask(db.individualsCol(uid).get(Source.SERVER))
        val existingIndIds = existingIndSnap.documents.map { it.id }.toSet()
        val localIndIds = individuals.filter { it.id > 0L }.map { CloudModelMapper.individualDocId(it.id) }.toSet()

        val existingEvtSnap = awaitFirestoreTask(db.strikeEventsCol(uid).get(Source.SERVER))
        val existingEvtIds = existingEvtSnap.documents.map { it.id }.toSet()
        val localEvtIds = strikeEvents.filter { it.id > 0L }.map { CloudModelMapper.strikeEventDocId(it.id) }.toSet()

        val existingStatesSnap = awaitFirestoreTask(db.cloudStatesCol(uid).get(Source.SERVER))
        val existingStateIds = existingStatesSnap.documents.map { it.id }.toSet()

        val ops = mutableListOf<(WriteBatch) -> Unit>()

        for (ind in individuals) {
            if (ind.id <= 0L) continue
            val docId = CloudModelMapper.individualDocId(ind.id)
            val ref = db.individualsCol(uid).document(docId)
            val exists = docId in existingIndIds
            val map = CloudModelMapper.individualToMap(ind, includeCreatedAt = !exists)
            ops.add { batch ->
                if (exists) batch.update(ref, map) else batch.set(ref, map)
            }
        }
        if (pruneDeleted) {
            for (staleId in existingIndIds - localIndIds) {
                val ref = db.individualsCol(uid).document(staleId)
                ops.add { batch -> batch.delete(ref) }
            }
        }

        for (ev in strikeEvents) {
            if (ev.id <= 0L) continue
            val docId = CloudModelMapper.strikeEventDocId(ev.id)
            val ref = db.strikeEventsCol(uid).document(docId)
            val exists = docId in existingEvtIds
            val map = CloudModelMapper.strikeEventToMap(ev, includeCreatedAt = !exists)
            ops.add { batch ->
                if (exists) batch.update(ref, map) else batch.set(ref, map)
            }
        }
        if (pruneDeleted) {
            for (staleId in existingEvtIds - localEvtIds) {
                val ref = db.strikeEventsCol(uid).document(staleId)
                ops.add { batch -> batch.delete(ref) }
            }
        }

        // Commit individuals & strike_events batches safely (never mix userDocRef update here)
        var effectiveIndIds = existingIndIds
        var effectiveEvtIds = existingEvtIds
        for (chunk in ops.chunked(batchChunkLimit)) {
            try {
                val batch = db.batch()
                chunk.forEach { applyOp -> applyOp(batch) }
                awaitFirestoreTask(batch.commit())
            } catch (fe: com.google.firebase.firestore.FirebaseFirestoreException) {
                if (fe.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.NOT_FOUND) {
                    val freshIndIds = awaitFirestoreTask(db.individualsCol(uid).get(Source.SERVER)).documents.map { it.id }.toSet()
                    val freshEvtIds = awaitFirestoreTask(db.strikeEventsCol(uid).get(Source.SERVER)).documents.map { it.id }.toSet()
                    effectiveIndIds = freshIndIds
                    effectiveEvtIds = freshEvtIds
                    val retryOps = mutableListOf<(WriteBatch) -> Unit>()
                    for (ind in individuals) {
                        if (ind.id <= 0L) continue
                        val docId = CloudModelMapper.individualDocId(ind.id)
                        val ref = db.individualsCol(uid).document(docId)
                        val exists = docId in freshIndIds
                        val map = CloudModelMapper.individualToMap(ind, includeCreatedAt = !exists)
                        retryOps.add { b -> if (exists) b.update(ref, map) else b.set(ref, map) }
                    }
                    if (pruneDeleted) {
                        for (staleId in freshIndIds - localIndIds) {
                            val ref = db.individualsCol(uid).document(staleId)
                            retryOps.add { b -> b.delete(ref) }
                        }
                    }
                    for (ev in strikeEvents) {
                        if (ev.id <= 0L) continue
                        val docId = CloudModelMapper.strikeEventDocId(ev.id)
                        val ref = db.strikeEventsCol(uid).document(docId)
                        val exists = docId in freshEvtIds
                        val map = CloudModelMapper.strikeEventToMap(ev, includeCreatedAt = !exists)
                        retryOps.add { b -> if (exists) b.update(ref, map) else b.set(ref, map) }
                    }
                    if (pruneDeleted) {
                        for (staleId in freshEvtIds - localEvtIds) {
                            val ref = db.strikeEventsCol(uid).document(staleId)
                            retryOps.add { b -> b.delete(ref) }
                        }
                    }
                    for (rc in retryOps.chunked(batchChunkLimit)) {
                        val b = db.batch()
                        rc.forEach { it(b) }
                        awaitFirestoreTask(b.commit())
                    }
                    break
                } else {
                    throw fe
                }
            }
        }

        val states = listOf(
            FirestoreCloudRepository.STATE_FLAME to FlameManager.exportSnapshot(appContext),
            FirestoreCloudRepository.STATE_PROFILE to ProfileManager.exportSnapshot(appContext),
            FirestoreCloudRepository.STATE_ROADMAP to RoadmapManager.exportSnapshot(appContext),
            FirestoreCloudRepository.STATE_XP_ENGINE to XpCalculationEngine.exportSnapshot(appContext),
            FirestoreCloudRepository.STATE_PREFS to prefs.exportSnapshot(),
            FirestoreCloudRepository.STATE_KNOWLEDGE_GRAPH to KnowledgeGraphManager.exportSnapshot(appContext)
        )

        // Upload all 6 cloud_states in their own batch (with per-document fallback)
        val failedStateKeys = mutableListOf<String>()
        try {
            val stateBatch = db.batch()
            for ((stateKey, payload) in states) {
                val ref = db.cloudStatesCol(uid).document(stateKey)
                val exists = stateKey in existingStateIds
                val map = CloudModelMapper.cloudStateToMap(
                    stateType = stateKey,
                    payloadJson = payload,
                    includeCreatedAt = !exists
                )
                if (exists) stateBatch.update(ref, map) else stateBatch.set(ref, map)
            }
            awaitFirestoreTask(stateBatch.commit())
        } catch (ce: CancellationException) {
            throw ce
        } catch (stateErr: Exception) {
            FirestoreErrorHandler.logFirestoreError(stateErr, OperationType.WRITE, "${activeDataPath(uid)}/cloud_states")
            for ((stateKey, payload) in states) {
                if (!upsertCloudState(stateKey, payload)) {
                    failedStateKeys.add(stateKey)
                }
            }
        }
        if (failedStateKeys.isNotEmpty()) {
            throw IllegalStateException("Failed to upload cloud state(s): ${failedStateKeys.joinToString(", ")}")
        }

        // Update account lastSyncAt independently so it can never abort or corrupt data batches
        if (userDocReady) {
            runCatching {
                awaitFirestoreTask(
                    db.userDocRef(uid).update(
                        mapOf(
                            "lastSyncAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            }.onFailure {
                FirestoreErrorHandler.logFirestoreError(it, OperationType.WRITE, "users/$uid")
            }
        }

        knownCache.replaceKnown(uid, knownCache.individuals, if (pruneDeleted) localIndIds else (effectiveIndIds + localIndIds))
        knownCache.replaceKnown(uid, knownCache.events, if (pruneDeleted) localEvtIds else (effectiveEvtIds + localEvtIds))
        knownCache.replaceKnown(uid, knownCache.states, states.map { it.first })

        prefs.lastCloudSyncAtMillis = System.currentTimeMillis()
        prefs.lastCloudUid = uid

        val msg = when (lang) {
            "ar" -> "تمت المزامنة مع السحابة بنجاح (${individuals.size} فرد، ${strikeEvents.size} سترايك)"
            "fr" -> "Synchronisé avec le cloud (${individuals.size} profils, ${strikeEvents.size} strikes)"
            else -> "Synced to Firebase Cloud (${individuals.size} profiles, ${strikeEvents.size} strikes)"
        }
        CloudSyncResult(
            success = true,
            individualsCount = individuals.size,
            strikeEventsCount = strikeEvents.size,
            statesCount = states.size,
            uploadedToCloud = true,
            cloudWasEmpty = false,
            message = msg
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val uidForLog = currentUidOrNull() ?: "anonymous"
        FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, activeDataPath(uidForLog))
        val errMsg = when (lang) {
            "ar" -> "تعذّرت المزامنة مع السحابة: ${e.localizedMessage ?: "خطأ في الاتصال"}"
            "fr" -> "Échec de synchronisation cloud : ${e.localizedMessage ?: "Erreur réseau"}"
            else -> "Cloud sync failed: ${e.localizedMessage ?: "Network error"}"
        }
        CloudSyncResult(success = false, message = errMsg)
    }
}

internal suspend fun FirestoreCloudRepository.performPullFullBackupFromCloud(
    appContext: Context,
    db: FirebaseFirestore,
    knownCache: FirestoreKnownIdsCache,
    localRepo: IndividualRepository,
    replaceExisting: Boolean,
    lang: String = "ar",
    clearLocalIfCloudEmpty: Boolean = false
): CloudSyncResult = withContext(Dispatchers.IO) {
    try {
        val uid = currentUidOrNull() ?: throw IllegalStateException("Authenticated user required")
        val indSnap = awaitFirestoreTask(db.individualsCol(uid).get(Source.SERVER))
        val evtSnap = awaitFirestoreTask(db.strikeEventsCol(uid).get(Source.SERVER))
        val stateSnap = awaitFirestoreTask(db.cloudStatesCol(uid).get(Source.SERVER))

        knownCache.replaceKnown(uid, knownCache.individuals, indSnap.documents.map { it.id })
        knownCache.replaceKnown(uid, knownCache.events, evtSnap.documents.map { it.id })
        knownCache.replaceKnown(uid, knownCache.states, stateSnap.documents.map { it.id })

        val individuals = indSnap.documents.mapNotNull { doc ->
            val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
            CloudModelMapper.mapToIndividual(data)
        }
        val strikeEvents = evtSnap.documents.mapNotNull { doc ->
            val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
            CloudModelMapper.mapToStrikeEvent(data)
        }

        val statesMap = linkedMapOf<String, JSONObject>()
        for (doc in stateSnap.documents) {
            val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: continue
            val payload = data["payload"] as? Map<*, *> ?: continue
            statesMap[doc.id] = CloudModelMapper.firestoreMapToJsonObject(payload)
        }

        if (individuals.isEmpty() && strikeEvents.isEmpty() && statesMap.isEmpty()) {
            if (clearLocalIfCloudEmpty && replaceExisting) {
                localRepo.clearAllLocalRecords()
            }
            val emptyMsg = when (lang) {
                "ar" -> "لا توجد بيانات محفوظة في السحابة لهذا الحساب بعد."
                "fr" -> "Aucune donnée cloud trouvée pour ce compte."
                else -> "No cloud backup data found for this account yet."
            }
            return@withContext CloudSyncResult(
                success = true,
                individualsCount = 0,
                strikeEventsCount = 0,
                statesCount = 0,
                cloudWasEmpty = true,
                message = emptyMsg
            )
        }

        val restoredCounts = if (individuals.isNotEmpty() || strikeEvents.isNotEmpty() || replaceExisting) {
            localRepo.restoreBackup(individuals, strikeEvents, replaceExisting)
        } else {
            0 to 0
        }

        applyCloudStatesToLocalManagers(appContext, statesMap, replaceExisting)

        val prefs = SecurityPreferences(appContext)
        prefs.lastCloudSyncAtMillis = System.currentTimeMillis()
        prefs.lastCloudUid = uid

        val msg = when (lang) {
            "ar" -> "تمت استعادة البيانات من السحابة بنجاح (${restoredCounts.first} فرد، ${restoredCounts.second} سترايك)"
            "fr" -> "Données restaurées depuis le cloud (${restoredCounts.first} profils, ${restoredCounts.second} strikes)"
            else -> "Restored from Firebase Cloud (${restoredCounts.first} profiles, ${restoredCounts.second} strikes)"
        }
        CloudSyncResult(
            success = true,
            individualsCount = restoredCounts.first,
            strikeEventsCount = restoredCounts.second,
            statesCount = statesMap.size,
            restoredFromCloud = true,
            cloudWasEmpty = false,
            message = msg
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val uidForLog = currentUidOrNull() ?: "anonymous"
        FirestoreErrorHandler.logFirestoreError(e, OperationType.GET, activeDataPath(uidForLog))
        val errMsg = when (lang) {
            "ar" -> "فشل استيراد البيانات من السحابة: ${e.localizedMessage ?: "خطأ في الاتصال"}"
            "fr" -> "Échec de restauration cloud : ${e.localizedMessage ?: "Erreur réseau"}"
            else -> "Failed to restore from cloud: ${e.localizedMessage ?: "Network error"}"
        }
        CloudSyncResult(success = false, message = errMsg)
    }
}

internal suspend fun FirestoreCloudRepository.performPullCollectionsFromCloud(
    appContext: Context,
    db: FirebaseFirestore,
    knownCache: FirestoreKnownIdsCache,
    collections: Set<String>,
    localRepo: IndividualRepository,
    lang: String = "ar"
): CloudSyncResult = withContext(Dispatchers.IO) {
    if (collections.isEmpty()) return@withContext CloudSyncResult(success = true)
    if (collections.containsAll(setOf("individuals", "strike_events", "cloud_states"))) {
        return@withContext pullFullBackupFromCloud(
            localRepo = localRepo,
            replaceExisting = true,
            lang = lang,
            clearLocalIfCloudEmpty = false
        )
    }
    try {
        val uid = currentUidOrNull() ?: throw IllegalStateException("Authenticated user required")
        var indsCount = 0
        var evtsCount = 0
        var statesCount = 0

        if ("individuals" in collections) {
            val indSnap = awaitFirestoreTask(db.individualsCol(uid).get(Source.SERVER))
            knownCache.replaceKnown(uid, knownCache.individuals, indSnap.documents.map { it.id })
            val individuals = indSnap.documents.mapNotNull { doc ->
                val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                CloudModelMapper.mapToIndividual(data)
            }
            localRepo.replaceIndividuals(individuals)
            indsCount = individuals.size
        }
        if ("strike_events" in collections) {
            val evtSnap = awaitFirestoreTask(db.strikeEventsCol(uid).get(Source.SERVER))
            knownCache.replaceKnown(uid, knownCache.events, evtSnap.documents.map { it.id })
            val strikeEvents = evtSnap.documents.mapNotNull { doc ->
                val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                CloudModelMapper.mapToStrikeEvent(data)
            }
            localRepo.replaceStrikeEvents(strikeEvents)
            evtsCount = strikeEvents.size
        }
        if ("cloud_states" in collections) {
            val stateSnap = awaitFirestoreTask(db.cloudStatesCol(uid).get(Source.SERVER))
            knownCache.replaceKnown(uid, knownCache.states, stateSnap.documents.map { it.id })
            val statesMap = linkedMapOf<String, JSONObject>()
            for (doc in stateSnap.documents) {
                val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: continue
                val payload = data["payload"] as? Map<*, *> ?: continue
                statesMap[doc.id] = CloudModelMapper.firestoreMapToJsonObject(payload)
            }
            if (statesMap.isNotEmpty()) {
                applyCloudStatesToLocalManagers(appContext, statesMap, replaceExisting = true)
            }
            statesCount = statesMap.size
        }

        val prefs = SecurityPreferences(appContext)
        prefs.lastCloudSyncAtMillis = System.currentTimeMillis()
        prefs.lastCloudUid = uid

        CloudSyncResult(
            success = true,
            individualsCount = indsCount,
            strikeEventsCount = evtsCount,
            statesCount = statesCount,
            restoredFromCloud = true,
            cloudWasEmpty = false,
            message = ""
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val uidForLog = currentUidOrNull() ?: "anonymous"
        FirestoreErrorHandler.logFirestoreError(e, OperationType.GET, activeDataPath(uidForLog))
        val errMsg = when (lang) {
            "ar" -> "فشل التحديث اللحظي من السحابة: ${e.localizedMessage ?: "خطأ في الاتصال"}"
            "fr" -> "Échec de la mise à jour cloud : ${e.localizedMessage ?: "Erreur réseau"}"
            else -> "Realtime cloud pull failed: ${e.localizedMessage ?: "Network error"}"
        }
        CloudSyncResult(success = false, message = errMsg)
    }
}
