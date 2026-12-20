package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

object FirestoreErrorHandler {

    fun buildStructuredPayload(
        error: Throwable,
        operationType: OperationType,
        path: String?
    ): JSONObject {
        val currentUser = if (BuildConfig.DEBUG) {
            runCatching { Firebase.auth.currentUser }.getOrNull()
        } else {
            null
        }
        return JSONObject().apply {
            put("error", error.localizedMessage ?: error.message ?: "Unknown Firestore error")
            put("operationType", operationType.name.lowercase())
            put("path", path ?: JSONObject.NULL)
            if (BuildConfig.DEBUG) {
                val providerArray = JSONArray()
                currentUser?.providerData?.forEach { info ->
                    providerArray.put(
                        JSONObject().apply {
                            put("providerId", info.providerId)
                            put("displayName", info.displayName ?: JSONObject.NULL)
                            put("email", info.email ?: JSONObject.NULL)
                            put("photoUrl", info.photoUrl?.toString() ?: JSONObject.NULL)
                        }
                    )
                }
                put(
                    "authInfo",
                    JSONObject().apply {
                        put("userId", currentUser?.uid ?: JSONObject.NULL)
                        put("email", currentUser?.email ?: JSONObject.NULL)
                        put("emailVerified", currentUser?.isEmailVerified ?: false)
                        put("isAnonymous", currentUser?.isAnonymous ?: false)
                        put("tenantId", currentUser?.tenantId ?: JSONObject.NULL)
                        put("providerInfo", providerArray)
                    }
                )
            } else {
                put("signedIn", runCatching { Firebase.auth.currentUser != null }.getOrDefault(false))
            }
        }
    }

    fun logFirestoreError(
        error: Throwable,
        operationType: OperationType,
        path: String?
    ): String {
        val errJson = buildStructuredPayload(error, operationType, path).toString()
        if (BuildConfig.DEBUG) {
            Log.e("FirestoreError", errJson, error)
        } else {
            Log.e("FirestoreError", errJson)
        }
        return errJson
    }

    fun handleFirestoreError(
        error: Throwable,
        operationType: OperationType,
        path: String?
    ): Nothing {
        val errJson = logFirestoreError(error, operationType, path)
        throw Exception("Firestore Error [${operationType.name} @ $path]: $errJson", error)
    }
}
