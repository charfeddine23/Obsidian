package com.example.data.remote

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
    private var cachedUid: String? = null
    val individuals = HashSet<String>()
    val events = HashSet<String>()
    val states = HashSet<String>()

    fun clear() {
        synchronized(lock) {
            cachedUid = null
            individuals.clear()
            events.clear()
            states.clear()
        }
    }

    private fun ensureUidLocked(uid: String) {
        if (cachedUid != uid) {
            cachedUid = uid
            individuals.clear()
            events.clear()
            states.clear()
        }
    }

    fun isKnown(uid: String, target: MutableSet<String>, docId: String): Boolean {
        synchronized(lock) {
            ensureUidLocked(uid)
            return docId in target
        }
    }

    fun markKnown(uid: String, target: MutableSet<String>, docId: String) {
        synchronized(lock) {
            ensureUidLocked(uid)
            target.add(docId)
        }
    }

    fun markUnknown(uid: String, target: MutableSet<String>, docId: String) {
        synchronized(lock) {
            if (cachedUid == uid) {
                target.remove(docId)
            }
        }
    }

    fun replaceKnown(uid: String, target: MutableSet<String>, ids: Collection<String>) {
        synchronized(lock) {
            ensureUidLocked(uid)
            target.clear()
            target.addAll(ids)
        }
    }
}

internal fun FirebaseFirestore.userDocRef(uid: String) =
    collection("users").document(uid)

internal fun FirebaseFirestore.individualsCol(uid: String) =
    userDocRef(uid).collection("individuals")

internal fun FirebaseFirestore.strikeEventsCol(uid: String) =
    userDocRef(uid).collection("strike_events")

internal fun FirebaseFirestore.cloudStatesCol(uid: String) =
    userDocRef(uid).collection("cloud_states")
