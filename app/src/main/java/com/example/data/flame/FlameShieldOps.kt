package com.example.data.flame

import android.content.Context
import com.example.data.withStateLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun FlameManager.grantManualShieldImpl(
    context: Context,
    days: Int = 3,
    count: Int = 1,
    reason: String = "Double Strike Reward"
): Int = withStateLock {
    init(context)
    val newCount = (_availableManualShields.value + count.coerceAtLeast(1)).coerceAtLeast(0)
    _availableManualShields.value = newCount
    getPrefs(context).edit().putInt(KEY_AVAILABLE_MANUAL_SHIELDS, newCount).apply()
    com.example.data.roadmap.RoadmapManager.syncShieldInventoryCounts(
        context,
        _available1DayShields.value,
        _available48hShields.value,
        newCount
    )
    newCount
}

internal fun FlameManager.activateManualShieldImpl(
    context: Context,
    days: Int = 3,
    notifyRoadmapTask: Boolean = true
): Boolean = withStateLock {
    init(context)
    if (_availableManualShields.value <= 0) return@withStateLock false
    val wasActive = isShieldActiveNow()
    val now = System.currentTimeMillis()
    val currentExpires = _activeShieldExpiresAt.value
    val base = if (currentExpires != null && currentExpires > now) currentExpires else now
    val newExpires = base + days * 24 * 3600 * 1000L

    val newCount = (_availableManualShields.value - 1).coerceAtLeast(0)
    val resolvedType = resolveShieldTypeOnActivate(ActiveShieldType.SHIELD_72H, wasActive)
    _availableManualShields.value = newCount
    _activeShieldExpiresAt.value = newExpires
    _isStreakShieldActive.value = true
    _activeShieldType.value = resolvedType

    getPrefs(context).edit()
        .putInt(KEY_AVAILABLE_MANUAL_SHIELDS, newCount)
        .putLong(KEY_ACTIVE_SHIELD_EXPIRES_AT, newExpires)
        .putBoolean(KEY_STREAK_SHIELD, true)
        .putString(KEY_ACTIVE_SHIELD_TYPE, resolvedType.name)
        .apply()

    com.example.data.roadmap.RoadmapManager.syncShieldInventoryCounts(
        context,
        _available1DayShields.value,
        _available48hShields.value,
        newCount
    )

    val expiryStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(newExpires))
    val countdown = formatRemaining(newExpires - now)
    logEvent(
        context = context,
        title = "Manual Streak Shield Activated",
        change = 0.0,
        resultingScore = _flameScore.value,
        reason = "STREAK_SHIELD",
        details = "Manual ${days}-Day Shield activated. Protected until $expiryStr ($countdown countdown remaining)."
    )
    if (notifyRoadmapTask) {
        com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "SHIELD")
    }
    com.example.data.profile.ProfileManager.recordGlacialControlAction(context)
    com.example.data.profile.ProfileManager.onOverloadRecoveryAction(context)
    true
}

internal fun FlameManager.grant48hShieldImpl(context: Context, count: Int = 1): Int = withStateLock {
    init(context)
    val newCount = (_available48hShields.value + count).coerceAtLeast(0)
    _available48hShields.value = newCount
    getPrefs(context).edit().putInt(KEY_AVAILABLE_48H_SHIELDS, newCount).apply()
    com.example.data.roadmap.RoadmapManager.syncShieldInventoryCounts(
        context,
        _available1DayShields.value,
        newCount,
        _availableManualShields.value
    )
    newCount
}

internal fun FlameManager.activate48hShieldImpl(
    context: Context,
    notifyRoadmapTask: Boolean = true
): Boolean = withStateLock {
    init(context)
    if (_available48hShields.value <= 0) return@withStateLock false
    val wasActive = isShieldActiveNow()
    val now = System.currentTimeMillis()
    val currentExpires = _activeShieldExpiresAt.value
    val base = if (currentExpires != null && currentExpires > now) currentExpires else now
    val newExpires = base + 2 * 24 * 3600 * 1000L

    val newCount = (_available48hShields.value - 1).coerceAtLeast(0)
    val resolvedType = resolveShieldTypeOnActivate(ActiveShieldType.SHIELD_48H, wasActive)
    _available48hShields.value = newCount
    _activeShieldExpiresAt.value = newExpires
    _isStreakShieldActive.value = true
    _activeShieldType.value = resolvedType

    getPrefs(context).edit()
        .putInt(KEY_AVAILABLE_48H_SHIELDS, newCount)
        .putLong(KEY_ACTIVE_SHIELD_EXPIRES_AT, newExpires)
        .putBoolean(KEY_STREAK_SHIELD, true)
        .putString(KEY_ACTIVE_SHIELD_TYPE, resolvedType.name)
        .apply()

    com.example.data.roadmap.RoadmapManager.syncShieldInventoryCounts(
        context,
        _available1DayShields.value,
        newCount,
        _availableManualShields.value
    )

    val expiryStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(newExpires))
    val countdown = formatRemaining(newExpires - now)
    logEvent(
        context = context,
        title = "48-Hour Streak Shield Activated",
        change = 0.0,
        resultingScore = _flameScore.value,
        reason = "STREAK_SHIELD",
        details = "48-Hour Shield activated. Protected until $expiryStr ($countdown countdown remaining)."
    )
    if (notifyRoadmapTask) {
        com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "SHIELD")
    }
    com.example.data.profile.ProfileManager.recordGlacialControlAction(context)
    com.example.data.profile.ProfileManager.onOverloadRecoveryAction(context)
    true
}

internal fun FlameManager.grant1DayShieldImpl(context: Context, count: Int = 1): Int = withStateLock {
    init(context)
    val newCount = (_available1DayShields.value + count).coerceAtLeast(0)
    _available1DayShields.value = newCount
    getPrefs(context).edit().putInt(KEY_AVAILABLE_1DAY_SHIELDS, newCount).apply()
    com.example.data.roadmap.RoadmapManager.syncShieldInventoryCounts(
        context,
        newCount,
        _available48hShields.value,
        _availableManualShields.value
    )
    newCount
}

internal fun FlameManager.activate1DayShieldImpl(
    context: Context,
    notifyRoadmapTask: Boolean = true
): Boolean = withStateLock {
    init(context)
    if (_available1DayShields.value <= 0) return@withStateLock false
    val wasActive = isShieldActiveNow()
    val now = System.currentTimeMillis()
    val currentExpires = _activeShieldExpiresAt.value
    val base = if (currentExpires != null && currentExpires > now) currentExpires else now
    val newExpires = base + 1 * 24 * 3600 * 1000L

    val newCount = (_available1DayShields.value - 1).coerceAtLeast(0)
    val resolvedType = resolveShieldTypeOnActivate(ActiveShieldType.SHIELD_24H, wasActive)
    _available1DayShields.value = newCount
    _activeShieldExpiresAt.value = newExpires
    _isStreakShieldActive.value = true
    _activeShieldType.value = resolvedType

    getPrefs(context).edit()
        .putInt(KEY_AVAILABLE_1DAY_SHIELDS, newCount)
        .putLong(KEY_ACTIVE_SHIELD_EXPIRES_AT, newExpires)
        .putBoolean(KEY_STREAK_SHIELD, true)
        .putString(KEY_ACTIVE_SHIELD_TYPE, resolvedType.name)
        .apply()

    com.example.data.roadmap.RoadmapManager.syncShieldInventoryCounts(
        context,
        newCount,
        _available48hShields.value,
        _availableManualShields.value
    )

    val expiryStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(newExpires))
    val countdown = formatRemaining(newExpires - now)
    logEvent(
        context = context,
        title = "1-Day Streak Shield Activated",
        change = 0.0,
        resultingScore = _flameScore.value,
        reason = "STREAK_SHIELD",
        details = "1-Day Shield activated. Protected until $expiryStr ($countdown countdown remaining)."
    )
    if (notifyRoadmapTask) {
        com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "SHIELD")
    }
    com.example.data.profile.ProfileManager.recordGlacialControlAction(context)
    com.example.data.profile.ProfileManager.onOverloadRecoveryAction(context)
    true
}

internal fun FlameManager.grantAndActivateAutoShieldImpl(
    context: Context,
    days: Int = 7,
    reason: String = "Multi-Strike Combo Reward"
): Long = withStateLock {
    init(context)
    val wasActive = isShieldActiveNow()
    val now = System.currentTimeMillis()
    val currentExpires = _activeShieldExpiresAt.value
    val base = if (currentExpires != null && currentExpires > now) currentExpires else now
    val newExpires = base + days * 24 * 3600 * 1000L

    val candidateType = if (days >= 7) ActiveShieldType.SHIELD_7D_AUTO else ActiveShieldType.SHIELD_72H
    val shieldType = resolveShieldTypeOnActivate(candidateType, wasActive)
    _activeShieldExpiresAt.value = newExpires
    _isStreakShieldActive.value = true
    _activeShieldType.value = shieldType

    val editor = getPrefs(context).edit()
        .putLong(KEY_ACTIVE_SHIELD_EXPIRES_AT, newExpires)
        .putBoolean(KEY_STREAK_SHIELD, true)
        .putString(KEY_ACTIVE_SHIELD_TYPE, shieldType.name)

    if (days >= 7) {
        val triggered = _sevenDayAutoShieldCount.value + 1
        _sevenDayAutoShieldCount.value = triggered
        editor.putInt(KEY_SEVEN_DAY_AUTO_TRIGGERS, triggered)
    }
    editor.apply()

    com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "SHIELD")
    com.example.data.profile.ProfileManager.recordGlacialControlAction(context)
    com.example.data.profile.ProfileManager.onOverloadRecoveryAction(context)
    newExpires
}

internal fun FlameManager.setStreakShieldActiveImpl(context: Context, active: Boolean) = withStateLock {
    init(context)
    val now = System.currentTimeMillis()
    if (active) {
        val base = maxOf(now, _activeShieldExpiresAt.value ?: now)
        val expires = base + 3 * 24 * 3600 * 1000L
        _activeShieldExpiresAt.value = expires
        _isStreakShieldActive.value = true
        _activeShieldType.value = ActiveShieldType.SHIELD_72H
        getPrefs(context).edit()
            .putBoolean(KEY_STREAK_SHIELD, true)
            .putLong(KEY_ACTIVE_SHIELD_EXPIRES_AT, expires)
            .putString(KEY_ACTIVE_SHIELD_TYPE, ActiveShieldType.SHIELD_72H.name)
            .apply()

        val expiryStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(expires))
        val countdown = formatRemaining(expires - now)
        logEvent(
            context = context,
            title = "Streak Shield Activated",
            change = 0.0,
            resultingScore = _flameScore.value,
            reason = "STREAK_SHIELD",
            details = "Inactivity accrual (+3 pts/day) paused. Shield active until $expiryStr ($countdown remaining)."
        )
    } else {
        _isStreakShieldActive.value = false
        _activeShieldExpiresAt.value = null
        _activeShieldType.value = ActiveShieldType.NONE
        getPrefs(context).edit()
            .putBoolean(KEY_STREAK_SHIELD, false)
            .remove(KEY_ACTIVE_SHIELD_EXPIRES_AT)
            .remove(KEY_ACTIVE_SHIELD_TYPE)
            .apply()

        logEvent(
            context = context,
            title = "Streak Shield Deactivated",
            change = 0.0,
            resultingScore = _flameScore.value,
            reason = "STREAK_SHIELD",
            details = "Inactivity accrual resumed (+3 pts/day active)."
        )
    }
}
