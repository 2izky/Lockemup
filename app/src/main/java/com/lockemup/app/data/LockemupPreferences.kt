package com.lockemup.app.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Default social media & short-video apps commonly associated with doom scrolling.
 */
object DefaultTargetApps {
    val DEFAULT_PACKAGES: Set<String> = setOf(
        "com.zhiliaoapp.musically",      // TikTok
        "com.ss.android.ugc.trill",      // TikTok (Asia / SEA package)
        "com.instagram.android",         // Instagram
        "com.google.android.youtube",    // YouTube / Shorts
        "com.twitter.android",           // X (Twitter)
        "com.facebook.katana",           // Facebook
        "com.facebook.lite",             // Facebook Lite
        "com.reddit.frontpage",          // Reddit
        "com.instagram.barcelona",       // Threads
        "com.pinterest"                  // Pinterest
    )

    val FRIENDLY_NAMES: Map<String, String> = mapOf(
        "com.zhiliaoapp.musically" to "TikTok",
        "com.ss.android.ugc.trill" to "TikTok",
        "com.instagram.android" to "Instagram",
        "com.google.android.youtube" to "YouTube",
        "com.twitter.android" to "X (Twitter)",
        "com.facebook.katana" to "Facebook",
        "com.facebook.lite" to "Facebook Lite",
        "com.reddit.frontpage" to "Reddit",
        "com.instagram.barcelona" to "Threads",
        "com.pinterest" to "Pinterest"
    )
}

class LockemupPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isProtectionEnabled: Boolean
        get() = prefs.getBoolean(KEY_PROTECTION_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_PROTECTION_ENABLED, value).apply()

    /** Continuous doom-scroll limit in minutes (default: 15 minutes). */
    var doomScrollLimitMinutes: Int
        get() = prefs.getInt(KEY_DOOM_SCROLL_LIMIT_MIN, DEFAULT_DOOM_SCROLL_LIMIT_MIN)
        set(value) = prefs.edit().putInt(KEY_DOOM_SCROLL_LIMIT_MIN, value.coerceIn(1, 120)).apply()

    /** Phone cooldown lock duration in minutes (default: 10 minutes). */
    var lockDurationMinutes: Int
        get() = prefs.getInt(KEY_LOCK_DURATION_MIN, DEFAULT_LOCK_DURATION_MIN)
        set(value) = prefs.edit().putInt(KEY_LOCK_DURATION_MIN, value.coerceIn(1, 120)).apply()

    /** Monitored target app package names. */
    var targetPackages: Set<String>
        get() = prefs.getStringSet(KEY_TARGET_PACKAGES, DefaultTargetApps.DEFAULT_PACKAGES)
            ?.toSet()
            ?: DefaultTargetApps.DEFAULT_PACKAGES
        set(value) = prefs.edit().putStringSet(KEY_TARGET_PACKAGES, value.toSet()).apply()

    /** Epoch timestamp (System.currentTimeMillis) until which the phone is locked. 0 if unlocked. */
    var lockUntilEpochMs: Long
        get() = prefs.getLong(KEY_LOCK_UNTIL_EPOCH_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_LOCK_UNTIL_EPOCH_MS, value).apply()

    /** Total number of times Lockemup has intervened today / lifetime. */
    var totalLockCount: Int
        get() = prefs.getInt(KEY_TOTAL_LOCK_COUNT, 0)
        set(value) = prefs.edit().putInt(KEY_TOTAL_LOCK_COUNT, value).apply()

    fun incrementLockCount() {
        totalLockCount += 1
    }

    fun isCurrentlyLocked(nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        return lockUntilEpochMs > nowEpochMs
    }

    fun clearLock() {
        lockUntilEpochMs = 0L
    }

    companion object {
        private const val PREFS_NAME = "lockemup_prefs"
        private const val KEY_PROTECTION_ENABLED = "protection_enabled"
        private const val KEY_DOOM_SCROLL_LIMIT_MIN = "doom_scroll_limit_min"
        private const val KEY_LOCK_DURATION_MIN = "lock_duration_min"
        private const val KEY_TARGET_PACKAGES = "target_packages"
        private const val KEY_LOCK_UNTIL_EPOCH_MS = "lock_until_epoch_ms"
        private const val KEY_TOTAL_LOCK_COUNT = "total_lock_count"

        const val DEFAULT_DOOM_SCROLL_LIMIT_MIN = 15
        const val DEFAULT_LOCK_DURATION_MIN = 10
    }
}
