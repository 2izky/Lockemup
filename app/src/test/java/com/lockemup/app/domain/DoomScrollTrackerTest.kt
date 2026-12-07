package com.lockemup.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DoomScrollTrackerTest {

    private val min = 60_000L
    private val sec = 1_000L

    @Test
    fun `triggers 10-minute lock after 15 minutes of continuous doom scrolling`() {
        val tracker = DoomScrollTracker(
            DoomScrollConfig(
                doomScrollLimitMs = 15 * min,
                lockDurationMs = 10 * min
            )
        )

        var now = 1_000_000L
        val tiktok = "com.zhiliaoapp.musically"

        tracker.onForegroundAppChanged(tiktok, isTargetApp = true, nowMs = now)
        // Confirm scrolling with 3 scroll events
        repeat(3) {
            now += 1 * sec
            tracker.onScrollEvent(tiktok, isTargetApp = true, nowMs = now)
        }

        assertTrue(tracker.snapshot(now).isDoomScrollingConfirmed)

        var warned = false
        var lockAction: TrackerAction.TriggerLock? = null

        // Simulate scrolling every 30 seconds for 15 minutes
        for (step in 1..30) {
            now += 30 * sec
            val action = tracker.onScrollEvent(tiktok, isTargetApp = true, nowMs = now)
            if (action is TrackerAction.WarnUser) warned = true
            if (action is TrackerAction.TriggerLock) {
                lockAction = action
                break
            }
        }

        assertTrue("Expected a warning before lock", warned)
        assertTrue("Expected TriggerLock after 15 minutes", lockAction != null)
        assertEquals(now + 10 * min, lockAction!!.lockUntilEpochMs)
        assertTrue(tracker.snapshot(now).isLocked)
    }

    @Test
    fun `switching between two target apps preserves continuous streak`() {
        val tracker = DoomScrollTracker(
            DoomScrollConfig(
                doomScrollLimitMs = 15 * min,
                lockDurationMs = 10 * min
            )
        )

        var now = 0L
        val tiktok = "com.zhiliaoapp.musically"
        val instagram = "com.instagram.android"

        tracker.onForegroundAppChanged(tiktok, isTargetApp = true, nowMs = now)
        repeat(3) {
            now += 1 * sec
            tracker.onScrollEvent(tiktok, isTargetApp = true, nowMs = now)
        }

        // Scroll in TikTok for 8 minutes
        repeat(16) {
            now += 30 * sec
            tracker.onScrollEvent(tiktok, isTargetApp = true, nowMs = now)
        }

        // Immediately switch to Instagram and scroll for 7 more minutes
        tracker.onForegroundAppChanged(instagram, isTargetApp = true, nowMs = now)
        var locked = false
        repeat(14) {
            now += 30 * sec
            val action = tracker.onScrollEvent(instagram, isTargetApp = true, nowMs = now)
            if (action is TrackerAction.TriggerLock) locked = true
        }

        assertTrue("Switching TikTok -> Instagram should preserve streak and lock at 15 min", locked)
    }

    @Test
    fun `leaving target app beyond grace period resets streak`() {
        val tracker = DoomScrollTracker(
            DoomScrollConfig(
                doomScrollLimitMs = 15 * min,
                idleGracePeriodMs = 45 * sec
            )
        )

        var now = 0L
        val instagram = "com.instagram.android"
        val whatsapp = "com.whatsapp"

        tracker.onForegroundAppChanged(instagram, isTargetApp = true, nowMs = now)
        repeat(3) {
            now += 1 * sec
            tracker.onScrollEvent(instagram, isTargetApp = true, nowMs = now)
        }

        now += 60 * sec
        tracker.onScrollEvent(instagram, isTargetApp = true, nowMs = now)
        assertTrue(tracker.snapshot(now).elapsedMs >= 60 * sec)

        // Leave to WhatsApp for 50 seconds (> 45s grace period)
        tracker.onForegroundAppChanged(whatsapp, isTargetApp = false, nowMs = now)
        now += 50 * sec
        tracker.onTick(now)

        assertEquals(0L, tracker.snapshot(now).elapsedMs)
        assertFalse(tracker.snapshot(now).isDoomScrollingConfirmed)
    }

    @Test
    fun `opening target app without scrolling does not trigger lock`() {
        val tracker = DoomScrollTracker(
            DoomScrollConfig(
                doomScrollLimitMs = 15 * min,
                minScrollsToConfirm = 3
            )
        )

        var now = 0L
        val youtube = "com.google.android.youtube"

        tracker.onForegroundAppChanged(youtube, isTargetApp = true, nowMs = now)
        // Only 1 scroll, then watch a long video for 20 minutes without scrolling
        now += 2 * sec
        tracker.onScrollEvent(youtube, isTargetApp = true, nowMs = now)

        repeat(20) {
            now += 60 * sec
            val action = tracker.onTick(now)
            assertFalse(action is TrackerAction.TriggerLock)
        }

        assertFalse(tracker.snapshot(now).isLocked)
    }

    @Test
    fun `turning off screen beyond grace period resets streak`() {
        val tracker = DoomScrollTracker(
            DoomScrollConfig(
                doomScrollLimitMs = 15 * min,
                idleGracePeriodMs = 45 * sec
            )
        )

        var now = 0L
        val tiktok = "com.zhiliaoapp.musically"

        tracker.onForegroundAppChanged(tiktok, isTargetApp = true, nowMs = now)
        repeat(3) {
            now += 1 * sec
            tracker.onScrollEvent(tiktok, isTargetApp = true, nowMs = now)
        }
        now += 60 * sec
        tracker.onScrollEvent(tiktok, isTargetApp = true, nowMs = now)

        tracker.onScreenOff(now)
        now += 60 * sec
        tracker.onScreenOn(now)

        assertEquals(0L, tracker.snapshot(now).elapsedMs)
    }
}
