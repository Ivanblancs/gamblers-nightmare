package com.gamblersnightmare

import android.content.Context

/** Remembers the lock period and any unlock request. */
class LockState(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("lock_state", Context.MODE_PRIVATE)

    val isActive: Boolean get() = prefs.getBoolean(KEY_ACTIVE, false)
    val lockUntil: Long get() = prefs.getLong(KEY_LOCK_UNTIL, 0L)
    val unlockRequestedAt: Long get() = prefs.getLong(KEY_REQUESTED_AT, 0L)

    fun start(durationMs: Long, now: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putBoolean(KEY_ACTIVE, true)
            .putLong(KEY_LOCK_UNTIL, now + durationMs)
            .putLong(KEY_REQUESTED_AT, 0L)
            .apply()
    }

    /** The lock can only ever be made longer, never shorter. */
    fun extend(durationMs: Long, now: Long = System.currentTimeMillis()) {
        val base = maxOf(lockUntil, now)
        prefs.edit()
            .putLong(KEY_LOCK_UNTIL, base + durationMs)
            .putLong(KEY_REQUESTED_AT, 0L)
            .apply()
    }

    fun lockPeriodOver(now: Long = System.currentTimeMillis()) = isActive && now >= lockUntil

    fun requestUnlock(now: Long = System.currentTimeMillis()): Boolean {
        if (!lockPeriodOver(now)) return false
        prefs.edit().putLong(KEY_REQUESTED_AT, now).apply()
        return true
    }

    fun cancelUnlockRequest() {
        prefs.edit().putLong(KEY_REQUESTED_AT, 0L).apply()
    }

    fun unlockAvailableAt(): Long =
        if (unlockRequestedAt == 0L) 0L else unlockRequestedAt + Config.COOLING_OFF_MS

    fun canRelease(now: Long = System.currentTimeMillis()): Boolean =
        lockPeriodOver(now) && unlockRequestedAt != 0L && now >= unlockAvailableAt()

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_ACTIVE = "active"
        const val KEY_LOCK_UNTIL = "lock_until"
        const val KEY_REQUESTED_AT = "unlock_requested_at"
    }
}
