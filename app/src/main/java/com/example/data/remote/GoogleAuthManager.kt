package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed class GoogleAuthOutcome {
    data class Success(val user: FirebaseUser) : GoogleAuthOutcome()
    data object Cancelled : GoogleAuthOutcome()
    data object NoSavedCredential : GoogleAuthOutcome()
    data class Error(val message: String, val cause: Throwable? = null) : GoogleAuthOutcome()
}

object GoogleAuthManager {

    private const val TAG = "GoogleAuthManager"

    /**
     * Silent auto sign-in at startup for returning users who already authorized this app.
     */
    suspend fun attemptAutoSignIn(activity: Activity, lang: String = "ar"): GoogleAuthOutcome {
        Firebase.auth.currentUser?.let { return GoogleAuthOutcome.Success(it) }

        val webClientId = runCatching {
            activity.getString(R.string.default_web_client_id)
        }.getOrNull().orEmpty()
        if (webClientId.isBlank()) {
            return GoogleAuthOutcome.NoSavedCredential
        }

        return try {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(
                context = activity,
                request = request
            )
            exchangeGoogleCredentialWithFirebase(result.credential, lang)
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            GoogleAuthOutcome.Cancelled
        } catch (_: NoCredentialException) {
            GoogleAuthOutcome.NoSavedCredential
        } catch (e: GetCredentialException) {
            Log.i(TAG, "Auto sign-in skipped: ${e.type}")
            GoogleAuthOutcome.NoSavedCredential
        } catch (e: Exception) {
            Log.w(TAG, "Auto sign-in failed (${e.javaClass.simpleName})")
            GoogleAuthOutcome.NoSavedCredential
        }
    }

    /**
     * Interactive Sign-In with Google flow via Jetpack Credential Manager (GetSignInWithGoogleOption).
     */
    suspend fun signInWithGoogle(activity: Activity, lang: String = "ar"): GoogleAuthOutcome {
        val webClientId = runCatching {
            activity.getString(R.string.default_web_client_id)
        }.getOrNull().orEmpty()
        if (webClientId.isBlank()) {
            return GoogleAuthOutcome.Error(
                localizedAuthError(lang, "missing_client_id")
            )
        }

        return try {
            val credentialManager = CredentialManager.create(activity)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val result = credentialManager.getCredential(
                context = activity,
                request = request
            )
            exchangeGoogleCredentialWithFirebase(result.credential, lang)
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            GoogleAuthOutcome.Cancelled
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google account available on device", e)
            GoogleAuthOutcome.Error(localizedAuthError(lang, "no_google_account"), e)
        } catch (e: GetCredentialException) {
            Log.e(TAG, "CredentialManager error: ${e.type} / ${e.errorMessage}", e)
            GoogleAuthOutcome.Error(localizedAuthError(lang, "credential_failed", e.localizedMessage), e)
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In unexpected error", e)
            GoogleAuthOutcome.Error(localizedAuthError(lang, "unknown", e.localizedMessage), e)
        }
    }

    private suspend fun exchangeGoogleCredentialWithFirebase(
        credential: androidx.credentials.Credential,
        lang: String
    ): GoogleAuthOutcome {
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return GoogleAuthOutcome.Error(localizedAuthError(lang, "unsupported_credential"))
        }

        return try {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = awaitTask(Firebase.auth.signInWithCredential(firebaseCredential))
            val user = authResult.user
            if (user != null) {
                GoogleAuthOutcome.Success(user)
            } else {
                GoogleAuthOutcome.Error(localizedAuthError(lang, "firebase_user_null"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(TAG, "Invalid Google ID token", e)
            GoogleAuthOutcome.Error(localizedAuthError(lang, "token_parse_error"), e)
        } catch (e: Exception) {
            Log.e(TAG, "Firebase signInWithCredential failed", e)
            GoogleAuthOutcome.Error(localizedAuthError(lang, "firebase_auth_failed", e.localizedMessage), e)
        }
    }

    /**
     * Complete Sign-Out: stops active listeners first via [onBeforeFirebaseSignOut],
     * clears CredentialManager state, and signs out of Firebase Auth inside NonCancellable.
     */
    suspend fun signOut(
        context: Context,
        onBeforeFirebaseSignOut: suspend () -> Unit = {}
    ) {
        withContext(NonCancellable) {
            runCatching { onBeforeFirebaseSignOut() }
                .onFailure { Log.w(TAG, "Pre-signout cleanup error", it) }

            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }.onFailure {
                Log.w(TAG, "ClearCredentialState error (${it.javaClass.simpleName})")
            }

            runCatching { Firebase.auth.signOut() }
                .onFailure { Log.e(TAG, "Firebase signOut error", it) }
        }
    }

    private suspend fun <T> awaitTask(task: com.google.android.gms.tasks.Task<T>): T =
        suspendCancellableCoroutine { cont ->
            task.addOnCompleteListener { completed ->
                if (!cont.isActive) return@addOnCompleteListener
                val exception = completed.exception
                if (exception != null) {
                    cont.resumeWithException(exception)
                } else if (completed.isCanceled) {
                    cont.cancel()
                } else {
                    @Suppress("UNCHECKED_CAST")
                    cont.resume(completed.result as T)
                }
            }
        }

    private fun localizedAuthError(lang: String, code: String, detail: String? = null): String {
        val cleanDetail = detail?.take(120).orEmpty()
        return when (lang) {
            "ar" -> when (code) {
                "missing_client_id" -> "تعذّر العثور على معرّف Google Web Client في إعدادات Firebase."
                "no_google_account" -> "لا يوجد حساب Google مسجّل على الجهاز. أضف حساباً في إعدادات الجهاز ثم أعد المحاولة."
                "credential_failed" -> "تعذّر إتمام المصادقة عبر Google${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
                "unsupported_credential" -> "نوع بيانات الاعتماد غير مدعوم لتسجيل الدخول بـ Google."
                "token_parse_error" -> "رمز المصادقة من Google غير صالح."
                "firebase_auth_failed" -> "فشل ربط حساب Google بـ Firebase${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
                else -> "تعذّر تسجيل الدخول بـ Google${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
            }
            "fr" -> when (code) {
                "missing_client_id" -> "ID client Web Google manquant dans la configuration Firebase."
                "no_google_account" -> "Aucun compte Google configuré sur cet appareil."
                "credential_failed" -> "Échec d'authentification Google${if (cleanDetail.isNotBlank()) " : $cleanDetail" else "."}"
                "unsupported_credential" -> "Type d'identifiant non pris en charge."
                "token_parse_error" -> "Jeton d'identification Google invalide."
                "firebase_auth_failed" -> "Échec de connexion Firebase${if (cleanDetail.isNotBlank()) " : $cleanDetail" else "."}"
                else -> "Connexion Google impossible${if (cleanDetail.isNotBlank()) " : $cleanDetail" else "."}"
            }
            else -> when (code) {
                "missing_client_id" -> "Google Web Client ID is missing in Firebase configuration."
                "no_google_account" -> "No Google account found on this device. Add an account in system settings and try again."
                "credential_failed" -> "Google Sign-In failed${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
                "unsupported_credential" -> "Unsupported credential type for Google Sign-In."
                "token_parse_error" -> "Invalid Google ID token."
                "firebase_auth_failed" -> "Firebase sign-in failed${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
                else -> "Could not sign in with Google${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
            }
        }
    }
}
