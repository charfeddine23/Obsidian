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
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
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

    private val knownCacheLock = Any()
    private var knownCacheUid: String? = null
    private val knownIndividualIds = HashSet<String>()
    private val knownEventIds = HashSet<String>()
    private val knownStateIds = HashSet<String>()

    fun clearKnownIdsCache() {
        synchronized(knownCacheLock) {
            knownCacheUid = null
            knownIndividualIds.clear()
            knownEventIds.clear()
            knownStateIds.clear()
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
        val docId = CloudModelMapper.individualDocId(individual.id)
        val path = "users/$uid/individuals/$docId"
        val ref = individualsCol(uid).document(docId)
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
                    try {
                        awaitTask(ref.set(payload))
                    } catch (fe: FirebaseFirestoreException) {
                        if (fe.code == FirebaseFirestoreException.Code.ALREADY_EXISTS ||
                            fe.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                        ) {
                            awaitTask(ref.update(CloudModelMapper.individualToMap(individual, includeCreatedAt = false)))
                        } else {
                            throw fe
                        }
                    }
                }
                markKnown(uid, knownIndividualIds, docId)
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
                add(individualsCol(uid).document(docId))
                eventIdsToDelete.forEach { evId ->
                    if (evId > 0L) {
                        add(strikeEventsCol(uid).document(CloudModelMapper.strikeEventDocId(evId)))
                    }
                }
            }
            refsToDelete.chunked(BATCH_CHUNK_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                awaitTask(batch.commit())
            }
            markUnknown(uid, knownIndividualIds, docId)
            eventIdsToDelete.forEach { evId ->
                if (evId > 0L) markUnknown(uid, knownEventIds, CloudModelMapper.strikeEventDocId(evId))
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
        val ref = strikeEventsCol(uid).document(docId)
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
                    try {
                        awaitTask(ref.set(payload))
                    } catch (fe: FirebaseFirestoreException) {
                        if (fe.code == FirebaseFirestoreException.Code.ALREADY_EXISTS ||
                            fe.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                        ) {
                            awaitTask(ref.update(CloudModelMapper.strikeEventToMap(event, includeCreatedAt = false)))
                        } else {
                            throw fe
                        }
                    }
                }
                markKnown(uid, knownEventIds, docId)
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
            awaitTask(strikeEventsCol(uid).document(docId).delete())
            markUnknown(uid, knownEventIds, docId)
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
            val needIndCheck = validInds.any { !isKnown(uid, knownIndividualIds, CloudModelMapper.individualDocId(it.id)) }
            val serverIndIds = if (needIndCheck) {
                awaitTask(individualsCol(uid).get(Source.SERVER)).documents.map { it.id }.toSet().also {
                    replaceKnown(uid, knownIndividualIds, it)
                }
            } else {
                emptySet()
            }

            val needEvtCheck = validEvts.any { !isKnown(uid, knownEventIds, CloudModelMapper.strikeEventDocId(it.id)) }
            val serverEvtIds = if (needEvtCheck) {
                awaitTask(strikeEventsCol(uid).get(Source.SERVER)).documents.map { it.id }.toSet().also {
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
                val docId = CloudModelMapper.individualDocId(ind.id)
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
                val docId = CloudModelMapper.strikeEventDocId(ev.id)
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
                        val freshIndIds = awaitTask(individualsCol(uid).get(Source.SERVER)).documents.map { it.id }.toSet().also {
                            replaceKnown(uid, knownIndividualIds, it)
                        }
                        val freshEvtIds = awaitTask(strikeEventsCol(uid).get(Source.SERVER)).documents.map { it.id }.toSet().also {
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
            }

            validInds.forEach { markKnown(uid, knownIndividualIds, CloudModelMapper.individualDocId(it.id)) }
            validEvts.forEach { markKnown(uid, knownEventIds, CloudModelMapper.strikeEventDocId(it.id)) }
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
                    try {
                        awaitTask(ref.set(data))
                    } catch (fe: FirebaseFirestoreException) {
                        if (fe.code == FirebaseFirestoreException.Code.ALREADY_EXISTS ||
                            fe.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                        ) {
                            awaitTask(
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
        try {
            val uid = requireUserId()
            val user = Firebase.auth.currentUser
            if (user != null) {
                ensureUserAccountDocument(
                    user = user,
                    selectedLanguage = prefs.selectedLanguage,
                    themeModePref = prefs.themeMode.prefValue,
                    autoCloudSyncEnabled = prefs.isAutoCloudSyncEnabled
                )
            }

            val individuals = localRepo.getAllIndividualsList()
            val strikeEvents = localRepo.getAllStrikeEventsList()

            val existingIndSnap = awaitTask(individualsCol(uid).get(Source.SERVER))
            val existingIndIds = existingIndSnap.documents.map { it.id }.toSet()
            val localIndIds = individuals.filter { it.id > 0L }.map { CloudModelMapper.individualDocId(it.id) }.toSet()

            val existingEvtSnap = awaitTask(strikeEventsCol(uid).get(Source.SERVER))
            val existingEvtIds = existingEvtSnap.documents.map { it.id }.toSet()
            val localEvtIds = strikeEvents.filter { it.id > 0L }.map { CloudModelMapper.strikeEventDocId(it.id) }.toSet()

            val existingStatesSnap = awaitTask(cloudStatesCol(uid).get(Source.SERVER))
            val existingStateIds = existingStatesSnap.documents.map { it.id }.toSet()

            val ops = mutableListOf<(WriteBatch) -> Unit>()

            for (ind in individuals) {
                if (ind.id <= 0L) continue
                val docId = CloudModelMapper.individualDocId(ind.id)
                val ref = individualsCol(uid).document(docId)
                val exists = docId in existingIndIds
                val map = CloudModelMapper.individualToMap(ind, includeCreatedAt = !exists)
                ops.add { batch ->
                    if (exists) batch.update(ref, map) else batch.set(ref, map)
                }
            }
            if (pruneDeleted) {
                for (staleId in existingIndIds - localIndIds) {
                    val ref = individualsCol(uid).document(staleId)
                    ops.add { batch -> batch.delete(ref) }
                }
            }

            for (ev in strikeEvents) {
                if (ev.id <= 0L) continue
                val docId = CloudModelMapper.strikeEventDocId(ev.id)
                val ref = strikeEventsCol(uid).document(docId)
                val exists = docId in existingEvtIds
                val map = CloudModelMapper.strikeEventToMap(ev, includeCreatedAt = !exists)
                ops.add { batch ->
                    if (exists) batch.update(ref, map) else batch.set(ref, map)
                }
            }
            if (pruneDeleted) {
                for (staleId in existingEvtIds - localEvtIds) {
                    val ref = strikeEventsCol(uid).document(staleId)
                    ops.add { batch -> batch.delete(ref) }
                }
            }

            val states = listOf(
                STATE_FLAME to FlameManager.exportSnapshot(appContext),
                STATE_PROFILE to ProfileManager.exportSnapshot(appContext),
                STATE_ROADMAP to RoadmapManager.exportSnapshot(appContext),
                STATE_XP_ENGINE to XpCalculationEngine.exportSnapshot(appContext),
                STATE_PREFS to prefs.exportSnapshot(),
                STATE_KNOWLEDGE_GRAPH to KnowledgeGraphManager.exportSnapshot(appContext)
            )
            for ((stateKey, payload) in states) {
                val ref = cloudStatesCol(uid).document(stateKey)
                val exists = stateKey in existingStateIds
                val map = CloudModelMapper.cloudStateToMap(
                    stateType = stateKey,
                    payloadJson = payload,
                    includeCreatedAt = !exists
                )
                ops.add { batch ->
                    if (exists) batch.update(ref, map) else batch.set(ref, map)
                }
            }

            ops.add { batch ->
                batch.update(
                    userDocRef(uid),
                    mapOf(
                        "lastSyncAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            ops.chunked(BATCH_CHUNK_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { applyOp -> applyOp(batch) }
                awaitTask(batch.commit())
            }

            replaceKnown(uid, knownIndividualIds, if (pruneDeleted) localIndIds else (existingIndIds + localIndIds))
            replaceKnown(uid, knownEventIds, if (pruneDeleted) localEvtIds else (existingEvtIds + localEvtIds))
            replaceKnown(uid, knownStateIds, states.map { it.first })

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
        }
    }

    private fun applyStatesToLocalManagers(
        statesMap: Map<String, JSONObject>,
        replaceExisting: Boolean
    ) {
        statesMap[STATE_PROFILE]?.let { ProfileManager.restoreSnapshot(appContext, it, replaceExisting) }
        statesMap[STATE_FLAME]?.let { FlameManager.restoreSnapshot(appContext, it, replaceExisting) }
        statesMap[STATE_ROADMAP]?.let { RoadmapManager.restoreSnapshot(appContext, it, replaceExisting) }
        statesMap[STATE_XP_ENGINE]?.let { XpCalculationEngine.restoreSnapshot(appContext, it, replaceExisting) }
        statesMap[STATE_KNOWLEDGE_GRAPH]?.let { KnowledgeGraphManager.restoreSnapshot(appContext, it, replaceExisting) }
        if (replaceExisting) {
            statesMap[STATE_PREFS]?.let { SecurityPreferences(appContext).restoreSnapshot(it) }
        }
    }

    /**
     * Downloads cloud records and subsystem snapshots directly from Firestore server (`Source.SERVER`)
     * and restores them into Room + local managers.
     */
    suspend fun pullFullBackupFromCloud(
        localRepo: IndividualRepository,
        replaceExisting: Boolean,
        lang: String = "ar",
        clearLocalIfCloudEmpty: Boolean = false
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        try {
            val uid = requireUserId()
            val indSnap = awaitTask(individualsCol(uid).get(Source.SERVER))
            val evtSnap = awaitTask(strikeEventsCol(uid).get(Source.SERVER))
            val stateSnap = awaitTask(cloudStatesCol(uid).get(Source.SERVER))

            replaceKnown(uid, knownIndividualIds, indSnap.documents.map { it.id })
            replaceKnown(uid, knownEventIds, evtSnap.documents.map { it.id })
            replaceKnown(uid, knownStateIds, stateSnap.documents.map { it.id })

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
     * Pulls only the specified collections (`individuals`, `strike_events`, `cloud_states`)
     * so single-collection realtime listener updates do not re-download unrelated collections.
     */
    suspend fun pullCollectionsFromCloud(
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
                clearLocalIfCloudEmpty = true
            )
        }
        try {
            val uid = requireUserId()
            var indsCount = 0
            var evtsCount = 0
            var statesCount = 0

            if ("individuals" in collections) {
                val indSnap = awaitTask(individualsCol(uid).get(Source.SERVER))
                replaceKnown(uid, knownIndividualIds, indSnap.documents.map { it.id })
                val individuals = indSnap.documents.mapNotNull { doc ->
                    val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                    CloudModelMapper.mapToIndividual(data)
                }
                localRepo.replaceIndividuals(individuals)
                indsCount = individuals.size
            }
            if ("strike_events" in collections) {
                val evtSnap = awaitTask(strikeEventsCol(uid).get(Source.SERVER))
                replaceKnown(uid, knownEventIds, evtSnap.documents.map { it.id })
                val strikeEvents = evtSnap.documents.mapNotNull { doc ->
                    val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                    CloudModelMapper.mapToStrikeEvent(data)
                }
                localRepo.replaceStrikeEvents(strikeEvents)
                evtsCount = strikeEvents.size
            }
            if ("cloud_states" in collections) {
                val stateSnap = awaitTask(cloudStatesCol(uid).get(Source.SERVER))
                replaceKnown(uid, knownStateIds, stateSnap.documents.map { it.id })
                val statesMap = linkedMapOf<String, JSONObject>()
                for (doc in stateSnap.documents) {
                    val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: continue
                    val payload = data["payload"] as? Map<*, *> ?: continue
                    statesMap[doc.id] = CloudModelMapper.firestoreMapToJsonObject(payload)
                }
                if (statesMap.isNotEmpty()) {
                    applyStatesToLocalManagers(statesMap, replaceExisting = true)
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
            FirestoreErrorHandler.logFirestoreError(e, OperationType.GET, "users/$uidForLog")
            val errMsg = when (lang) {
                "ar" -> "فشل التحديث اللحظي من السحابة: ${e.localizedMessage ?: "خطأ في الاتصال"}"
                "fr" -> "Échec de la mise à jour cloud : ${e.localizedMessage ?: "Erreur réseau"}"
                else -> "Realtime cloud pull failed: ${e.localizedMessage ?: "Network error"}"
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

            val indSnap = awaitTask(individualsCol(uid).get(Source.SERVER))
            val evtSnap = awaitTask(strikeEventsCol(uid).get(Source.SERVER))
            val stateSnap = awaitTask(cloudStatesCol(uid).get(Source.SERVER))

            replaceKnown(uid, knownIndividualIds, indSnap.documents.map { it.id })
            replaceKnown(uid, knownEventIds, evtSnap.documents.map { it.id })
            replaceKnown(uid, knownStateIds, stateSnap.documents.map { it.id })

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
                                    if (cld != loc && (cld.hasLocation && !loc.hasLocation || cld.regionName != loc.regionName)) {
                                        mergedEvts.add(cld)
                                        localChangedFromCloud = true
                                    } else {
                                        mergedEvts.add(loc)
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
                        applyStatesToLocalManagers(cloudStatesMap, replaceExisting = false)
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
            } else {
                onRemoteChanged("individuals")
            }
        }

        regs += strikeEventsCol(uid).addSnapshotListener(MetadataChanges.EXCLUDE) { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            if (snap.metadata.hasPendingWrites() || snap.metadata.isFromCache) return@addSnapshotListener
            replaceKnown(uid, knownEventIds, snap.documents.map { it.id })
            if (!evtInitialized) {
                evtInitialized = true
            } else {
                onRemoteChanged("strike_events")
            }
        }

        regs += cloudStatesCol(uid).addSnapshotListener(MetadataChanges.EXCLUDE) { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            if (snap.metadata.hasPendingWrites() || snap.metadata.isFromCache) return@addSnapshotListener
            replaceKnown(uid, knownStateIds, snap.documents.map { it.id })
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
}
