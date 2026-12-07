package com.lockemup.app.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared in-process state bridge between DoomScrollAccessibilityService,
 * LockGuardService, and the Jetpack Compose UI.
 */
object LockemupStateHolder {
    private val _snapshot = MutableStateFlow(TrackerSnapshot())
    val snapshot: StateFlow<TrackerSnapshot> = _snapshot.asStateFlow()

    private val _isAccessibilityRunning = MutableStateFlow(false)
    val isAccessibilityRunning: StateFlow<Boolean> = _isAccessibilityRunning.asStateFlow()

    fun updateSnapshot(newSnapshot: TrackerSnapshot) {
        _snapshot.value = newSnapshot
    }

    fun setAccessibilityRunning(running: Boolean) {
        _isAccessibilityRunning.value = running
    }
}
