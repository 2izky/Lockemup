package com.lockemup.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.lockemup.app.data.LockemupPreferences
import com.lockemup.app.service.LockGuardService

/**
 * Resumes an active 10-minute cooldown lock if the user restarts the phone mid-lock.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            val prefs = LockemupPreferences(context)
            val now = System.currentTimeMillis()
            if (prefs.isCurrentlyLocked(now)) {
                val remaining = prefs.lockUntilEpochMs - now
                LockGuardService.startLock(context, prefs.lockUntilEpochMs, remaining)
            }
        }
    }
}
