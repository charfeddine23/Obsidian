package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.flame.FlameManager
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
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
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
    }

    private val databaseId: String by lazy {
        appContext.getString(R.string.firestore_database_id)
    }

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(databaseId)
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

    /**
     * Real-time observer on user's cloud individuals using SnapshotListeners + ESTIMATE timestamps.
     * Always gated behind authenticated UID; emits emptyList when signed out.
     */
    fun observeCloudIndividuals(uid: String): Flow<List<Individual>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$uid/individuals"
        val registration = individualsCol(uid).addSnapshotListener { snapshot: QuerySnapshot?, error ->
            if (error != null) {
                FirestoreErrorHandler.logFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            val parsed = snapshot?.documents?.mapNotNull { doc ->
                val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                CloudModelMapper.mapToIndividual(data)
            }.orEmpty()
            trySend(parsed)
        }
        awaitClose { registration.remove() }
    }

    suspend fun ensureUserAccountDocument(
        user: FirebaseUser,
        selectedLanguage: String,
        themeModePref: String,
        autoCloudSyncEnabled: Boolean
    ) {
        val uid = user.uid
        if (uid.isBlank()) return
        val path = "users/$uid"
        val ref = userDocRef(uid)
        val safeLang = if (selectedLanguage in setOf("ar", "fr", "en")) selectedLanguage else "ar"
        val safeTheme = if (themeModePref in setOf("system", "light", "dark")) themeModePref else "system"
        val safeName = (user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "Obsidian User").take(200)

        try {
            val snap = awaitTask(ref.get())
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
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun upsertIndividual(individual: Individual) {
        val uid = currentUidOrNull() ?: return
        if (individual.id <= 0L) return
        val docId = CloudModelMapper.individualDocId(individual.id)
        val path = "users/$uid/individuals/$docId"
        val ref = individualsCol(uid).document(docId)
        try {
            val exists = awaitTask(ref.get()).exists()
            val payload = CloudModelMapper.individualToMap(individual, includeCreatedAt = !exists)
            if (exists) {
                awaitTask(ref.update(payload))
            } else {
                awaitTask(ref.set(payload))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun deleteIndividualAndEvents(individualLocalId: Long, eventIdsToDelete: List<Long>) {
        val uid = currentUidOrNull() ?: return
        if (individualLocalId <= 0L) return
        val docId = CloudModelMapper.individualDocId(individualLocalId)
        val path = "users/$uid/individuals/$docId"
        try {
            awaitTask(individualsCol(uid).document(docId).delete())
            if (eventIdsToDelete.isNotEmpty()) {
                eventIdsToDelete.chunked(BATCH_CHUNK_LIMIT).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { evId ->
                        if (evId > 0L) {
                            batch.delete(strikeEventsCol(uid).document(CloudModelMapper.strikeEventDocId(evId)))
                        }
                    }
                    awaitTask(batch.commit())
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, path)
        }
    }

    suspend fun upsertStrikeEvent(event: StrikeEvent) {
        val uid = currentUidOrNull() ?: return
        if (event.id <= 0L) return
        val docId = CloudModelMapper.strikeEventDocId(event.id)
        val path = "users/$uid/strike_events/$docId"
        val ref = strikeEventsCol(uid).document(docId)
        try {
            val exists = awaitTask(ref.get()).exists()
            val payload = CloudModelMapper.strikeEventToMap(event, includeCreatedAt = !exists)
            if (exists) {
                awaitTask(ref.update(payload))
            } else {
                awaitTask(ref.set(payload))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun deleteStrikeEvent(eventId: Long) {
        val uid = currentUidOrNull() ?: return
        if (eventId <= 0L) return
        val docId = CloudModelMapper.strikeEventDocId(eventId)
        val path = "users/$uid/strike_events/$docId"
        try {
            awaitTask(strikeEventsCol(uid).document(docId).delete())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, path)
        }
    }

    suspend fun upsertCloudState(stateType: String, jsonPayload: JSONObject) {
        val uid = currentUidOrNull() ?: return
        val path = "users/$uid/cloud_states/$stateType"
        val ref = cloudStatesCol(uid).document(stateType)
        try {
            val exists = awaitTask(ref.get()).exists()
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
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun pushAllSubsystemsToCloud() = withContext(Dispatchers.IO) {
        if (currentUidOrNull() == null) return@withContext
        val snapshots = listOf(
            STATE_FLAME to FlameManager.exportSnapshot(appContext),
            STATE_PROFILE to ProfileManager.exportSnapshot(appContext),
            STATE_ROADMAP to RoadmapManager.exportSnapshot(appContext),
            STATE_XP_ENGINE to XpCalculationEngine.exportSnapshot(appContext),
            STATE_PREFS to SecurityPreferences(appContext).exportSnapshot()
        )
        for ((stateType, payload) in snapshots) {
            upsertCloudState(stateType, payload)
        }
    }

    /**
     * Uploads entire local state (Individuals, StrikeEvents, Flame, Profile, Roadmap, XP Engine, Prefs)
     * into `/users/{uid}/...` in batches <= 450 ops, preserving `createdAt` on existing docs
     * and pruning obsolete cloud items that were deleted locally.
     */
    suspend fun pushFullBackupToCloud(
        localRepo: IndividualRepository,
        lang: String = "ar",
        pruneDeleted: Boolean = true
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        val uid = requireUserId()
        val user = Firebase.auth.currentUser
        val prefs = SecurityPreferences(appContext)
        try {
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

            val existingIndSnap = awaitTask(individualsCol(uid).get())
            val existingIndIds = existingIndSnap.documents.map { it.id }.toSet()
            val localIndIds = individuals.filter { it.id > 0L }.map { CloudModelMapper.individualDocId(it.id) }.toSet()

            val existingEvtSnap = awaitTask(strikeEventsCol(uid).get())
            val existingEvtIds = existingEvtSnap.documents.map { it.id }.toSet()
            val localEvtIds = strikeEvents.filter { it.id > 0L }.map { CloudModelMapper.strikeEventDocId(it.id) }.toSet()

            val existingStatesSnap = awaitTask(cloudStatesCol(uid).get())
            val existingStateIds = existingStatesSnap.documents.map { it.id }.toSet()

            val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()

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
                STATE_PREFS to prefs.exportSnapshot()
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

            // Update lastSyncAt on UserAccount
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
                message = msg
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, "users/$uid")
            val errMsg = when (lang) {
                "ar" -> "تعذّرت المزامنة مع السحابة: ${e.localizedMessage ?: "خطأ في الاتصال"}"
                "fr" -> "Échec de synchronisation cloud : ${e.localizedMessage ?: "Erreur réseau"}"
                else -> "Cloud sync failed: ${e.localizedMessage ?: "Network error"}"
            }
            CloudSyncResult(success = false, message = errMsg)
        }
    }

    /**
     * Downloads cloud records and subsystem snapshots from `/users/{uid}/...`
     * and restores them into Room + local managers.
     */
    suspend fun pullFullBackupFromCloud(
        localRepo: IndividualRepository,
        replaceExisting: Boolean,
        lang: String = "ar"
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        val uid = requireUserId()
        try {
            val indSnap = awaitTask(individualsCol(uid).get())
            val evtSnap = awaitTask(strikeEventsCol(uid).get())
            val stateSnap = awaitTask(cloudStatesCol(uid).get())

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
                    message = emptyMsg
                )
            }

            val restoredCounts = if (individuals.isNotEmpty() || strikeEvents.isNotEmpty() || replaceExisting) {
                localRepo.restoreBackup(individuals, strikeEvents, replaceExisting)
            } else {
                0 to 0
            }

            statesMap[STATE_PROFILE]?.let { ProfileManager.restoreSnapshot(appContext, it, replaceExisting) }
            statesMap[STATE_FLAME]?.let { FlameManager.restoreSnapshot(appContext, it, replaceExisting) }
            statesMap[STATE_ROADMAP]?.let { RoadmapManager.restoreSnapshot(appContext, it, replaceExisting) }
            statesMap[STATE_XP_ENGINE]?.let { XpCalculationEngine.restoreSnapshot(appContext, it, replaceExisting) }
            if (replaceExisting) {
                statesMap[STATE_PREFS]?.let { SecurityPreferences(appContext).restoreSnapshot(it) }
            }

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
                message = msg
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.GET, "users/$uid")
            val errMsg = when (lang) {
                "ar" -> "فشل استيراد البيانات من السحابة: ${e.localizedMessage ?: "خطأ في الاتصال"}"
                "fr" -> "Échec de restauration cloud : ${e.localizedMessage ?: "Erreur réseau"}"
                else -> "Failed to restore from cloud: ${e.localizedMessage ?: "Network error"}"
            }
            CloudSyncResult(success = false, message = errMsg)
        }
    }

    /**
     * Smart initial reconciliation when a user signs in:
     * - Ensures /users/{uid} account document exists
     * - If local DB is empty & cloud has records/states -> restores from cloud
     * - Else if local DB has records & cloud is empty -> uploads local records to cloud
     * - Else if autoSync enabled & switching from a different UID -> pulls/merges cloud data safely
     */
    suspend fun initialSyncOnSignIn(
        localRepo: IndividualRepository,
        lang: String = "ar"
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        val uid = requireUserId()
        val user = Firebase.auth.currentUser
        val prefs = SecurityPreferences(appContext)
        try {
            if (user != null) {
                ensureUserAccountDocument(
                    user = user,
                    selectedLanguage = prefs.selectedLanguage,
                    themeModePref = prefs.themeMode.prefValue,
                    autoCloudSyncEnabled = prefs.isAutoCloudSyncEnabled
                )
            }

            val localIndCount = localRepo.getAllIndividualsList().size
            val localEvtCount = localRepo.getAllStrikeEventsList().size

            val cloudIndCount = awaitTask(individualsCol(uid).get()).size()
            val cloudStateCount = awaitTask(cloudStatesCol(uid).get()).size()
            val cloudHasData = cloudIndCount > 0 || cloudStateCount > 0
            val localHasData = localIndCount > 0 || localEvtCount > 0
            val switchedAccount = prefs.lastCloudUid.isNotBlank() && prefs.lastCloudUid != uid

            return@withContext when {
                switchedAccount && cloudHasData -> {
                    pullFullBackupFromCloud(localRepo, replaceExisting = true, lang = lang)
                }
                !localHasData && cloudHasData -> {
                    pullFullBackupFromCloud(localRepo, replaceExisting = true, lang = lang)
                }
                localHasData && !cloudHasData -> {
                    pushFullBackupToCloud(localRepo, lang = lang, pruneDeleted = false)
                }
                cloudHasData -> {
                    prefs.lastCloudSyncAtMillis = System.currentTimeMillis()
                    prefs.lastCloudUid = uid
                    CloudSyncResult(
                        success = true,
                        individualsCount = localIndCount,
                        strikeEventsCount = localEvtCount,
                        message = ""
                    )
                }
                else -> {
                    prefs.lastCloudUid = uid
                    CloudSyncResult(success = true, message = "")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Initial cloud sync warning: ${e.localizedMessage}")
            CloudSyncResult(success = false, message = e.localizedMessage ?: "Sync error")
        }
    }
}
