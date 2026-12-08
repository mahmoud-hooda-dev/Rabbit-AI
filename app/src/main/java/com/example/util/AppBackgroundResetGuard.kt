package com.example.util

import android.os.SystemClock

/**
 * Prevents temporary external Android system flows (Photo Picker, Camera capture,
 * runtime permission dialogs, share sheets, or Default Assistant settings) from being
 * treated as leaving the app to the background.
 */
object AppBackgroundResetGuard {
    @Volatile
    private var suppressUntilElapsedMs: Long = 0L

    fun suppressNextReset(windowMs: Long = 15_000L) {
        suppressUntilElapsedMs = SystemClock.elapsedRealtime() + windowMs
    }

    fun consumeIfSuppressed(): Boolean {
        val now = SystemClock.elapsedRealtime()
        val suppressed = now <= suppressUntilElapsedMs
        suppressUntilElapsedMs = 0L
        return suppressed
    }

    fun clear() {
        suppressUntilElapsedMs = 0L
    }
}
