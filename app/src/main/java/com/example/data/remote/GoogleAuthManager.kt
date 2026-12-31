package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import java.security.MessageDigest
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.BuildConfig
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
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed class GoogleAuthOutcome {
    data class Success(val user: FirebaseUser) : GoogleAuthOutcome()
    data class Cancelled(val detail: String? = null) : GoogleAuthOutcome()
    data object NoSavedCredential : GoogleAuthOutcome()
    data class Error(val message: String, val cause: Throwable? = null) : GoogleAuthOutcome()
}

object GoogleAuthManager {

    private const val TAG = "GoogleAuthManager"

    /**
     * Silent auto sign-in at startup for returning users who already authorized this app.
     */
    suspend fun attemptAutoSignIn(activity: Activity, lang: String = "ar"): GoogleAuthOutcome {
        runCatching { Firebase.auth.currentUser }.getOrNull()?.let {
            return GoogleAuthOutcome.Success(it)
        }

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
        } catch (e: GetCredentialCancellationException) {
            val detail = extractCredentialErrorDetail(e.errorMessage, e.message)
            Log.w(TAG, "Auto sign-in cancelled/dismissed: $detail", e)
            GoogleAuthOutcome.Cancelled(detail)
        } catch (_: NoCredentialException) {
            GoogleAuthOutcome.NoSavedCredential
        } catch (e: GetCredentialException) {
            if (BuildConfig.DEBUG) {
                Log.i(TAG, "Auto sign-in skipped: ${e.type} / ${e.errorMessage}")
            }
            GoogleAuthOutcome.NoSavedCredential
        } catch (e: Exception) {
            Log.w(TAG, "Auto sign-in failed (${e.javaClass.simpleName})", e)
            GoogleAuthOutcome.NoSavedCredential
        }
    }

    /**
     * Interactive Sign-In with Google flow via Jetpack Credential Manager (GetSignInWithGoogleOption),
     * with a fallback single-option GetGoogleIdOption request when NoCredentialException is returned.
     */
    suspend fun signInWithGoogle(activity: Activity, lang: String = "ar"): GoogleAuthOutcome {
        runCatching { Firebase.auth.currentUser }.getOrNull()?.let {
            return GoogleAuthOutcome.Success(it)
        }

        val webClientId = runCatching {
            activity.getString(R.string.default_web_client_id)
        }.getOrNull().orEmpty()
        if (webClientId.isBlank()) {
            return GoogleAuthOutcome.Error(
                localizedAuthError(lang, "missing_client_id")
            )
        }

        val credentialManager = CredentialManager.create(activity)

        return try {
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
        } catch (e: NoCredentialException) {
            Log.w(TAG, "Primary GetSignInWithGoogleOption returned NoCredentialException, trying GetGoogleIdOption fallback", e)
            attemptAllAccountsPickerFallback(activity, credentialManager, webClientId, lang)
        } catch (e: GetCredentialCancellationException) {
            val detail = extractCredentialErrorDetail(e.errorMessage, e.message)
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: type=${e.type}, detail=$detail", e)
            when {
                isNetworkError(detail) -> GoogleAuthOutcome.Error(
                    localizedAuthError(lang, "network_error", detail),
                    e
                )
                isConfigurationOrPlayServicesAbort(detail) -> GoogleAuthOutcome.Error(
                    localizedAuthError(lang, "config_mismatch", enrichConfigMismatchDetail(activity, detail)),
                    e
                )
                else -> GoogleAuthOutcome.Cancelled(detail)
            }
        } catch (e: GetCredentialException) {
            val detail = extractCredentialErrorDetail(e.errorMessage, e.localizedMessage, e.message, e.type)
            Log.e(TAG, "CredentialManager error: ${e.type} / $detail", e)
            val errorCode = when {
                isNetworkError(detail) -> "network_error"
                isConfigurationOrPlayServicesAbort(detail) -> "config_mismatch"
                else -> "credential_failed"
            }
            val displayDetail = if (errorCode == "config_mismatch") {
                enrichConfigMismatchDetail(activity, detail)
            } else {
                detail
            }
            GoogleAuthOutcome.Error(localizedAuthError(lang, errorCode, displayDetail), e)
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In unexpected error", e)
            GoogleAuthOutcome.Error(localizedAuthError(lang, "unknown", e.localizedMessage ?: e.message), e)
        }
    }

    private suspend fun attemptAllAccountsPickerFallback(
        activity: Activity,
        credentialManager: CredentialManager,
        webClientId: String,
        lang: String
    ): GoogleAuthOutcome {
        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()
            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(
                context = activity,
                request = fallbackRequest
            )
            exchangeGoogleCredentialWithFirebase(result.credential, lang)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            val detail = extractCredentialErrorDetail(e.errorMessage, e.message)
            Log.w(TAG, "Fallback Google Sign-In cancelled or dismissed: $detail", e)
            when {
                isNetworkError(detail) -> GoogleAuthOutcome.Error(
                    localizedAuthError(lang, "network_error", detail),
                    e
                )
                isConfigurationOrPlayServicesAbort(detail) -> GoogleAuthOutcome.Error(
                    localizedAuthError(lang, "config_mismatch", enrichConfigMismatchDetail(activity, detail)),
                    e
                )
                else -> GoogleAuthOutcome.Cancelled(detail)
            }
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google account available on device", e)
            GoogleAuthOutcome.Error(localizedAuthError(lang, "no_google_account"), e)
        } catch (e: GetCredentialException) {
            val detail = extractCredentialErrorDetail(e.errorMessage, e.localizedMessage, e.message, e.type)
            Log.e(TAG, "Fallback CredentialManager error: ${e.type} / $detail", e)
            val errorCode = when {
                isNetworkError(detail) -> "network_error"
                isConfigurationOrPlayServicesAbort(detail) -> "config_mismatch"
                else -> "credential_failed"
            }
            val displayDetail = if (errorCode == "config_mismatch") {
                enrichConfigMismatchDetail(activity, detail)
            } else {
                detail
            }
            GoogleAuthOutcome.Error(localizedAuthError(lang, errorCode, displayDetail), e)
        } catch (e: Exception) {
            Log.e(TAG, "Fallback Google Sign-In unexpected error", e)
            GoogleAuthOutcome.Error(localizedAuthError(lang, "unknown", e.localizedMessage ?: e.message), e)
        }
    }

    private suspend fun exchangeGoogleCredentialWithFirebase(
        credential: androidx.credentials.Credential,
        lang: String
    ): GoogleAuthOutcome {
        val googleIdTokenCredential = try {
            when {
                credential is GoogleIdTokenCredential -> credential
                credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL -> {
                    GoogleIdTokenCredential.createFrom(credential.data)
                }
                else -> {
                    return GoogleAuthOutcome.Error(localizedAuthError(lang, "unsupported_credential"))
                }
            }
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(TAG, "Invalid Google ID token", e)
            return GoogleAuthOutcome.Error(localizedAuthError(lang, "token_parse_error"), e)
        }

        return try {
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = awaitTask(Firebase.auth.signInWithCredential(firebaseCredential))
            val user = authResult.user ?: runCatching { Firebase.auth.currentUser }.getOrNull()
            if (user != null) {
                GoogleAuthOutcome.Success(user)
            } else {
                GoogleAuthOutcome.Error(localizedAuthError(lang, "firebase_user_null"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase signInWithCredential failed", e)
            val detail = e.localizedMessage ?: e.message
            val errorCode = if (isNetworkError(detail)) "network_error" else "firebase_auth_failed"
            GoogleAuthOutcome.Error(
                localizedAuthError(lang, errorCode, detail),
                e
            )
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

            val appContext = context.applicationContext ?: context
            val cleared = withTimeoutOrNull(1200L) {
                runCatching {
                    CredentialManager.create(appContext)
                        .clearCredentialState(ClearCredentialStateRequest())
                }.onFailure {
                    Log.w(TAG, "ClearCredentialState error (${it.javaClass.simpleName})")
                }
                true
            }
            if (cleared == null) {
                Log.w(TAG, "ClearCredentialState timed out after 1200ms; proceeding with Firebase signOut")
            }

            runCatching { Firebase.auth.signOut() }
                .onFailure { Log.e(TAG, "Firebase signOut error", it) }
        }
    }

    private fun enrichConfigMismatchDetail(context: Context, detail: String?): String {
        val base = detail?.trim().orEmpty()
        if (!com.example.BuildConfig.DEBUG) return base
        val sha1 = readSigningSha1(context)
        val diag = if (!sha1.isNullOrBlank()) {
            "pkg=${context.packageName} | SHA-1=$sha1"
        } else {
            "pkg=${context.packageName}"
        }
        return if (base.isNotBlank()) "$base ($diag)" else diag
    }

    @Suppress("DEPRECATION")
    internal fun readSigningSha1(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return@runCatching null
                val certBytes = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners?.firstOrNull()?.toByteArray()
                } else {
                    signingInfo.signingCertificateHistory?.lastOrNull()?.toByteArray()
                }
                certBytes
            } else {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return@runCatching null

            MessageDigest.getInstance("SHA-1")
                .digest(certBytes)
                .joinToString(":") { "%02X".format(it) }
        }.getOrNull()
    }

    internal fun extractCredentialErrorDetail(vararg candidates: CharSequence?): String? {
        return candidates
            .asSequence()
            .mapNotNull { it?.toString()?.trim() }
            .firstOrNull { it.isNotEmpty() }
    }

    internal fun isNetworkError(detail: String?): Boolean {
        if (detail.isNullOrBlank()) return false
        val normalized = detail.lowercase()
        return listOf(
            "network",
            "timeout",
            "timed out",
            "unable to resolve host",
            "no internet",
            "connection reset",
            "connection refused"
        ).any { token -> normalized.contains(token) }
    }

    internal fun isConfigurationOrPlayServicesAbort(detail: String?): Boolean {
        if (detail.isNullOrBlank()) return false
        val normalized = detail.lowercase()
        return listOf(
            "developer",
            "caller not configured",
            "not configured",
            "sha",
            "fingerprint",
            "28444",
            "status code 10",
            "status code 16",
            "apiexception: 10",
            "apiexception: 16",
            "10: developer",
            "16: developer",
            "16: cannot",
            "reauth",
            "unable to get sync account",
            "cannot find",
            "client_id",
            "oauth"
        ).any { token -> normalized.contains(token) }
    }

    fun cancelledBannerMessage(lang: String, detail: String? = null): String {
        val cleanDetail = detail?.trim()?.take(120).orEmpty()
        val detailSuffix = if (cleanDetail.isNotBlank()) " ($cleanDetail)" else ""
        return when (lang) {
            "ar" -> "لم يكتمل تسجيل الدخول عبر Google$detailSuffix. إذا توقف الدخول مباشرة بعد اختيار الحساب، فتأكد من إضافة بصمة SHA-1 لشهادة الإصدار في Firebase Console."
            "fr" -> "Connexion Google non finalisée$detailSuffix. Si cela se produit après avoir choisi un compte, vérifiez l'empreinte SHA-1 de signature dans Firebase Console."
            else -> "Google Sign-In was not completed$detailSuffix. If this happens right after selecting an account, verify your release signing SHA-1 fingerprint in Firebase Console."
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
                    cont.resumeWithException(IllegalStateException("Google authentication task was cancelled"))
                } else {
                    @Suppress("UNCHECKED_CAST")
                    cont.resume(completed.result as T)
                }
            }
        }

    private fun localizedAuthError(lang: String, code: String, detail: String? = null): String {
        val cleanDetail = detail?.take(220).orEmpty()
        return when (lang) {
            "ar" -> when (code) {
                "missing_client_id" -> "تعذّر العثور على معرّف Google Web Client في إعدادات Firebase."
                "no_google_account" -> "لا يوجد حساب Google مسجّل على الجهاز. أضف حساباً في إعدادات الجهاز ثم أعد المحاولة."
                "network_error" -> "تعذّر الاتصال بخدمات Google. تحقّق من الاتصال بالإنترنت ثم أعد المحاولة${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
                "config_mismatch" -> "رفضت خدمات Google المصادقة بسبب عدم تطابق بصمة SHA-1 أو إعدادات OAuth في Firebase${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
                "credential_failed" -> "تعذّر إتمام المصادقة عبر Google${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
                "unsupported_credential" -> "نوع بيانات الاعتماد غير مدعوم لتسجيل الدخول بـ Google."
                "token_parse_error" -> "رمز المصادقة من Google غير صالح."
                "firebase_user_null" -> "تم التحقق من Google لكن تعذّر إنشاء جلسة المستخدم في Firebase."
                "firebase_auth_failed" -> "فشل ربط حساب Google بـ Firebase${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
                else -> "تعذّر تسجيل الدخول بـ Google${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
            }
            "fr" -> when (code) {
                "missing_client_id" -> "ID client Web Google manquant dans la configuration Firebase."
                "no_google_account" -> "Aucun compte Google configuré sur cet appareil."
                "network_error" -> "Impossible de joindre les services Google. Vérifiez votre connexion Internet${if (cleanDetail.isNotBlank()) " : $cleanDetail" else "."}"
                "config_mismatch" -> "Google Sign-In refusé (SHA-1 ou configuration OAuth manquante dans Firebase)${if (cleanDetail.isNotBlank()) " : $cleanDetail" else "."}"
                "credential_failed" -> "Échec d'authentification Google${if (cleanDetail.isNotBlank()) " : $cleanDetail" else "."}"
                "unsupported_credential" -> "Type d'identifiant non pris en charge."
                "token_parse_error" -> "Jeton d'identification Google invalide."
                "firebase_user_null" -> "Authentification Google réussie mais session Firebase introuvable."
                "firebase_auth_failed" -> "Échec de connexion Firebase${if (cleanDetail.isNotBlank()) " : $cleanDetail" else "."}"
                else -> "Connexion Google impossible${if (cleanDetail.isNotBlank()) " : $cleanDetail" else "."}"
            }
            else -> when (code) {
                "missing_client_id" -> "Google Web Client ID is missing in Firebase configuration."
                "no_google_account" -> "No Google account found on this device. Add an account in system settings and try again."
                "network_error" -> "Could not reach Google services. Check your internet connection and try again${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
                "config_mismatch" -> "Google Sign-In was rejected due to SHA-1 / OAuth configuration mismatch in Firebase${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
                "credential_failed" -> "Google Sign-In failed${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
                "unsupported_credential" -> "Unsupported credential type for Google Sign-In."
                "token_parse_error" -> "Invalid Google ID token."
                "firebase_user_null" -> "Google verification succeeded, but Firebase user session was null."
                "firebase_auth_failed" -> "Firebase sign-in failed${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
                else -> "Could not sign in with Google${if (cleanDetail.isNotBlank()) ": $cleanDetail" else "."}"
            }
        }
    }
}
