package com.lockemup.app.domain

data class DoomScrollConfig(
    val doomScrollLimitMs: Long = 15 * 60 * 1000L,
    val lockDurationMs: Long = 10 * 60 * 1000L,
    val idleGracePeriodMs: Long = 45 * 1000L,
    val scrollPauseTimeoutMs: Long = 120 * 1000L,
    val minScrollsToConfirm: Int = 3,
    val warningThresholdFraction: Double = 0.8
)

sealed interface TrackerAction {
    data object None : TrackerAction
    data class WarnUser(val remainingMs: Long) : TrackerAction
    data class TriggerLock(val lockUntilEpochMs: Long) : TrackerAction
}

data class TrackerSnapshot(
    val isTracking: Boolean = false,
    val isDoomScrollingConfirmed: Boolean = false,
    val elapsedMs: Long = 0L,
    val limitMs: Long = 15 * 60 * 1000L,
    val scrollCount: Int = 0,
    val activePackage: String? = null,
    val lockUntilEpochMs: Long = 0L,
    val lockRemainingMs: Long = 0L
) {
    val isLocked: Boolean get() = lockRemainingMs > 0L
    val progress: Float
        get() = if (limitMs <= 0L) 0f else (elapsedMs.toFloat() / limitMs.toFloat()).coerceIn(0f, 1f)
}

/**
 * Pure state machine that tracks continuous doom scrolling across target apps.
 *
 * Rules:
 * 1. Opening a target app starts monitoring, and at least [DoomScrollConfig.minScrollsToConfirm]
 *    scroll events confirm active doom scrolling.
 * 2. Continuous elapsed time accumulates while the screen is ON, a target app is in the foreground,
 *    and the user has scrolled within [DoomScrollConfig.scrollPauseTimeoutMs].
 * 3. Switching between two target apps (e.g. TikTok -> Instagram) preserves the continuous streak.
 * 4. Leaving target apps or turning off the screen pauses accumulation; if away for longer than
 *    [DoomScrollConfig.idleGracePeriodMs], the streak resets to 0.
 * 5. Reaching [DoomScrollConfig.doomScrollLimitMs] triggers a [TrackerAction.TriggerLock] for
 *    [DoomScrollConfig.lockDurationMs].
 */
class DoomScrollTracker(
    private var config: DoomScrollConfig = DoomScrollConfig()
) {
    private var activePackage: String? = null
    private var inTargetApp: Boolean = false
    private var isScreenOn: Boolean = true

    private var scrollCount: Int = 0
    private var isConfirmed: Boolean = false
    private var accumulatedMs: Long = 0L
    private var lastTickMs: Long? = null
    private var lastScrollMs: Long? = null
    private var pausedSinceMs: Long? = null
    private var warningSentForSession: Boolean = false

    private var lockUntilEpochMs: Long = 0L

    fun updateConfig(newConfig: DoomScrollConfig) {
        config = newConfig
    }

    fun restoreLock(lockUntilEpochMs: Long, nowMs: Long) {
        this.lockUntilEpochMs = if (lockUntilEpochMs > nowMs) lockUntilEpochMs else 0L
    }

    fun onForegroundAppChanged(
        packageName: String,
        isTargetApp: Boolean,
        nowMs: Long
    ): TrackerAction {
        if (isLockedAt(nowMs)) {
            return TrackerAction.None
        }

        // Advance any accumulated time up to this moment first
        val tickAction = onTick(nowMs)
        if (tickAction is TrackerAction.TriggerLock) return tickAction

        activePackage = packageName
        if (isTargetApp) {
            // If we were away from target apps beyond grace period, reset first
            val pausedAt = pausedSinceMs
            if (pausedAt != null && (nowMs - pausedAt) > config.idleGracePeriodMs) {
                resetSession()
            }
            inTargetApp = true
            pausedSinceMs = null
            lastTickMs = nowMs
        } else {
            if (inTargetApp) {
                inTargetApp = false
                if (pausedSinceMs == null) {
                    pausedSinceMs = nowMs
                }
            }
            lastTickMs = null
        }

        return tickAction
    }

    fun onScrollEvent(
        packageName: String,
        isTargetApp: Boolean,
        nowMs: Long
    ): TrackerAction {
        if (isLockedAt(nowMs) || !isScreenOn || !isTargetApp) {
            return TrackerAction.None
        }

        // Ensure we are marked in target app
        if (!inTargetApp || activePackage != packageName) {
            val action = onForegroundAppChanged(packageName, isTargetApp = true, nowMs = nowMs)
            if (action is TrackerAction.TriggerLock) return action
        }

        // If user had been idle without scrolling beyond scrollPauseTimeoutMs, start fresh
        val prevScroll = lastScrollMs
        if (isConfirmed && prevScroll != null && (nowMs - prevScroll) > config.scrollPauseTimeoutMs) {
            resetSession()
            inTargetApp = true
            activePackage = packageName
        }

        scrollCount += 1
        lastScrollMs = nowMs
        pausedSinceMs = null

        if (!isConfirmed && scrollCount >= config.minScrollsToConfirm) {
            isConfirmed = true
            lastTickMs = nowMs
        }

        return onTick(nowMs)
    }

    fun onScreenOff(nowMs: Long) {
        if (!isScreenOn) return
        if (!isLockedAt(nowMs)) {
            advanceAccumulatedTime(nowMs)
        }
        isScreenOn = false
        lastTickMs = null
        if (pausedSinceMs == null) {
            pausedSinceMs = nowMs
        }
    }

    fun onScreenOn(nowMs: Long) {
        if (isScreenOn) return
        isScreenOn = true
        val pausedAt = pausedSinceMs
        if (pausedAt != null && (nowMs - pausedAt) > config.idleGracePeriodMs) {
            resetSession()
        } else if (inTargetApp) {
            pausedSinceMs = null
            lastTickMs = nowMs
        }
    }

    fun onTick(nowMs: Long): TrackerAction {
        // Clear expired lock
        if (lockUntilEpochMs in 1..nowMs) {
            lockUntilEpochMs = 0L
        }

        if (isLockedAt(nowMs)) {
            return TrackerAction.None
        }

        // If paused (away from target app or screen off), check grace period expiration
        val pausedAt = pausedSinceMs
        if (pausedAt != null) {
            if ((nowMs - pausedAt) > config.idleGracePeriodMs) {
                resetSession()
            }
            return TrackerAction.None
        }

        if (!inTargetApp || !isScreenOn || !isConfirmed) {
            return TrackerAction.None
        }

        // Check if user stopped scrolling for too long while screen is still on
        val prevScroll = lastScrollMs
        if (prevScroll != null && (nowMs - prevScroll) > config.scrollPauseTimeoutMs) {
            resetSession()
            return TrackerAction.None
        }

        advanceAccumulatedTime(nowMs)

        if (accumulatedMs >= config.doomScrollLimitMs) {
            val lockUntil = nowMs + config.lockDurationMs
            lockUntilEpochMs = lockUntil
            resetSession()
            return TrackerAction.TriggerLock(lockUntil)
        }

        val warningMs = (config.doomScrollLimitMs * config.warningThresholdFraction).toLong()
        if (!warningSentForSession && accumulatedMs >= warningMs) {
            warningSentForSession = true
            return TrackerAction.WarnUser(remainingMs = (config.doomScrollLimitMs - accumulatedMs).coerceAtLeast(0L))
        }

        return TrackerAction.None
    }

    fun triggerManualLock(durationMs: Long, nowMs: Long): Long {
        val lockUntil = nowMs + durationMs
        lockUntilEpochMs = lockUntil
        resetSession()
        return lockUntil
    }

    fun clearLock() {
        lockUntilEpochMs = 0L
    }

    fun resetSession() {
        scrollCount = 0
        isConfirmed = false
        accumulatedMs = 0L
        lastTickMs = null
        lastScrollMs = null
        pausedSinceMs = null
        warningSentForSession = false
    }

    fun snapshot(nowMs: Long): TrackerSnapshot {
        val remainingLock = (lockUntilEpochMs - nowMs).coerceAtLeast(0L)
        return TrackerSnapshot(
            isTracking = inTargetApp && isScreenOn,
            isDoomScrollingConfirmed = isConfirmed,
            elapsedMs = accumulatedMs,
            limitMs = config.doomScrollLimitMs,
            scrollCount = scrollCount,
            activePackage = activePackage,
            lockUntilEpochMs = if (remainingLock > 0L) lockUntilEpochMs else 0L,
            lockRemainingMs = remainingLock
        )
    }

    private fun isLockedAt(nowMs: Long): Boolean = lockUntilEpochMs > nowMs

    private fun advanceAccumulatedTime(nowMs: Long) {
        val prevTick = lastTickMs
        if (prevTick != null && nowMs > prevTick && inTargetApp && isScreenOn && isConfirmed) {
            accumulatedMs += (nowMs - prevTick)
        }
        lastTickMs = nowMs
    }
}
