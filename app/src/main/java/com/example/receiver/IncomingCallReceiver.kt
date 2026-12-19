package com.example.receiver

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.flame.FlameManager
import com.example.data.local.AppDatabase
import com.example.data.remote.FirestoreCloudRepository
import com.example.util.CallNotificationHelper
import com.example.util.ConnectivityMonitor
import com.example.util.PhoneNumberMatcher
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * BroadcastReceiver monitoring incoming phone calls.
 * Triggers a custom notification ("A striker is calling") when an incoming
 * call matches a phone number linked to an individual profile.
 *
 * Note: Migration to API 29+ CallScreeningService (replacing deprecated
 * EXTRA_INCOMING_NUMBER) is deferred because AndroidManifest.xml is intentionally
 * locked by user instruction.
 */
class IncomingCallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        if (state == TelephonyManager.EXTRA_STATE_RINGING) {
            @Suppress("DEPRECATION")
            val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)

            if (!incomingNumber.isNullOrBlank()) {
                val pendingResult = goAsync()
                val appContext = context.applicationContext
                val scopeJob = SupervisorJob()
                CoroutineScope(scopeJob + Dispatchers.IO).launch {
                    try {
                        val completed = withTimeoutOrNull(8_000L) {
                            val isAuthenticated = runCatching {
                                Firebase.auth.currentUser != null
                            }.getOrDefault(false)
                            val isOnline = ConnectivityMonitor.isNetworkValidatedOnline(appContext)
                            if (!isAuthenticated || !isOnline) return@withTimeoutOrNull

                            val db = AppDatabase.getDatabase(appContext)
                            val individualsWithPhone = db.individualDao().getIndividualsWithPhone()

                            val matchedStriker = individualsWithPhone.firstOrNull { individual ->
                                PhoneNumberMatcher.isMatch(individual.phoneNumber, incomingNumber)
                            }

                            if (matchedStriker != null) {
                                FlameManager.onContactCallDetected(appContext, matchedStriker.fullName)
                                runCatching {
                                    FirestoreCloudRepository(appContext).upsertCloudState(
                                        FirestoreCloudRepository.STATE_FLAME,
                                        FlameManager.exportSnapshot(appContext)
                                    )
                                }.onFailure { err ->
                                    Log.w(TAG, "Failed pushing STATE_FLAME after call detection", err)
                                }
                                CallNotificationHelper.showStrikerCallNotification(appContext, matchedStriker)
                            }
                        }
                        if (completed == null) {
                            Log.w(TAG, "Incoming call processing timed out safely before ANR limit")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error processing incoming call state (${e.javaClass.simpleName})", e)
                    } finally {
                        scopeJob.cancel()
                        runCatching { pendingResult.finish() }
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "IncomingCallReceiver"
    }
}
