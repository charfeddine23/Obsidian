package com.example.data.remote

import com.example.data.workflow.WorkflowSessionManager
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal suspend fun <T> awaitFirestoreTask(task: Task<T>): T =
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

internal class FirestoreKnownIdsCache {
    private val lock = Any()
    private var cachedScope: String? = null
    val individuals = HashSet<String>()
    val events = HashSet<String>()
    val states = HashSet<String>()

    private fun scopeKey(uid: String): String =
        "$uid|${WorkflowSessionManager.activeWorkflowIdOrNull().orEmpty()}"

    fun clear() {
        synchronized(lock) {
            cachedScope = null
            individuals.clear()
            events.clear()
            states.clear()
        }
    }

    private fun ensureScopeLocked(uid: String) {
        val key = scopeKey(uid)
        if (cachedScope != key) {
            cachedScope = key
            individuals.clear()
            events.clear()
            states.clear()
        }
    }

    fun isKnown(uid: String, target: MutableSet<String>, docId: String): Boolean {
        synchronized(lock) {
            ensureScopeLocked(uid)
            return docId in target
        }
    }

    fun markKnown(uid: String, target: MutableSet<String>, docId: String) {
        synchronized(lock) {
            ensureScopeLocked(uid)
            target.add(docId)
        }
    }

    fun markUnknown(uid: String, target: MutableSet<String>, docId: String) {
        synchronized(lock) {
            if (cachedScope == scopeKey(uid)) {
                target.remove(docId)
            }
        }
    }

    fun replaceKnown(uid: String, target: MutableSet<String>, ids: Collection<String>) {
        synchronized(lock) {
            ensureScopeLocked(uid)
            target.clear()
            target.addAll(ids)
        }
    }
}

internal fun FirebaseFirestore.userDocRef(uid: String) =
    collection("users").document(uid)

internal fun activeDataPath(uid: String): String =
    WorkflowSessionManager.activeWorkflowIdOrNull()
        ?.let { wfId -> "workflows/$wfId" }
        ?: "users/$uid"

private fun FirebaseFirestore.activeDataRoot(uid: String) =
    WorkflowSessionManager.activeWorkflowIdOrNull()
        ?.let { wfId -> collection("workflows").document(wfId) }
        ?: userDocRef(uid)

internal fun FirebaseFirestore.individualsCol(uid: String) =
    activeDataRoot(uid).collection("individuals")

internal fun FirebaseFirestore.strikeEventsCol(uid: String) =
    activeDataRoot(uid).collection("strike_events")

internal fun FirebaseFirestore.cloudStatesCol(uid: String) =
    activeDataRoot(uid).collection("cloud_states")
