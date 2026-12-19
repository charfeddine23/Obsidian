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
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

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
        private const val PAGE_SIZE = 500L
        private const val MAX_TOMBSTONES = 500
        private const val RECENT_WRITE_ECHO_WINDOW_MS = 1_500L
        const val STATE_FLAME = "flame_state"
        const val STATE_PROFILE = "profile_state"
        const val STATE_ROADMAP = "roadmap_state"
        const val STATE_XP_ENGINE = "xp_engine_state"
        const val STATE_PREFS = "preferences_state"
        const val STATE_KNOWLEDGE_GRAPH = "knowledge_graph_state"
        const val STATE_TOMBSTONES = "tombstones_state"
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

    private val knownCacheLock = Any()
    private var knownCacheUid: String? = null
    private val knownIndividualIds = HashSet<String>()
    private val knownEventIds = HashSet<String>()
    private val knownStateIds = HashSet<String>()

    private val inFlightLocalWrites = AtomicInteger(0)
    @Volatile
    private var lastLocalWriteCompletedAtMillis: Long = 0L

    private val tombstonesLock = Any()
    private val deletedIndividualDocIds = LinkedHashMap<String, Long>()
    private val deletedEventDocIds = LinkedHashMap<String, Long>()

    fun isInFlightOrRecentWrite(): Boolean {
        if (inFlightLocalWrites.get() > 0) return true
        val elapsed = System.currentTimeMillis() - lastLocalWriteCompletedAtMillis
        return lastLocalWriteCompletedAtMillis > 0L && elapsed in 0L until RECENT_WRITE_ECHO_WINDOW_MS
    }

    fun recordDeletedIndividualTombstone(docId: String, timestamp: Long = System.currentTimeMillis()) {
        if (docId.isBlank()) return
        synchronized(tombstonesLock) {
            deletedIndividualDocIds[docId] = timestamp
            pruneTombstonesLocked(deletedIndividualDocIds)
        }
    }

    fun recordDeletedEventTombstone(docId: String, timestamp: Long = System.currentTimeMillis()) {
        if (docId.isBlank()) return
        synchronized(tombstonesLock) {
            deletedEventDocIds[docId] = timestamp
            pruneTombstonesLocked(deletedEventDocIds)
        }
    }

    private fun pruneTombstonesLocked(map: LinkedHashMap<String, Long>) {
        if (map.size <= MAX_TOMBSTONES) return
        val sortedKeysToDrop = map.entries
            .sortedBy { it.value }
            .take(map.size - MAX_TOMBSTONES)
            .map { it.key }
        sortedKeysToDrop.forEach { map.remove(it) }
    }

    private fun buildTombstonesJsonLocked(): JSONObject {
        val inds = JSONObject()
        deletedIndividualDocIds.forEach { (k, v) -> inds.put(k, v) }
        val evts = JSONObject()
        deletedEventDocIds.forEach { (k, v) -> evts.put(k, v) }
        return JSONObject().apply {
            put("individuals", inds)
            put("events", evts)
        }
    }

    private fun mergeTombstonesJson(remote: JSONObject?) {
        synchronized(tombstonesLock) {
            remote?.optJSONObject("individuals")?.let { inds ->
                inds.keys().forEach { key ->
                    val ts = inds.optLong(key, 0L)
                    if (ts > (deletedIndividualDocIds[key] ?: 0L)) {
                        deletedIndividualDocIds[key] = ts
                    }
                }
            }
            remote?.optJSONObject("events")?.let { evts ->
                evts.keys().forEach { key ->
                    val ts = evts.optLong(key, 0L)
                    if (ts > (deletedEventDocIds[key] ?: 0L)) {
                        deletedEventDocIds[key] = ts
                    }
                }
            }
            pruneTombstonesLocked(deletedIndividualDocIds)
            pruneTombstonesLocked(deletedEventDocIds)
        }
    }

    private fun snapshotTombstones(): Pair<Map<String, Long>, Map<String, Long>> =
        synchronized(tombstonesLock) {
            LinkedHashMap(deletedIndividualDocIds) to LinkedHashMap(deletedEventDocIds)
        }

    fun clearKnownIdsCache() {
        synchronized(knownCacheLock) {
            knownCacheUid = null
            knownIndividualIds.clear()
            knownEventIds.clear()
            knownStateIds.clear()
        }
        synchronized(tombstonesLock) {
            deletedIndividualDocIds.clear()
            deletedEventDocIds.clear()
        }
    }

    private fun ensureKnownUidLocked(uid: String) {
        if (knownCacheUid != uid) {
            knownCacheUid = uid
            knownIndividualIds.clear()
            knownEventIds.clear()
            knownStateIds.clear()
        }
    }

    private fun isKnown(uid: String, target: MutableSet<String>, docId: String): Boolean {
        synchronized(knownCacheLock) {
            ensureKnownUidLocked(uid)
            return docId in target
        }
    }

    private fun markKnown(uid: String, target: MutableSet<String>, docId: String) {
        synchronized(knownCacheLock) {
            ensureKnownUidLocked(uid)
            target.add(docId)
        }
    }

    private fun markUnknown(uid: String, target: MutableSet<String>, docId: String) {
        synchronized(knownCacheLock) {
            if (knownCacheUid == uid) {
                target.remove(docId)
            }
        }
    }

    private fun replaceKnown(uid: String, target: MutableSet<String>, ids: Collection<String>) {
        synchronized(knownCacheLock) {
            ensureKnownUidLocked(uid)
            target.clear()
            target.addAll(ids)
        }
    }

    private suspend fun pullCollectionPaged(collection: CollectionReference): List<DocumentSnapshot> {
        val allDocs = ArrayList<DocumentSnapshot>()
        var lastDoc: DocumentSnapshot? = null
        while (true) {
            val baseQuery = collection.orderBy(FieldPath.documentId()).limit(PAGE_SIZE)
            val query = if (lastDoc != null) baseQuery.startAfter(lastDoc) else baseQuery
            val snap = awaitTask(query.get(Source.SERVER))
            val docs = snap.documents
            if (docs.isEmpty()) break
            allDocs.addAll(docs)
            if (docs.size < PAGE_SIZE.toInt()) break
            lastDoc = docs.last()
        }
        return allDocs
    }

    fun currentUidOrNull(): String? =
        runCatching { Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() } }.getOrNull()

    private fun requireUserId(): String =
        currentUidOrNull() ?: throw IllegalStateException("Authenticated user required")

    private fun userDocRef(uid: String) =
        db.collection("users").document(uid)

    private fun individualsCol(uid: String) =
        userDocRef(uid).collection("individuals")

    private fun strikeEventsCol(uid: String) =
        userDocRef(uid).collection("strike_events")

    private fun cloudStatesCol(uid: String) =
        userDocRef(uid).collection("cloud_states")

    private suspend fun <T> awaitTask(task: Task<T>): T =
        suspendCancellableCoroutine { cont ->
            task.addOnCompleteListener { completed ->
                if (!cont.isActive) return@addOnCompleteListener
                val err = completed.exception
                if (err != null) {
                    cont.resumeWithException(err)
                } else if (completed.isCanceled) {
                    cont.cancel()
                } else {
                    @Suppress("UNCHECKED_CAST")
                    cont.resume(completed.result as T)
                }
            }
        }

    suspend fun ensureUserAccountDocument(
        user: FirebaseUser,
        selectedLanguage: String,
        themeModePref: String,
        autoCloudSyncEnabled: Boolean
    ): Boolean {
        val uid = user.uid
        if (uid.isBlank()) return false
        val path = "users/$uid"
        val ref = userDocRef(uid)
        val safeLang = if (selectedLanguage in setOf("ar", "fr", "en")) selectedLanguage else "ar"
        val safeTheme = if (themeModePref in setOf("system", "light", "dark")) themeModePref else "system"
        val safeName = (user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "Obsidian User").take(200)

        return try {
            val snap = awaitTask(ref.get(Source.SERVER))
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
                awaitTask(ref.set(data))
            } else {
                awaitTask(ref.update(data))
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
        val docId = CloudModelMapper.individualDocId(individual)
        val path = "users/$uid/individuals/$docId"
        val ref = individualsCol(uid).document(docId)
        inFlightLocalWrites.incrementAndGet()
        return try {
            if (isKnown(uid, knownIndividualIds, docId)) {
                try {
                    awaitTask(ref.update(CloudModelMapper.individualToMap(individual, includeCreatedAt = false)))
                } catch (fe: FirebaseFirestoreException) {
                    if (fe.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        awaitTask(ref.set(CloudModelMapper.individualToMap(individual, includeCreatedAt = true)))
                    } else {
                        throw fe
                    }
                }
            } else {
                val exists = awaitTask(ref.get(Source.SERVER)).exists()
                val payload = CloudModelMapper.individualToMap(individual, includeCreatedAt = !exists)
                if (exists) {
                    awaitTask(ref.update(payload))
                } else {
                    awaitTask(ref.set(payload))
                }
                markKnown(uid, knownIndividualIds, docId)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            false
        } finally {
            lastLocalWriteCompletedAtMillis = System.currentTimeMillis()
            inFlightLocalWrites.decrementAndGet()
        }
    }

    suspend fun deleteIndividualDocs(indDocId: String, eventDocIds: List<String>): Boolean {
        val uid = currentUidOrNull() ?: return false
        if (indDocId.isBlank()) return false
        val path = "users/$uid/individuals/$indDocId"
        inFlightLocalWrites.incrementAndGet()
        return try {
            val refsToDelete = buildList {
                add(individualsCol(uid).document(indDocId))
                eventDocIds.filter { it.isNotBlank() }.distinct().forEach { evDocId ->
                    add(strikeEventsCol(uid).document(evDocId))
                }
            }
            refsToDelete.chunked(BATCH_CHUNK_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                awaitTask(batch.commit())
            }
            val now = System.currentTimeMillis()
            markUnknown(uid, knownIndividualIds, indDocId)
            recordDeletedIndividualTombstone(indDocId, now)
            eventDocIds.filter { it.isNotBlank() }.forEach { evDocId ->
                markUnknown(uid, knownEventIds, evDocId)
                recordDeletedEventTombstone(evDocId, now)
            }
            val tombstonesPayload = synchronized(tombstonesLock) { buildTombstonesJsonLocked() }
            upsertCloudState(STATE_TOMBSTONES, tombstonesPayload)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, path)
            false
        } finally {
            lastLocalWriteCompletedAtMillis = System.currentTimeMillis()
            inFlightLocalWrites.decrementAndGet()
        }
    }

    suspend fun deleteIndividualAndEvents(individualLocalId: Long, eventIdsToDelete: List<Long>): Boolean {
        if (individualLocalId <= 0L) return false
        val docId = CloudModelMapper.individualDocId(individualLocalId)
        val evDocIds = eventIdsToDelete.filter { it > 0L }.map { CloudModelMapper.strikeEventDocId(it) }
        return deleteIndividualDocs(docId, evDocIds)
    }

    suspend fun upsertStrikeEvent(event: StrikeEvent): Boolean {
        val uid = currentUidOrNull() ?: return false
        if (event.id <= 0L) return false
        val docId = CloudModelMapper.strikeEventDocId(event)
        val path = "users/$uid/strike_events/$docId"
        val ref = strikeEventsCol(uid).document(docId)
        inFlightLocalWrites.incrementAndGet()
        return try {
            if (isKnown(uid, knownEventIds, docId)) {
                try {
                    awaitTask(ref.update(CloudModelMapper.strikeEventToMap(event, includeCreatedAt = false)))
                } catch (fe: FirebaseFirestoreException) {
                    if (fe.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        awaitTask(ref.set(CloudModelMapper.strikeEventToMap(event, includeCreatedAt = true)))
                    } else {
                        throw fe
                    }
                }
            } else {
                val exists = awaitTask(ref.get(Source.SERVER)).exists()
                val payload = CloudModelMapper.strikeEventToMap(event, includeCreatedAt = !exists)
                if (exists) {
                    awaitTask(ref.update(payload))
                } else {
                    awaitTask(ref.set(payload))
                }
                markKnown(uid, knownEventIds, docId)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            false
        } finally {
            lastLocalWriteCompletedAtMillis = System.currentTimeMillis()
            inFlightLocalWrites.decrementAndGet()
        }
    }

    suspend fun deleteStrikeEventDoc(eventDocId: String): Boolean {
        val uid = currentUidOrNull() ?: return false
        if (eventDocId.isBlank()) return false
        val path = "users/$uid/strike_events/$eventDocId"
        inFlightLocalWrites.incrementAndGet()
        return try {
            awaitTask(strikeEventsCol(uid).document(eventDocId).delete())
            markUnknown(uid, knownEventIds, eventDocId)
            recordDeletedEventTombstone(eventDocId, System.currentTimeMillis())
            val tombstonesPayload = synchronized(tombstonesLock) { buildTombstonesJsonLocked() }
            upsertCloudState(STATE_TOMBSTONES, tombstonesPayload)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, path)
            false
        } finally {
            lastLocalWriteCompletedAtMillis = System.currentTimeMillis()
            inFlightLocalWrites.decrementAndGet()
        }
    }

    suspend fun deleteStrikeEvent(eventId: Long): Boolean {
        if (eventId <= 0L) return false
        return deleteStrikeEventDoc(CloudModelMapper.strikeEventDocId(eventId))
    }

    suspend fun upsertBatch(
        individuals: List<Individual> = emptyList(),
        strikeEvents: List<StrikeEvent> = emptyList()
    ): Boolean = withContext(Dispatchers.IO) {
        val uid = currentUidOrNull() ?: return@withContext false
        val validInds = individuals.filter { it.id > 0L }.distinctBy { CloudModelMapper.individualDocId(it) }
        val validEvts = strikeEvents.filter { it.id > 0L }.distinctBy { CloudModelMapper.strikeEventDocId(it) }
        if (validInds.isEmpty() && validEvts.isEmpty()) return@withContext true

        inFlightLocalWrites.incrementAndGet()
        try {
            val needIndCheck = validInds.any { !isKnown(uid, knownIndividualIds, CloudModelMapper.individualDocId(it)) }
            val serverIndIds = if (needIndCheck) {
                pullCollectionPaged(individualsCol(uid)).map { it.id }.toSet().also {
                    replaceKnown(uid, knownIndividualIds, it)
                }
            } else {
                emptySet()
            }

            val needEvtCheck = validEvts.any { !isKnown(uid, knownEventIds, CloudModelMapper.strikeEventDocId(it)) }
            val serverEvtIds = if (needEvtCheck) {
                pullCollectionPaged(strikeEventsCol(uid)).map { it.id }.toSet().also {
                    replaceKnown(uid, knownEventIds, it)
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
                val docId = CloudModelMapper.individualDocId(ind)
                val assumeExists = isKnown(uid, knownIndividualIds, docId) || docId in serverIndIds
                val ref = individualsCol(uid).document(docId)
                ops.add(
                    BatchDocOp(docId, isEvent = false, assumeExists = assumeExists) { batch, useUpdate ->
                        val payload = CloudModelMapper.individualToMap(ind, includeCreatedAt = !useUpdate)
                        if (useUpdate) batch.update(ref, payload) else batch.set(ref, payload)
                    }
                )
            }
            for (ev in validEvts) {
                val docId = CloudModelMapper.strikeEventDocId(ev)
                val assumeExists = isKnown(uid, knownEventIds, docId) || docId in serverEvtIds
                val ref = strikeEventsCol(uid).document(docId)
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
                    awaitTask(batch.commit())
                } catch (fe: FirebaseFirestoreException) {
                    if (fe.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        val freshIndIds = pullCollectionPaged(individualsCol(uid)).map { it.id }.toSet().also {
                            replaceKnown(uid, knownIndividualIds, it)
                        }
                        val freshEvtIds = pullCollectionPaged(strikeEventsCol(uid)).map { it.id }.toSet().also {
                            replaceKnown(uid, knownEventIds, it)
                        }
                        val retryBatch = db.batch()
                        chunk.forEach { op ->
                            val reallyExists = if (op.isEvent) op.docId in freshEvtIds else op.docId in freshIndIds
                            op.apply(retryBatch, reallyExists)
                        }
                        awaitTask(retryBatch.commit())
                    } else {
                        throw fe
                    }
                }
                chunk.forEach { op ->
                    if (op.isEvent) markKnown(uid, knownEventIds, op.docId)
                    else markKnown(uid, knownIndividualIds, op.docId)
                }
            }

            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, "users/$uid/batch")
            false
        } finally {
            lastLocalWriteCompletedAtMillis = System.currentTimeMillis()
            inFlightLocalWrites.decrementAndGet()
        }
    }

    suspend fun upsertCloudState(stateType: String, jsonPayload: JSONObject): Boolean {
        val uid = currentUidOrNull() ?: return false
        val path = "users/$uid/cloud_states/$stateType"
        val ref = cloudStatesCol(uid).document(stateType)
        return try {
            if (isKnown(uid, knownStateIds, stateType)) {
                try {
                    awaitTask(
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
                        awaitTask(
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
                val exists = awaitTask(ref.get(Source.SERVER)).exists()
                val data = CloudModelMapper.cloudStateToMap(
                    stateType = stateType,
                    payloadJson = jsonPayload,
                    includeCreatedAt = !exists
                )
                if (exists) {
                    awaitTask(ref.update(data))
                } else {
                    awaitTask(ref.set(data))
                }
                markKnown(uid, knownStateIds, stateType)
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
            val needCheck = snapshots.any { !isKnown(uid, knownStateIds, it.first) }
            val existingStateIds = if (needCheck) {
                awaitTask(cloudStatesCol(uid).get(Source.SERVER)).documents.map { it.id }.toSet().also {
                    replaceKnown(uid, knownStateIds, it)
                }
            } else {
                emptySet()
            }

            suspend fun commitStates(useExistingSet: Set<String>?, preferKnown: Boolean) {
                val batch = db.batch()
                for ((stateType, payload) in snapshots) {
                    val ref = cloudStatesCol(uid).document(stateType)
                    val exists = if (preferKnown) {
                        isKnown(uid, knownStateIds, stateType) || (useExistingSet?.contains(stateType) == true)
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
                awaitTask(batch.commit())
            }

            try {
                commitStates(existingStateIds, preferKnown = true)
            } catch (fe: FirebaseFirestoreException) {
                if (fe.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    val freshIds = awaitTask(cloudStatesCol(uid).get(Source.SERVER)).documents.map { it.id }.toSet().also {
                        replaceKnown(uid, knownStateIds, it)
                    }
                    commitStates(freshIds, preferKnown = false)
                } else {
                    throw fe
                }
            }

            snapshots.forEach { markKnown(uid, knownStateIds, it.first) }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, "users/$uid/cloud_states")
            false
        }
    }

    /**
     * Uploads entire local state (Individuals, StrikeEvents, Flame, Profile, Roadmap, XP Engine, Prefs, Graph)
     * into `/users/{uid}/...` in batches <= 450 ops, preserving `createdAt` on existing docs
     * and pruning obsolete cloud items that were deleted locally.
     */
    suspend fun pushFullBackupToCloud(
        localRepo: IndividualRepository,
        lang: String = "ar",
        pruneDeleted: Boolean = true
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        val prefs = SecurityPreferences(appContext)
        inFlightLocalWrites.incrementAndGet()
        try {
            val uid = requireUserId()
            val user = Firebase.auth.currentUser
            if (user != null) {
                val accountOk = ensureUserAccountDocument(
                    user = user,
                    selectedLanguage = prefs.selectedLanguage,
                    themeModePref = prefs.themeMode.prefValue,
                    autoCloudSyncEnabled = prefs.isAutoCloudSyncEnabled
                )
                if (!accountOk) {
                    val failMsg = when (lang) {
                        "ar" -> "تعذّر تحديث وثيقة الحساب على السحابة قبل المزامنة."
                        "fr" -> "Impossible de mettre à jour le document du compte avant la synchronisation."
                        else -> "Failed to update account document on cloud before syncing."
                    }
                    return@withContext CloudSyncResult(success = false, message = failMsg)
                }
            }

            val individuals = localRepo.getAllIndividualsList()
            val strikeEvents = localRepo.getAllStrikeEventsList()

            val existingIndDocs = pullCollectionPaged(individualsCol(uid))
            val existingIndIds = existingIndDocs.map { it.id }.toSet()
            val localIndIds = individuals.filter { it.id > 0L }.map { CloudModelMapper.individualDocId(it) }.toSet()

            val existingEvtDocs = pullCollectionPaged(strikeEventsCol(uid))
            val existingEvtIds = existingEvtDocs.map { it.id }.toSet()
            val localEvtIds = strikeEvents.filter { it.id > 0L }.map { CloudModelMapper.strikeEventDocId(it) }.toSet()

            val existingStatesSnap = awaitTask(cloudStatesCol(uid).get(Source.SERVER))
            val existingStateIds = existingStatesSnap.documents.map { it.id }.toSet()

            data class SyncOp(
                val kind: String,
                val docId: String,
                val isDelete: Boolean,
                val apply: (WriteBatch) -> Unit
            )

            val ops = mutableListOf<SyncOp>()
            val now = System.currentTimeMillis()

            for (ind in individuals) {
                if (ind.id <= 0L) continue
                val docId = CloudModelMapper.individualDocId(ind)
                val ref = individualsCol(uid).document(docId)
                val exists = docId in existingIndIds
                val map = CloudModelMapper.individualToMap(ind, includeCreatedAt = !exists)
                ops.add(SyncOp("ind", docId, isDelete = false) { batch ->
                    if (exists) batch.update(ref, map) else batch.set(ref, map)
                })
            }
            if (pruneDeleted) {
                for (staleId in existingIndIds - localIndIds) {
                    val ref = individualsCol(uid).document(staleId)
                    recordDeletedIndividualTombstone(staleId, now)
                    ops.add(SyncOp("ind", staleId, isDelete = true) { batch -> batch.delete(ref) })
                }
            }

            for (ev in strikeEvents) {
                if (ev.id <= 0L) continue
                val docId = CloudModelMapper.strikeEventDocId(ev)
                val ref = strikeEventsCol(uid).document(docId)
                val exists = docId in existingEvtIds
                val map = CloudModelMapper.strikeEventToMap(ev, includeCreatedAt = !exists)
                ops.add(SyncOp("evt", docId, isDelete = false) { batch ->
                    if (exists) batch.update(ref, map) else batch.set(ref, map)
                })
            }
            if (pruneDeleted) {
                for (staleId in existingEvtIds - localEvtIds) {
                    val ref = strikeEventsCol(uid).document(staleId)
                    recordDeletedEventTombstone(staleId, now)
                    ops.add(SyncOp("evt", staleId, isDelete = true) { batch -> batch.delete(ref) })
                }
            }

            val states = listOf(
                STATE_FLAME to FlameManager.exportSnapshot(appContext),
                STATE_PROFILE to ProfileManager.exportSnapshot(appContext),
                STATE_ROADMAP to RoadmapManager.exportSnapshot(appContext),
                STATE_XP_ENGINE to XpCalculationEngine.exportSnapshot(appContext),
                STATE_PREFS to prefs.exportSnapshot(),
                STATE_KNOWLEDGE_GRAPH to KnowledgeGraphManager.exportSnapshot(appContext),
                STATE_TOMBSTONES to synchronized(tombstonesLock) { buildTombstonesJsonLocked() }
            )
            for ((stateKey, payload) in states) {
                val ref = cloudStatesCol(uid).document(stateKey)
                val exists = stateKey in existingStateIds
                val map = CloudModelMapper.cloudStateToMap(
                    stateType = stateKey,
                    payloadJson = payload,
                    includeCreatedAt = !exists
                )
                ops.add(SyncOp("state", stateKey, isDelete = false) { batch ->
                    if (exists) batch.update(ref, map) else batch.set(ref, map)
                })
            }

            ops.add(SyncOp("user", uid, isDelete = false) { batch ->
                batch.update(
                    userDocRef(uid),
                    mapOf(
                        "lastSyncAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            })

            ops.chunked(BATCH_CHUNK_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { op -> op.apply(batch) }
                awaitTask(batch.commit())
                // Update known ID cache incrementally per committed chunk
                chunk.forEach { op ->
                    when (op.kind) {
                        "ind" -> if (op.isDelete) markUnknown(uid, knownIndividualIds, op.docId) else markKnown(uid, knownIndividualIds, op.docId)
                        "evt" -> if (op.isDelete) markUnknown(uid, knownEventIds, op.docId) else markKnown(uid, knownEventIds, op.docId)
                        "state" -> markKnown(uid, knownStateIds, op.docId)
                    }
                }
            }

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
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, "users/$uidForLog")
            val errMsg = when (lang) {
                "ar" -> "تعذّرت المزامنة مع السحابة: ${e.localizedMessage ?: "خطأ في الاتصال"}"
                "fr" -> "Échec de synchronisation cloud : ${e.localizedMessage ?: "Erreur réseau"}"
                else -> "Cloud sync failed: ${e.localizedMessage ?: "Network error"}"
            }
            CloudSyncResult(success = false, message = errMsg)
        } finally {
            lastLocalWriteCompletedAtMillis = System.currentTimeMillis()
            inFlightLocalWrites.decrementAndGet()
        }
    }

    private fun applyStatesToLocalManagers(
        statesMap: Map<String, JSONObject>,
        replaceExisting: Boolean,
        restorePrefs: Boolean = replaceExisting,
        onlyKeys: Set<String>? = null
    ) {
        fun pick(key: String): JSONObject? =
            if (onlyKeys == null || key in onlyKeys) statesMap[key] else null

        pick(STATE_PROFILE)?.let { ProfileManager.restoreSnapshot(appContext, it, replaceExisting) }
        pick(STATE_FLAME)?.let { FlameManager.restoreSnapshot(appContext, it, replaceExisting) }
        pick(STATE_ROADMAP)?.let { RoadmapManager.restoreSnapshot(appContext, it, replaceExisting) }
        pick(STATE_XP_ENGINE)?.let { XpCalculationEngine.restoreSnapshot(appContext, it, replaceExisting) }
        pick(STATE_KNOWLEDGE_GRAPH)?.let { KnowledgeGraphManager.restoreSnapshot(appContext, it, replaceExisting) }
        if (restorePrefs) {
            pick(STATE_PREFS)?.let { remotePrefs ->
                val secPrefs = SecurityPreferences(appContext)
                if (replaceExisting) {
                    secPrefs.restoreSnapshot(remotePrefs)
                } else {
                    val mergedPrefs = secPrefs.exportSnapshot()
                    remotePrefs.keys().forEach { key ->
                        mergedPrefs.put(key, remotePrefs.get(key))
                    }
                    secPrefs.restoreSnapshot(mergedPrefs)
                }
            }
        }
    }

    /**
     * Downloads cloud records and subsystem snapshots directly from Firestore server (`Source.SERVER`)
     * and restores them into Room + local managers using bounded pagination.
     */
    suspend fun pullFullBackupFromCloud(
        localRepo: IndividualRepository,
        replaceExisting: Boolean,
        lang: String = "ar",
        clearLocalIfCloudEmpty: Boolean = false
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        try {
            val uid = requireUserId()
            val indDocs = pullCollectionPaged(individualsCol(uid))
            val evtDocs = pullCollectionPaged(strikeEventsCol(uid))
            val stateSnap = awaitTask(cloudStatesCol(uid).get(Source.SERVER))

            replaceKnown(uid, knownIndividualIds, indDocs.map { it.id })
            replaceKnown(uid, knownEventIds, evtDocs.map { it.id })
            replaceKnown(uid, knownStateIds, stateSnap.documents.map { it.id })

            val individuals = indDocs.mapNotNull { doc ->
                val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                CloudModelMapper.mapToIndividual(data)
            }
            val strikeEvents = evtDocs.mapNotNull { doc ->
                val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                CloudModelMapper.mapToStrikeEvent(data)
            }

            val statesMap = linkedMapOf<String, JSONObject>()
            for (doc in stateSnap.documents) {
                val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: continue
                val payload = data["payload"] as? Map<*, *> ?: continue
                val json = CloudModelMapper.firestoreMapToJsonObject(payload)
                if (doc.id == STATE_TOMBSTONES) {
                    mergeTombstonesJson(json)
                } else {
                    statesMap[doc.id] = json
                }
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

            applyStatesToLocalManagers(statesMap, replaceExisting)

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
            FirestoreErrorHandler.logFirestoreError(e, OperationType.GET, "users/$uidForLog")
            val errMsg = when (lang) {
                "ar" -> "فشل استيراد البيانات من السحابة: ${e.localizedMessage ?: "خطأ في الاتصال"}"
                "fr" -> "Échec de restauration cloud : ${e.localizedMessage ?: "Erreur réseau"}"
                else -> "Failed to restore from cloud: ${e.localizedMessage ?: "Network error"}"
            }
            CloudSyncResult(success = false, message = errMsg)
        }
    }

    /**
     * Timestamp-aware bidirectional reconciliation on sign-in or reconnect:
     * - Ensures /users/{uid} account document exists
     * - If cloud is completely empty and local is empty -> signals `cloudWasEmpty = true`
     * - If switched UID or local DB is empty while cloud has data -> restores cloud directly
     * - If local DB has data while cloud is empty -> uploads local records to cloud
     * - If both local & cloud have data for the same UID -> merges records by timestamp
     *   (`updatedAt` / `clientTimestamp` / `clientUpdatedAt`), restores newer cloud slices locally,
     *   and batch-uploads newer local diffs back to Firestore.
     */
    suspend fun initialSyncOnSignIn(
        localRepo: IndividualRepository,
        lang: String = "ar"
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        val prefs = SecurityPreferences(appContext)
        try {
            val uid = requireUserId()
            val user = Firebase.auth.currentUser

            val indDocs = pullCollectionPaged(individualsCol(uid))
            val evtDocs = pullCollectionPaged(strikeEventsCol(uid))
            val stateSnap = awaitTask(cloudStatesCol(uid).get(Source.SERVER))

            replaceKnown(uid, knownIndividualIds, indDocs.map { it.id })
            replaceKnown(uid, knownEventIds, evtDocs.map { it.id })
            replaceKnown(uid, knownStateIds, stateSnap.documents.map { it.id })

            val cloudInds = indDocs.mapNotNull { doc ->
                val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                CloudModelMapper.mapToIndividual(data)
            }
            val cloudEvts = evtDocs.mapNotNull { doc ->
                val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                CloudModelMapper.mapToStrikeEvent(data)
            }
            val cloudStatesMap = linkedMapOf<String, JSONObject>()
            val cloudStateTimestamps = linkedMapOf<String, Long>()
            for (doc in stateSnap.documents) {
                val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: continue
                val clientTs = (data["clientUpdatedAt"] as? Number)?.toLong() ?: 0L
                val payload = data["payload"] as? Map<*, *> ?: continue
                val json = CloudModelMapper.firestoreMapToJsonObject(payload)
                if (doc.id == STATE_TOMBSTONES) {
                    mergeTombstonesJson(json)
                } else {
                    cloudStatesMap[doc.id] = json
                    cloudStateTimestamps[doc.id] = clientTs
                }
            }
            val (indTombstones, evtTombstones) = snapshotTombstones()

            if (user != null) {
                val cloudPrefs = cloudStatesMap[STATE_PREFS]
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
                    applyStatesToLocalManagers(cloudStatesMap, replaceExisting = true)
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
                    fun indMergeKey(item: Individual): String =
                        item.syncId.takeIf { it.isNotBlank() }?.let { "s:$it" } ?: "id:${item.id}"

                    fun evtMergeKey(item: StrikeEvent): String =
                        item.syncId.takeIf { it.isNotBlank() }?.let { "s:$it" } ?: "id:${item.id}"

                    val localIndByKey = localInds.associateBy { indMergeKey(it) }
                    val cloudIndByKey = cloudInds.associateBy { indMergeKey(it) }
                    val allIndKeys = (localIndByKey.keys + cloudIndByKey.keys).sorted()

                    val mergedInds = ArrayList<Individual>(allIndKeys.size)
                    val indsToUpload = ArrayList<Individual>()
                    var localChangedFromCloud = false
                    var usedLocalId = maxOf(
                        localInds.maxOfOrNull { it.id } ?: 0L,
                        cloudInds.maxOfOrNull { it.id } ?: 0L
                    )
                    val syncIdToLocalId = LinkedHashMap<String, Long>()
                    val oldCloudIndIdToMergedId = LinkedHashMap<Long, Long>()

                    for (key in allIndKeys) {
                        val loc = localIndByKey[key]
                        val cld = cloudIndByKey[key]
                        val probe = loc ?: cld ?: continue
                        val docId = CloudModelMapper.individualDocId(probe)
                        val tombTs = indTombstones[docId] ?: 0L
                        val latestTs = maxOf(loc?.updatedAt ?: 0L, cld?.updatedAt ?: 0L)
                        if (tombTs > 0L && tombTs >= latestTs) {
                            if (loc != null) localChangedFromCloud = true
                            continue
                        }
                        when {
                            loc != null && cld == null -> {
                                mergedInds.add(loc)
                                indsToUpload.add(loc)
                                if (loc.syncId.isNotBlank()) syncIdToLocalId[loc.syncId] = loc.id
                                oldCloudIndIdToMergedId[loc.id] = loc.id
                            }
                            loc == null && cld != null -> {
                                val resolvedId = if (localInds.any { it.id == cld.id }) ++usedLocalId else cld.id
                                val adapted = if (resolvedId != cld.id) cld.copy(id = resolvedId) else cld
                                mergedInds.add(adapted)
                                if (adapted.syncId.isNotBlank()) syncIdToLocalId[adapted.syncId] = adapted.id
                                oldCloudIndIdToMergedId[cld.id] = adapted.id
                                localChangedFromCloud = true
                            }
                            loc != null && cld != null -> {
                                val winner = if (cld.updatedAt > loc.updatedAt) {
                                    if (cld != loc) localChangedFromCloud = true
                                    cld.copy(id = loc.id)
                                } else if (loc.updatedAt > cld.updatedAt) {
                                    indsToUpload.add(loc)
                                    loc
                                } else {
                                    if (cld.strikeCount > loc.strikeCount) {
                                        localChangedFromCloud = true
                                        cld.copy(id = loc.id)
                                    } else {
                                        if (loc != cld) indsToUpload.add(loc)
                                        loc
                                    }
                                }
                                mergedInds.add(winner)
                                if (winner.syncId.isNotBlank()) syncIdToLocalId[winner.syncId] = winner.id
                                oldCloudIndIdToMergedId[cld.id] = winner.id
                            }
                        }
                    }

                    val localEvtByKey = localEvts.associateBy { evtMergeKey(it) }
                    val cloudEvtByKey = cloudEvts.associateBy { evtMergeKey(it) }
                    val allEvtKeys = (localEvtByKey.keys + cloudEvtByKey.keys).sorted()

                    val mergedEvts = ArrayList<StrikeEvent>(allEvtKeys.size)
                    val evtsToUpload = ArrayList<StrikeEvent>()
                    var usedEvtId = maxOf(
                        localEvts.maxOfOrNull { it.id } ?: 0L,
                        cloudEvts.maxOfOrNull { it.id } ?: 0L
                    )

                    fun remapCloudEventParent(ev: StrikeEvent): StrikeEvent {
                        val mappedOwner = ev.individualSyncId.takeIf { it.isNotBlank() }?.let { syncIdToLocalId[it] }
                            ?: oldCloudIndIdToMergedId[ev.individualId]
                            ?: ev.individualId
                        return if (mappedOwner != ev.individualId) ev.copy(individualId = mappedOwner) else ev
                    }

                    for (key in allEvtKeys) {
                        val loc = localEvtByKey[key]
                        val cldRaw = cloudEvtByKey[key]
                        val cld = cldRaw?.let { remapCloudEventParent(it) }
                        val probe = loc ?: cld ?: continue
                        val docId = CloudModelMapper.strikeEventDocId(probe)
                        val tombTs = evtTombstones[docId] ?: 0L
                        val latestTs = maxOf(loc?.timestamp ?: 0L, cld?.timestamp ?: 0L)
                        if (tombTs > 0L && tombTs >= latestTs) {
                            if (loc != null) localChangedFromCloud = true
                            continue
                        }
                        when {
                            loc != null && cld == null -> {
                                mergedEvts.add(loc)
                                evtsToUpload.add(loc)
                            }
                            loc == null && cld != null -> {
                                val resolvedId = if (localEvts.any { it.id == cld.id }) ++usedEvtId else cld.id
                                mergedEvts.add(if (resolvedId != cld.id) cld.copy(id = resolvedId) else cld)
                                localChangedFromCloud = true
                            }
                            loc != null && cld != null -> {
                                if (cld.timestamp > loc.timestamp) {
                                    val adapted = cld.copy(id = loc.id)
                                    mergedEvts.add(adapted)
                                    if (adapted != loc) localChangedFromCloud = true
                                } else if (loc.timestamp > cld.timestamp) {
                                    mergedEvts.add(loc)
                                    evtsToUpload.add(loc)
                                } else {
                                    if (cld != loc && (cld.hasLocation && !loc.hasLocation || cld.regionName != loc.regionName)) {
                                        mergedEvts.add(cld.copy(id = loc.id))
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
                    val newerStateKeys = cloudStateTimestamps
                        .filter { (_, ts) -> lastSyncAt == 0L || ts > lastSyncAt }
                        .keys
                    if (newerStateKeys.isNotEmpty()) {
                        applyStatesToLocalManagers(
                            statesMap = cloudStatesMap,
                            replaceExisting = false,
                            restorePrefs = true,
                            onlyKeys = newerStateKeys
                        )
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
            Log.w(TAG, "Initial cloud sync warning: ${e.localizedMessage}")
            CloudSyncResult(success = false, message = e.localizedMessage ?: "Sync error")
        }
    }

    /**
     * Attaches live Firestore snapshot listeners for `individuals`, `strike_events`, and `cloud_states`.
     * Local pending writes (`metadata.hasPendingWrites()`) and initial cached emissions are ignored so
     * updates only fire when another client or server commits changes. Returns a detach handle.
     */
    fun startRealtimeListeners(
        uid: String,
        onRemoteChanged: (collectionName: String) -> Unit
    ): () -> Unit {
        if (uid.isBlank()) return {}
        var indInitialized = false
        var evtInitialized = false
        var statesInitialized = false

        val regs = mutableListOf<ListenerRegistration>()

        regs += individualsCol(uid).addSnapshotListener(MetadataChanges.EXCLUDE) { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            if (snap.metadata.hasPendingWrites() || snap.metadata.isFromCache) return@addSnapshotListener
            replaceKnown(uid, knownIndividualIds, snap.documents.map { it.id })
            if (!indInitialized) {
                indInitialized = true
            } else if (snap.documentChanges.isNotEmpty() && !isInFlightOrRecentWrite()) {
                onRemoteChanged("individuals")
            }
        }

        regs += strikeEventsCol(uid).addSnapshotListener(MetadataChanges.EXCLUDE) { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            if (snap.metadata.hasPendingWrites() || snap.metadata.isFromCache) return@addSnapshotListener
            replaceKnown(uid, knownEventIds, snap.documents.map { it.id })
            if (!evtInitialized) {
                evtInitialized = true
            } else if (snap.documentChanges.isNotEmpty() && !isInFlightOrRecentWrite()) {
                onRemoteChanged("strike_events")
            }
        }

        regs += cloudStatesCol(uid).addSnapshotListener(MetadataChanges.EXCLUDE) { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            if (snap.metadata.hasPendingWrites() || snap.metadata.isFromCache) return@addSnapshotListener
            replaceKnown(uid, knownStateIds, snap.documents.map { it.id })
            if (!statesInitialized) {
                statesInitialized = true
            } else if (snap.documentChanges.isNotEmpty() && !isInFlightOrRecentWrite()) {
                onRemoteChanged("cloud_states")
            }
        }

        return {
            regs.forEach { reg ->
                runCatching { reg.remove() }
            }
        }
    }
}
