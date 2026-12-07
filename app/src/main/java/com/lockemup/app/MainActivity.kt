package com.lockemup.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lockemup.app.data.DefaultTargetApps
import com.lockemup.app.data.LockemupPreferences
import com.lockemup.app.domain.LockemupStateHolder
import com.lockemup.app.service.LockGuardService
import com.lockemup.app.ui.DashboardUiState
import com.lockemup.app.ui.LockemupDashboardScreen
import com.lockemup.app.ui.TargetAppsSheet
import com.lockemup.app.ui.theme.LockemupTheme
import com.lockemup.app.util.PermissionUtils

class MainActivity : ComponentActivity() {

    private lateinit var prefs: LockemupPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = LockemupPreferences(this)

        setContent {
            LockemupTheme {
                val snapshot by LockemupStateHolder.snapshot.collectAsStateWithLifecycle()

                var isProtectionEnabled by remember { mutableStateOf(prefs.isProtectionEnabled) }
                var doomScrollLimitMin by remember { mutableIntStateOf(prefs.doomScrollLimitMinutes) }
                var lockDurationMin by remember { mutableIntStateOf(prefs.lockDurationMinutes) }
                var targetPackages by remember { mutableStateOf(prefs.targetPackages) }
                var totalLockCount by remember { mutableIntStateOf(prefs.totalLockCount) }

                var hasAccessibility by remember {
                    mutableStateOf(PermissionUtils.isAccessibilityServiceEnabled(this))
                }
                var hasOverlay by remember {
                    mutableStateOf(PermissionUtils.isOverlayPermissionGranted(this))
                }
                var hasNotification by remember {
                    mutableStateOf(PermissionUtils.isNotificationPermissionGranted(this))
                }

                var showTargetAppsSheet by remember { mutableStateOf(false) }
                val installedApps = remember { PermissionUtils.getLaunchableUserApps(this) }

                val notificationLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    hasNotification = granted
                }

                // Refresh permissions & stats every time the user returns from Settings
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            hasAccessibility = PermissionUtils.isAccessibilityServiceEnabled(this@MainActivity)
                            hasOverlay = PermissionUtils.isOverlayPermissionGranted(this@MainActivity)
                            hasNotification = PermissionUtils.isNotificationPermissionGranted(this@MainActivity)
                            totalLockCount = prefs.totalLockCount
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val uiState = DashboardUiState(
                    isProtectionEnabled = isProtectionEnabled,
                    doomScrollLimitMinutes = doomScrollLimitMin,
                    lockDurationMinutes = lockDurationMin,
                    targetPackages = targetPackages,
                    totalLockCount = totalLockCount,
                    hasAccessibilityPermission = hasAccessibility,
                    hasOverlayPermission = hasOverlay,
                    hasNotificationPermission = hasNotification,
                    snapshot = snapshot
                )

                LockemupDashboardScreen(
                    state = uiState,
                    onToggleProtection = { enabled ->
                        isProtectionEnabled = enabled
                        prefs.isProtectionEnabled = enabled
                    },
                    onChangeDoomScrollLimit = { minutes ->
                        doomScrollLimitMin = minutes
                        prefs.doomScrollLimitMinutes = minutes
                    },
                    onChangeLockDuration = { minutes ->
                        lockDurationMin = minutes
                        prefs.lockDurationMinutes = minutes
                    },
                    onOpenAccessibilitySettings = {
                        PermissionUtils.openAccessibilitySettings(this)
                    },
                    onOpenAppInfoSettings = {
                        PermissionUtils.openAppInfoSettings(this)
                    },
                    onOpenOverlaySettings = {
                        PermissionUtils.openOverlaySettings(this)
                    },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onOpenTargetAppsPicker = {
                        showTargetAppsSheet = true
                    },
                    onTestLockOverlay = {
                        val durationMs = 15_000L
                        val until = System.currentTimeMillis() + durationMs
                        prefs.lockUntilEpochMs = until
                        LockGuardService.startLock(this, until, durationMs)
                    }
                )

                if (showTargetAppsSheet) {
                    TargetAppsSheet(
                        installedApps = installedApps,
                        selectedPackages = targetPackages,
                        onTogglePackage = { pkg ->
                            val updated = if (pkg in targetPackages) {
                                targetPackages - pkg
                            } else {
                                targetPackages + pkg
                            }
                            targetPackages = updated
                            prefs.targetPackages = updated
                        },
                        onResetDefaults = {
                            targetPackages = DefaultTargetApps.DEFAULT_PACKAGES
                            prefs.targetPackages = DefaultTargetApps.DEFAULT_PACKAGES
                        },
                        onDismiss = { showTargetAppsSheet = false }
                    )
                }
            }
        }
    }
}
