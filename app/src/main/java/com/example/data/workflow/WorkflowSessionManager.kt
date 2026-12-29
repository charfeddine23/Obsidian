package com.example.data.workflow

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WorkflowSessionState(
    val activeWorkflowId: String = "",
    val activeWorkflowName: String = "",
    val isGrandG: Boolean = false,
    val pendingInviteCode: String = "",
    val failedAttempts: Int = 0,
    val lockedUntilMillis: Long = 0L,
    val isVerifiedForSession: Boolean = false
) {
    val isMasterWorkflow: Boolean
        get() = activeWorkflowId == GrandGConstants.MASTER_WORKFLOW_ID

    fun isAdminBlockedOnNonMasterWorkflow(email: String?): Boolean =
        GrandGConstants.isGrandGEmail(email) &&
            activeWorkflowId != GrandGConstants.MASTER_WORKFLOW_ID

    fun needsAdminMasterRecovery(email: String?): Boolean =
        GrandGConstants.isGrandGEmail(email) &&
            (!isVerifiedForSession || activeWorkflowId != GrandGConstants.MASTER_WORKFLOW_ID)

    val isGateLockedOut: Boolean
        get() = lockedUntilMillis > System.currentTimeMillis()

    fun remainingLockoutSeconds(nowMillis: Long = System.currentTimeMillis()): Int =
        if (lockedUntilMillis > nowMillis) ((lockedUntilMillis - nowMillis) / 1000L).toInt().coerceAtLeast(1) else 0
}

/**
 * Device-local session state tracking the active isolated workflow, Grand G flag,
 * and pending invite code scanned at the mandatory QR Gate.
 * Never synced into workflow cloud payloads.
 */
object WorkflowSessionManager {
    private const val PREFS_NAME = "strikepulse_workflow_prefs"
    private const val KEY_ACTIVE_WORKFLOW_ID = "active_workflow_id"
    private const val KEY_ACTIVE_WORKFLOW_NAME = "active_workflow_name"
    private const val KEY_IS_GRAND_G = "is_grand_g"
    private const val KEY_PENDING_INVITE_CODE = "pending_invite_code"
    private const val KEY_FAILED_ATTEMPTS = "gate_failed_attempts"
    private const val KEY_LOCKED_UNTIL = "gate_locked_until"
    private const val KEY_VERIFIED = "session_verified"

    @Volatile
    private var initialized = false
    private val _state = MutableStateFlow(WorkflowSessionState())
    val state: StateFlow<WorkflowSessionState> = _state.asStateFlow()

    fun ensureLoaded(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _state.value = WorkflowSessionState(
                activeWorkflowId = prefs.getString(KEY_ACTIVE_WORKFLOW_ID, "").orEmpty(),
                activeWorkflowName = prefs.getString(KEY_ACTIVE_WORKFLOW_NAME, "").orEmpty(),
                isGrandG = prefs.getBoolean(KEY_IS_GRAND_G, false),
                pendingInviteCode = prefs.getString(KEY_PENDING_INVITE_CODE, "").orEmpty(),
                failedAttempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0),
                lockedUntilMillis = prefs.getLong(KEY_LOCKED_UNTIL, 0L),
                isVerifiedForSession = prefs.getBoolean(KEY_VERIFIED, false)
            )
            initialized = true
        }
    }

    fun activeWorkflowIdOrNull(context: Context? = null): String? {
        if (context != null) ensureLoaded(context)
        return _state.value.activeWorkflowId.takeIf { it.isNotBlank() }
    }

    fun hasVerifiedSession(context: Context): Boolean {
        ensureLoaded(context)
        val current = _state.value
        return current.isVerifiedForSession && current.activeWorkflowId.isNotBlank()
    }

    fun setPendingInviteCode(context: Context, code: String) {
        val normalized = GrandGConstants.normalizeAccessCode(code)
        ensureLoaded(context)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_INVITE_CODE, normalized)
            .apply()
        _state.value = _state.value.copy(
            pendingInviteCode = normalized
        )
    }

    fun clearPendingInviteCode(context: Context) {
        ensureLoaded(context)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PENDING_INVITE_CODE)
            .apply()
        _state.value = _state.value.copy(pendingInviteCode = "")
    }

    fun recordFailedGateAttempt(context: Context): WorkflowSessionState {
        ensureLoaded(context)
        val now = System.currentTimeMillis()
        val current = _state.value
        val nextAttempts = if (current.lockedUntilMillis in 1..now) 1 else current.failedAttempts + 1
        val lockedUntil = if (nextAttempts >= GrandGConstants.MAX_FAILED_GATE_ATTEMPTS) {
            now + GrandGConstants.GATE_LOCKOUT_DURATION_MS
        } else {
            0L
        }
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_FAILED_ATTEMPTS, if (lockedUntil > 0L) 0 else nextAttempts)
            .putLong(KEY_LOCKED_UNTIL, lockedUntil)
            .apply()
        val updated = current.copy(
            failedAttempts = if (lockedUntil > 0L) 0 else nextAttempts,
            lockedUntilMillis = lockedUntil
        )
        _state.value = updated
        return updated
    }

    fun activateSession(
        context: Context,
        workflowId: String,
        workflowName: String,
        isGrandG: Boolean
    ) {
        ensureLoaded(context)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACTIVE_WORKFLOW_ID, workflowId)
            .putString(KEY_ACTIVE_WORKFLOW_NAME, workflowName)
            .putBoolean(KEY_IS_GRAND_G, isGrandG)
            .putBoolean(KEY_VERIFIED, true)
            .remove(KEY_PENDING_INVITE_CODE)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKED_UNTIL, 0L)
            .apply()
        _state.value = WorkflowSessionState(
            activeWorkflowId = workflowId,
            activeWorkflowName = workflowName,
            isGrandG = isGrandG,
            pendingInviteCode = "",
            failedAttempts = 0,
            lockedUntilMillis = 0L,
            isVerifiedForSession = true
        )
    }

    fun clearSessionOnSignOut(context: Context) {
        ensureLoaded(context)
        val now = System.currentTimeMillis()
        val current = _state.value
        val activeLockUntil = if (current.lockedUntilMillis > now) current.lockedUntilMillis else 0L
        val preservedAttempts = if (current.lockedUntilMillis in 1..now) 0 else current.failedAttempts
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ACTIVE_WORKFLOW_ID)
            .remove(KEY_ACTIVE_WORKFLOW_NAME)
            .remove(KEY_IS_GRAND_G)
            .remove(KEY_PENDING_INVITE_CODE)
            .putBoolean(KEY_VERIFIED, false)
            .putInt(KEY_FAILED_ATTEMPTS, preservedAttempts)
            .putLong(KEY_LOCKED_UNTIL, activeLockUntil)
            .apply()
        initialized = true
        _state.value = WorkflowSessionState(
            failedAttempts = preservedAttempts,
            lockedUntilMillis = activeLockUntil
        )
    }

    fun resetForTesting(context: Context? = null) {
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()?.clear()?.commit()
        initialized = false
        _state.value = WorkflowSessionState()
    }
}
