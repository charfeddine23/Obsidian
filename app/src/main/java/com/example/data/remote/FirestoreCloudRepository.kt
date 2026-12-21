package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.flame.FlameManager
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.local.SecurityPreferences
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.profile.ProfileManager
import com.example.data.repository.IndividualRepository
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.XpCalculationEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class CloudSyncResult(
    val success: Boolean,
    val individualsCount: Int = 0,
    val strikeEventsCount: Int = 0,
    val statesCount: Int = 0,
    val restoredFromCloud: Boolean = false,
    val uploadedToCloud: Boolean = false,
    val cloudWasEmpty: Boolean = false,
    val message: String = ""
)

class FirestoreCloudRepository(private val appContext: Context) {

    companion object {
        private const val TAG = "FirestoreCloudRepo"
        private const val BATCH_CHUNK_LIMIT = 450
        const val STATE_FLAME = "flame_state"
        const val STATE_PROFILE = "profile_state"
        const val STATE_ROADMAP = "roadmap_state"
        const val STATE_XP_ENGINE = "xp_engine_state"
        const val STATE_PREFS = "preferences_state"
        const val STATE_KNOWLEDGE_GRAPH = "knowledge_graph_state"
    }

    private val databaseId: String by lazy {
        appContext.getString(R.string.firestore_database_id)
    }

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(databaseId).apply {
            // Literal Cloud-Only mode: use in-memory cache only, zero persistent disk cache
            runCatching {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                    .build()
            }.onFailure {
                Log.w(TAG, "Unable to configure MemoryCacheSettings: ${it.localizedMessage}")
            }
        }
    }

    private val knownCache = FirestoreKnownIdsCache()

    fun clearKnownIdsCache() {
        knownCache.clear()
    }

    fun currentUidOrNull(): String? =
        runCatching { Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() } }.getOrNull()

    suspend fun ensureUserAccountDocument(
        user: FirebaseUser,
        selectedLanguage: String,
        themeModePref: String,
        autoCloudSyncEnabled: Boolean
    ): Boolean {
        val uid = user.uid
        if (uid.isBlank()) return false
        val path = "users/$uid"
        val ref = db.userDocRef(uid)
        val safeLang = if (selectedLanguage in setOf("ar", "fr", "en")) selectedLanguage else "ar"
        val safeTheme = if (themeModePref in setOf("system", "light", "dark")) themeModePref else "system"
        val safeName = (user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "Obsidian User").take(200)

        return try {
            val snap = awaitFirestoreTask(ref.get(Source.SERVER))
            val data = linkedMapOf<String, Any>(
                "displayName" to safeName,
                "selectedLanguage" to safeLang,
                "themeMode" to safeTheme,
                "autoCloudSyncEnabled" to autoCloudSyncEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            user.email?.takeIf { it.isNotBlank() }?.let { data["email"] = it.take(320) }
            user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.let { data["photoUrl"] = it.take(500) }

            if (!snap.exists()) {
                data["userId"] = uid
                data["createdAt"] = FieldValue.serverTimestamp()
                awaitFirestoreTask(ref.set(data))
            } else {
                awaitFirestoreTask(ref.update(data))
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            false
        }
    }

    suspend fun upsertIndividual(individual: Individual): Boolean {
        val uid = currentUidOrNull() ?: return false
        if (individual.id <= 0L) return false
        val docId = CloudModelMapper.individualDocId(individual.id)
        val path = "users/$uid/individuals/$docId"
        val ref = db.individualsCol(uid).document(docId)
        return try {
            if (knownCache.isKnown(uid, knownCache.individuals, docId)) {
                try {
                    awaitFirestoreTask(ref.update(CloudModelMapper.individualToMap(individual, includeCreatedAt = false)))
                } catch (fe: FirebaseFirestoreException) {
                    if (fe.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        awaitFirestoreTask(ref.set(CloudModelMapper.individualToMap(individual, includeCreatedAt = true)))
                    } else {
                        throw fe
                    }
                }
            } else {
                val exists = awaitFirestoreTask(ref.get(Source.SERVER)).exists()
                val payload = CloudModelMapper.individualToMap(individual, includeCreatedAt = !exists)
                if (exists) {
                    awaitFirestoreTask(ref.update(payload))
                } else {
                    try {
                        awaitFirestoreTask(ref.set(payload))
                    } catch (fe: FirebaseFirestoreException) {
                        if (fe.code == FirebaseFirestoreException.Code.ALREADY_EXISTS ||
                            fe.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                        ) {
                            awaitFirestoreTask(ref.update(CloudModelMapper.individualToMap(individual, includeCreatedAt = false)))
                        } else {
                            throw fe
                        }
                    }
                }
                knownCache.markKnown(uid, knownCache.individuals, docId)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            false
        }
    }

    suspend fun deleteIndividualAndEvents(individualLocalId: Long, eventIdsToDelete: List<Long>): Boolean {
        val uid = currentUidOrNull() ?: return false
        if (individualLocalId <= 0L) return false
        val docId = CloudModelMapper.individualDocId(individualLocalId)
        val path = "users/$uid/individuals/$docId"
        return try {
            val refsToDelete = buildList {
                add(db.individualsCol(uid).document(docId))
                eventIdsToDelete.forEach { evId ->
                    if (evId > 0L) {
                        add(db.strikeEventsCol(uid).document(CloudModelMapper.strikeEventDocId(evId)))
                    }
                }
            }
            refsToDelete.chunked(BATCH_CHUNK_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                awaitFirestoreTask(batch.commit())
            }
            knownCache.markUnknown(uid, knownCache.individuals, docId)
            eventIdsToDelete.forEach { evId ->
                if (evId > 0L) knownCache.markUnknown(uid, knownCache.events, CloudModelMapper.strikeEventDocId(evId))
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, path)
            false
        }
    }

    suspend fun upsertStrikeEvent(event: StrikeEvent): Boolean {
        val uid = currentUidOrNull() ?: return false
        if (event.id <= 0L) return false
        val docId = CloudModelMapper.strikeEventDocId(event.id)
        val path = "users/$uid/strike_events/$docId"
        val ref = db.strikeEventsCol(uid).document(docId)
        return try {
            if (knownCache.isKnown(uid, knownCache.events, docId)) {
                try {
                    awaitFirestoreTask(ref.update(CloudModelMapper.strikeEventToMap(event, includeCreatedAt = false)))
                } catch (fe: FirebaseFirestoreException) {
                    if (fe.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        awaitFirestoreTask(ref.set(CloudModelMapper.strikeEventToMap(event, includeCreatedAt = true)))
                    } else {
                        throw fe
                    }
                }
            } else {
                val exists = awaitFirestoreTask(ref.get(Source.SERVER)).exists()
                val payload = CloudModelMapper.strikeEventToMap(event, includeCreatedAt = !exists)
                if (exists) {
                    awaitFirestoreTask(ref.update(payload))
                } else {
                    try {
                        awaitFirestoreTask(ref.set(payload))
                    } catch (fe: FirebaseFirestoreException) {
                        if (fe.code == FirebaseFirestoreException.Code.ALREADY_EXISTS ||
                            fe.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                        ) {
                            awaitFirestoreTask(ref.update(CloudModelMapper.strikeEventToMap(event, includeCreatedAt = false)))
                        } else {
                            throw fe
                        }
                    }
                }
                knownCache.markKnown(uid, knownCache.events, docId)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            false
        }
    }

    suspend fun deleteStrikeEvent(eventId: Long): Boolean {
        val uid = currentUidOrNull() ?: return false
        if (eventId <= 0L) return false
        val docId = CloudModelMapper.strikeEventDocId(eventId)
        val path = "users/$uid/strike_events/$docId"
        return try {
            awaitFirestoreTask(db.strikeEventsCol(uid).document(docId).delete())
            knownCache.markUnknown(uid, knownCache.events, docId)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, path)
            false
        }
    }

    suspend fun upsertBatch(
        individuals: List<Individual> = emptyList(),
        strikeEvents: List<StrikeEvent> = emptyList()
    ): Boolean = withContext(Dispatchers.IO) {
        val uid = currentUidOrNull() ?: return@withContext false
        val validInds = individuals.filter { it.id > 0L }.distinctBy { it.id }
        val validEvts = strikeEvents.filter { it.id > 0L }.distinctBy { it.id }
        if (validInds.isEmpty() && validEvts.isEmpty()) return@withContext true

        try {
            val needIndCheck = validInds.any {
                !knownCache.isKnown(uid, knownCache.individuals, CloudModelMapper.individualDocId(it.id))
            }
            val serverIndIds = if (needIndCheck) {
                awaitFirestoreTask(db.individualsCol(uid).get(Source.SERVER)).documents.map { it.id }.toSet().also {
                    knownCache.replaceKnown(uid, knownCache.individuals, it)
                }
            } else {
                emptySet()
            }

            val needEvtCheck = validEvts.any {
                !knownCache.isKnown(uid, knownCache.events, CloudModelMapper.strikeEventDocId(it.id))
            }
            val serverEvtIds = if (needEvtCheck) {
                awaitFirestoreTask(db.strikeEventsCol(uid).get(Source.SERVER)).documents.map { it.id }.toSet().also {
                    knownCache.replaceKnown(uid, knownCache.events, it)
                }
            } else {
                emptySet()
            }

            data class BatchDocOp(
                val docId: String,
                val isEvent: Boolean,
                val assumeExists: Boolean,
                val apply: (WriteBatch, Boolean) -> Unit
            )

            val ops = ArrayList<BatchDocOp>(validInds.size + validEvts.size)
            for (ind in validInds) {
                val docId = CloudModelMapper.individualDocId(ind.id)
                val assumeExists = knownCache.isKnown(uid, knownCache.individuals, docId) || docId in serverIndIds
                val ref = db.individualsCol(uid).document(docId)
                ops.add(
                    BatchDocOp(docId, isEvent = false, assumeExists = assumeExists) { batch, useUpdate ->
                        val payload = CloudModelMapper.individualToMap(ind, includeCreatedAt = !useUpdate)
                        if (useUpdate) batch.update(ref, payload) else batch.set(ref, payload)
                    }
                )
            }
            for (ev in validEvts) {
                val docId = CloudModelMapper.strikeEventDocId(ev.id)
                val assumeExists = knownCache.isKnown(uid, knownCache.events, docId) || docId in serverEvtIds
                val ref = db.strikeEventsCol(uid).document(docId)
                ops.add(
                    BatchDocOp(docId, isEvent = true, assumeExists = assumeExists) { batch, useUpdate ->
                        val payload = CloudModelMapper.strikeEventToMap(ev, includeCreatedAt = !useUpdate)
                        if (useUpdate) batch.update(ref, payload) else batch.set(ref, payload)
                    }
                )
            }

            for (chunk in ops.chunked(BATCH_CHUNK_LIMIT)) {
                try {
                    val batch = db.batch()
                    chunk.forEach { op -> op.apply(batch, op.assumeExists) }
                    awaitFirestoreTask(batch.commit())
                } catch (fe: FirebaseFirestoreException) {
                    if (fe.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        val freshIndIds = awaitFirestoreTask(db.individualsCol(uid).get(Source.SERVER)).documents.map { it.id }.toSet().also {
                            knownCache.replaceKnown(uid, knownCache.individuals, it)
                        }
                        val freshEvtIds = awaitFirestoreTask(db.strikeEventsCol(uid).get(Source.SERVER)).documents.map { it.id }.toSet().also {
                            knownCache.replaceKnown(uid, knownCache.events, it)
                        }
                        val retryBatch = db.batch()
                        chunk.forEach { op ->
                            val reallyExists = if (op.isEvent) op.docId in freshEvtIds else op.docId in freshIndIds
                            op.apply(retryBatch, reallyExists)
                        }
                        awaitFirestoreTask(retryBatch.commit())
                    } else {
                        throw fe
                    }
                }
            }

            validInds.forEach { knownCache.markKnown(uid, knownCache.individuals, CloudModelMapper.individualDocId(it.id)) }
            validEvts.forEach { knownCache.markKnown(uid, knownCache.events, CloudModelMapper.strikeEventDocId(it.id)) }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, "users/$uid/batch")
            false
        }
    }

    suspend fun upsertCloudState(stateType: String, jsonPayload: JSONObject): Boolean {
        val uid = currentUidOrNull() ?: return false
        val path = "users/$uid/cloud_states/$stateType"
        val ref = db.cloudStatesCol(uid).document(stateType)
        return try {
            if (knownCache.isKnown(uid, knownCache.states, stateType)) {
                try {
                    awaitFirestoreTask(
                        ref.update(
                            CloudModelMapper.cloudStateToMap(
                                stateType = stateType,
                                payloadJson = jsonPayload,
                                includeCreatedAt = false
                            )
                        )
                    )
                } catch (fe: FirebaseFirestoreException) {
                    if (fe.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        awaitFirestoreTask(
                            ref.set(
                                CloudModelMapper.cloudStateToMap(
                                    stateType = stateType,
                                    payloadJson = jsonPayload,
                                    includeCreatedAt = true
                                )
                            )
                        )
                    } else {
                        throw fe
                    }
                }
            } else {
                val exists = awaitFirestoreTask(ref.get(Source.SERVER)).exists()
                val data = CloudModelMapper.cloudStateToMap(
                    stateType = stateType,
                    payloadJson = jsonPayload,
                    includeCreatedAt = !exists
                )
                if (exists) {
                    awaitFirestoreTask(ref.update(data))
                } else {
                    try {
                        awaitFirestoreTask(ref.set(data))
                    } catch (fe: FirebaseFirestoreException) {
                        if (fe.code == FirebaseFirestoreException.Code.ALREADY_EXISTS ||
                            fe.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                        ) {
                            awaitFirestoreTask(
                                ref.update(
                                    CloudModelMapper.cloudStateToMap(
                                        stateType = stateType,
                                        payloadJson = jsonPayload,
                                        includeCreatedAt = false
                                    )
                                )
                            )
                        } else {
                            throw fe
                        }
                    }
                }
                knownCache.markKnown(uid, knownCache.states, stateType)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            false
        }
    }

    suspend fun pushAllSubsystemsToCloud(): Boolean = withContext(Dispatchers.IO) {
        val uid = currentUidOrNull() ?: return@withContext false
        val snapshots = listOf(
            STATE_FLAME to FlameManager.exportSnapshot(appContext),
            STATE_PROFILE to ProfileManager.exportSnapshot(appContext),
            STATE_ROADMAP to RoadmapManager.exportSnapshot(appContext),
            STATE_XP_ENGINE to XpCalculationEngine.exportSnapshot(appContext),
            STATE_PREFS to SecurityPreferences(appContext).exportSnapshot(),
            STATE_KNOWLEDGE_GRAPH to KnowledgeGraphManager.exportSnapshot(appContext)
        )
        try {
            val needCheck = snapshots.any { !knownCache.isKnown(uid, knownCache.states, it.first) }
            val existingStateIds = if (needCheck) {
                awaitFirestoreTask(db.cloudStatesCol(uid).get(Source.SERVER)).documents.map { it.id }.toSet().also {
                    knownCache.replaceKnown(uid, knownCache.states, it)
                }
            } else {
                emptySet()
            }

            suspend fun commitStates(useExistingSet: Set<String>?, preferKnown: Boolean) {
                val batch = db.batch()
                for ((stateType, payload) in snapshots) {
                    val ref = db.cloudStatesCol(uid).document(stateType)
                    val exists = if (preferKnown) {
                        knownCache.isKnown(uid, knownCache.states, stateType) || (useExistingSet?.contains(stateType) == true)
                    } else {
                        useExistingSet?.contains(stateType) == true
                    }
                    val map = CloudModelMapper.cloudStateToMap(
                        stateType = stateType,
                        payloadJson = payload,
                        includeCreatedAt = !exists
                    )
                    if (exists) batch.update(ref, map) else batch.set(ref, map)
                }
                awaitFirestoreTask(batch.commit())
            }

            try {
                commitStates(existingStateIds, preferKnown = true)
            } catch (fe: FirebaseFirestoreException) {
                if (fe.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    val freshIds = awaitFirestoreTask(db.cloudStatesCol(uid).get(Source.SERVER)).documents.map { it.id }.toSet().also {
                        knownCache.replaceKnown(uid, knownCache.states, it)
                    }
                    commitStates(freshIds, preferKnown = false)
                } else {
                    throw fe
                }
            }

            snapshots.forEach { knownCache.markKnown(uid, knownCache.states, it.first) }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, "users/$uid/cloud_states")
            var allSucceeded = true
            for ((stateType, payload) in snapshots) {
                val ok = upsertCloudState(stateType, payload)
                if (!ok) allSucceeded = false
            }
            allSucceeded
        }
    }

    suspend fun pushFullBackupToCloud(
        localRepo: IndividualRepository,
        lang: String = "ar",
        pruneDeleted: Boolean = false
    ): CloudSyncResult = performPushFullBackupToCloud(
        appContext = appContext,
        db = db,
        knownCache = knownCache,
        batchChunkLimit = BATCH_CHUNK_LIMIT,
        localRepo = localRepo,
        lang = lang,
        pruneDeleted = pruneDeleted
    )

    suspend fun pullFullBackupFromCloud(
        localRepo: IndividualRepository,
        replaceExisting: Boolean,
        lang: String = "ar",
        clearLocalIfCloudEmpty: Boolean = false
    ): CloudSyncResult = performPullFullBackupFromCloud(
        appContext = appContext,
        db = db,
        knownCache = knownCache,
        localRepo = localRepo,
        replaceExisting = replaceExisting,
        lang = lang,
        clearLocalIfCloudEmpty = clearLocalIfCloudEmpty
    )

    suspend fun pullCollectionsFromCloud(
        collections: Set<String>,
        localRepo: IndividualRepository,
        lang: String = "ar"
    ): CloudSyncResult = performPullCollectionsFromCloud(
        appContext = appContext,
        db = db,
        knownCache = knownCache,
        collections = collections,
        localRepo = localRepo,
        lang = lang
    )

    suspend fun initialSyncOnSignIn(
        localRepo: IndividualRepository,
        lang: String = "ar"
    ): CloudSyncResult = performInitialSyncOnSignIn(
        appContext = appContext,
        db = db,
        knownCache = knownCache,
        tag = TAG,
        localRepo = localRepo,
        lang = lang
    )

    fun startRealtimeListeners(
        uid: String,
        onRemoteChanged: (collectionName: String) -> Unit
    ): () -> Unit = attachFirestoreRealtimeListeners(
        db = db,
        knownCache = knownCache,
        uid = uid,
        onRemoteChanged = onRemoteChanged
    )
}
