package com.lockemup.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lockemup.app.data.DefaultTargetApps
import com.lockemup.app.domain.TrackerSnapshot
import com.lockemup.app.ui.theme.CanvasOffWhite
import com.lockemup.app.ui.theme.ChromeBlack
import com.lockemup.app.ui.theme.GlassBorderLight
import com.lockemup.app.ui.theme.GlassBorderSubtle
import com.lockemup.app.ui.theme.GlassWhite
import com.lockemup.app.ui.theme.InkPrimary
import com.lockemup.app.ui.theme.InkSecondary
import com.lockemup.app.ui.theme.PastelButter
import com.lockemup.app.ui.theme.PastelButterAccent
import com.lockemup.app.ui.theme.PastelLavender
import com.lockemup.app.ui.theme.PastelLavenderAccent
import com.lockemup.app.ui.theme.PastelMint
import com.lockemup.app.ui.theme.PastelMintAccent
import com.lockemup.app.ui.theme.PastelRose
import com.lockemup.app.ui.theme.PastelRoseAccent
import com.lockemup.app.ui.theme.PastelSky
import com.lockemup.app.ui.theme.PastelSkyAccent
import com.lockemup.app.ui.theme.TtInterphases
import com.lockemup.app.ui.theme.TtInterphasesMono
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class DashboardUiState(
    val isProtectionEnabled: Boolean,
    val doomScrollLimitMinutes: Int,
    val lockDurationMinutes: Int,
    val targetPackages: Set<String>,
    val totalLockCount: Int,
    val hasAccessibilityPermission: Boolean,
    val hasOverlayPermission: Boolean,
    val hasNotificationPermission: Boolean,
    val snapshot: TrackerSnapshot
) {
    val allRequiredPermissionsGranted: Boolean
        get() = hasAccessibilityPermission && hasOverlayPermission
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LockemupDashboardScreen(
    state: DashboardUiState,
    onToggleProtection: (Boolean) -> Unit,
    onChangeDoomScrollLimit: (Int) -> Unit,
    onChangeLockDuration: (Int) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppInfoSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenTargetAppsPicker: () -> Unit,
    onTestLockOverlay: () -> Unit
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ChromeBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Matte Black Top Chrome Bar (inspired by Dei header)
            TopChromeHeader(state = state)

            // Curved Off-White Canvas with Ambient Pastel Blobs for Glassmorphism
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(CanvasOffWhite)
            ) {
                AmbientPastelMeshBackground()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 20.dp)
                        .padding(top = 22.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Page Title Row ("My Focus Plan")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "My Focus Plan",
                            fontFamily = TtInterphases,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            color = InkPrimary
                        )

                        // Quick App Picker Pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(GlassWhite)
                                .border(1.dp, GlassBorderLight, RoundedCornerShape(50))
                                .clickable { onOpenTargetAppsPicker() }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Apps,
                                    contentDescription = null,
                                    tint = InkPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${state.targetPackages.size} App",
                                    fontFamily = TtInterphases,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = InkPrimary
                                )
                            }
                        }
                    }

                    // 3-Tile Pastel Bento Stats Row (Sky / Mint / Dashed Glass)
                    BentoStatsRow(
                        doomScrollLimitMinutes = state.doomScrollLimitMinutes,
                        lockDurationMinutes = state.lockDurationMinutes,
                        totalLockCount = state.totalLockCount
                    )

                    // Signature Lavender Glass Hero Card (Pharmacology Basics style)
                    LavenderGuardHeroCard(
                        state = state,
                        onToggleProtection = onToggleProtection
                    )

                    // Collapsible System Permissions Dropdown (auto-collapses once all permissions are active)
                    val grantedCount = listOf(
                        state.hasAccessibilityPermission,
                        state.hasOverlayPermission,
                        state.hasNotificationPermission
                    ).count { it }
                    val allPermissionsActive = grantedCount == 3
                    var permissionsExpanded by remember(allPermissionsActive) {
                        mutableStateOf(!allPermissionsActive)
                    }

                    GlassBentoCard(
                        tintColor = if (allPermissionsActive) PastelMint else Color.White,
                        tintAlpha = if (allPermissionsActive) 0.52f else 0.78f,
                        cornerRadius = 22.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { permissionsExpanded = !permissionsExpanded }
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Izin Sistem",
                                    fontFamily = TtInterphases,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = InkPrimary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (allPermissionsActive) PastelMint else PastelButter)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (allPermissionsActive) "Semua Aktif ✓" else "$grantedCount/3 Aktif",
                                        fontFamily = TtInterphases,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        color = if (allPermissionsActive) PastelMintAccent else PastelButterAccent
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.8f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (permissionsExpanded) {
                                        Icons.Default.KeyboardArrowUp
                                    } else {
                                        Icons.Default.KeyboardArrowDown
                                    },
                                    contentDescription = if (permissionsExpanded) "Sembunyikan izin" else "Tampilkan izin",
                                    tint = InkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = permissionsExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PermissionBentoCard(
                                title = "Layanan Aksesibilitas",
                                description = "Mendeteksi aktivitas scroll & aplikasi target secara real-time tanpa membaca isi layar.",
                                granted = state.hasAccessibilityPermission,
                                icon = Icons.Default.Shield,
                                onClick = onOpenAccessibilitySettings,
                                extraFooter = if (!state.hasAccessibilityPermission) {
                                    {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(PastelButter.copy(alpha = 0.55f))
                                                .border(1.dp, GlassBorderLight, RoundedCornerShape(16.dp))
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Android 13–15 menolak akses? Buka Info Aplikasi → ⋮ (kanan atas) → Allow restricted settings.",
                                                fontFamily = TtInterphases,
                                                fontSize = 12.sp,
                                                color = InkPrimary
                                            )
                                            Button(
                                                onClick = onOpenAppInfoSettings,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = ChromeBlack,
                                                    contentColor = Color.White
                                                ),
                                                shape = RoundedCornerShape(50),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Settings,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Buka Info Aplikasi (Restricted Settings)",
                                                    fontFamily = TtInterphases,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                    }
                                } else null
                            )

                            PermissionBentoCard(
                                title = "Tampil di Atas Aplikasi Lain",
                                description = "Menampilkan layar istirahat penuh selama ${state.lockDurationMinutes} menit saat batas tercapai.",
                                granted = state.hasOverlayPermission,
                                icon = Icons.Default.Lock,
                                onClick = onOpenOverlaySettings
                            )

                            PermissionBentoCard(
                                title = "Notifikasi Peringatan",
                                description = "Memberi peringatan halus sebelum HP dikunci otomatis (opsional).",
                                granted = state.hasNotificationPermission,
                                icon = Icons.Default.Notifications,
                                onClick = onRequestNotificationPermission
                            )
                        }
                    }

                    // Section Header: Pengaturan
                    Text(
                        text = "Aturan & Aplikasi",
                        fontFamily = TtInterphases,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = InkPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    // Butter-Yellow Glass Card: Timer Rules (Task card style)
                    TimerRulesGlassCard(
                        doomScrollLimitMinutes = state.doomScrollLimitMinutes,
                        lockDurationMinutes = state.lockDurationMinutes,
                        onChangeDoomScrollLimit = onChangeDoomScrollLimit,
                        onChangeLockDuration = onChangeLockDuration
                    )

                    // Sky-Blue Glass Card: Target Apps (Webinar card style)
                    GlassBentoCard(
                        tintColor = PastelSky,
                        tintAlpha = 0.65f
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Aplikasi Dipantau",
                                        fontFamily = TtInterphases,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "${state.targetPackages.size} aplikasi dipilih",
                                        fontFamily = TtInterphases,
                                        fontSize = 12.sp,
                                        color = InkSecondary
                                    )
                                }

                                Button(
                                    onClick = onOpenTargetAppsPicker,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChromeBlack,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "Atur",
                                        fontFamily = TtInterphases,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            val previewLabels = state.targetPackages
                                .map { pkg -> DefaultTargetApps.FRIENDLY_NAMES[pkg] ?: pkg.substringAfterLast('.') }
                                .distinct()
                                .sorted()
                                .take(8)

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                previewLabels.forEach { name ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.White.copy(alpha = 0.78f))
                                            .border(1.dp, Color.White, RoundedCornerShape(50))
                                            .clickable { onOpenTargetAppsPicker() }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = name,
                                            fontFamily = TtInterphases,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.sp,
                                            color = InkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Mint Glass Card: Quick Test Lock (15s)
                    GlassBentoCard(
                        tintColor = PastelMint,
                        tintAlpha = 0.62f
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Uji Layar Kunci (15 detik)",
                                    fontFamily = TtInterphases,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = InkPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Coba tampilan layar istirahat & tombol Panggilan Darurat sekarang.",
                                    fontFamily = TtInterphases,
                                    fontSize = 12.sp,
                                    color = InkSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(if (state.hasOverlayPermission) ChromeBlack else InkSecondary.copy(alpha = 0.3f))
                                    .clickable(enabled = state.hasOverlayPermission) { onTestLockOverlay() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Uji Layar Kunci",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Credit & GitHub Footer
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Lockemup v1.0 · Made by 2izky",
                            fontFamily = TtInterphases,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = InkSecondary
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(GlassWhite)
                                .border(1.dp, GlassBorderLight, RoundedCornerShape(50))
                                .clickable { uriHandler.openUri("https://github.com/2izky") }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "github.com/2izky",
                                fontFamily = TtInterphases,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = InkPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Buka GitHub",
                                tint = InkPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                // Floating Matte-Black Bottom Pill Dock (signature Dei bottom toolbar)
                FloatingBlackDock(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp),
                    isProtectionEnabled = state.isProtectionEnabled,
                    canTestLock = state.hasOverlayPermission,
                    onToggleProtection = { onToggleProtection(!state.isProtectionEnabled) },
                    onOpenApps = onOpenTargetAppsPicker,
                    onScrollToRules = {
                        scope.launch { scrollState.animateScrollTo(scrollState.maxValue) }
                    },
                    onTestLock = onTestLockOverlay
                )
            }
        }
    }
}

@Composable
private fun TopChromeHeader(state: DashboardUiState) {
    val badgeBg: Color
    val badgeText: Color
    val badgeLabel: String
    when {
        state.snapshot.isLocked -> {
            badgeBg = PastelRose
            badgeText = PastelRoseAccent
            badgeLabel = "Terkunci"
        }
        !state.allRequiredPermissionsGranted -> {
            badgeBg = PastelButter
            badgeText = PastelButterAccent
            badgeLabel = "Perlu Izin"
        }
        state.isProtectionEnabled -> {
            badgeBg = PastelMint
            badgeText = PastelMintAccent
            badgeLabel = "Aktif"
        }
        else -> {
            badgeBg = Color(0xFF27272A)
            badgeText = Color(0xFFD4D4D8)
            badgeLabel = "Nonaktif"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Lockemup",
            fontFamily = TtInterphases,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = Color.White
        )

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(badgeBg)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(badgeText)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = badgeLabel,
                fontFamily = TtInterphases,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = badgeText
            )
        }
    }
}

@Composable
private fun AmbientPastelMeshBackground() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(PastelSky.copy(alpha = 0.7f), Color.Transparent),
                center = Offset(size.width * 0.15f, size.height * 0.08f),
                radius = size.width * 0.65f
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * 0.15f, size.height * 0.08f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(PastelLavender.copy(alpha = 0.65f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.25f),
                radius = size.width * 0.7f
            ),
            radius = size.width * 0.7f,
            center = Offset(size.width * 0.88f, size.height * 0.25f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(PastelMint.copy(alpha = 0.6f), Color.Transparent),
                center = Offset(size.width * 0.2f, size.height * 0.65f),
                radius = size.width * 0.65f
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * 0.2f, size.height * 0.65f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(PastelButter.copy(alpha = 0.65f), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.85f),
                radius = size.width * 0.6f
            ),
            radius = size.width * 0.6f,
            center = Offset(size.width * 0.85f, size.height * 0.85f)
        )
    }
}

@Composable
private fun GlassBentoCard(
    modifier: Modifier = Modifier,
    tintColor: Color = Color.White,
    tintAlpha: Float = 0.74f,
    cornerRadius: Dp = 26.dp,
    dashedBorder: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val glassBrush = Brush.linearGradient(
        colors = listOf(
            tintColor.copy(alpha = tintAlpha),
            tintColor.copy(alpha = (tintAlpha - 0.14f).coerceAtLeast(0.45f))
        )
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(GlassBorderLight, GlassBorderSubtle)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.06f),
                spotColor = Color.Black.copy(alpha = 0.08f)
            )
            .clip(shape)
            .background(Color.White.copy(alpha = 0.45f))
            .background(glassBrush)
            .then(
                if (dashedBorder) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            color = InkSecondary.copy(alpha = 0.3f),
                            style = Stroke(
                                width = 1.4.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            ),
                            cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
                        )
                    }
                } else {
                    Modifier.border(1.2.dp, borderBrush, shape)
                }
            ),
        content = content
    )
}

@Composable
private fun BentoStatsRow(
    doomScrollLimitMinutes: Int,
    lockDurationMinutes: Int,
    totalLockCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatBentoTile(
            modifier = Modifier.weight(1f),
            value = "${doomScrollLimitMinutes}m",
            label = "Batas Scroll",
            tintColor = PastelSky,
            dashedBorder = false
        )
        StatBentoTile(
            modifier = Modifier.weight(1f),
            value = "${lockDurationMinutes}m",
            label = "Durasi Kunci",
            tintColor = PastelMint,
            dashedBorder = false
        )
        StatBentoTile(
            modifier = Modifier.weight(1f),
            value = "${totalLockCount}x",
            label = "Intervensi",
            tintColor = Color.White,
            dashedBorder = true
        )
    }
}

@Composable
private fun StatBentoTile(
    modifier: Modifier,
    value: String,
    label: String,
    tintColor: Color,
    dashedBorder: Boolean
) {
    GlassBentoCard(
        modifier = modifier,
        tintColor = tintColor,
        tintAlpha = if (dashedBorder) 0.6f else 0.78f,
        cornerRadius = 22.dp,
        dashedBorder = dashedBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = TtInterphases,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = InkPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontFamily = TtInterphases,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = InkSecondary
            )
        }
    }
}

@Composable
private fun LavenderGuardHeroCard(
    state: DashboardUiState,
    onToggleProtection: (Boolean) -> Unit
) {
    GlassBentoCard(
        tintColor = PastelLavender,
        tintAlpha = 0.76f,
        cornerRadius = 28.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Proteksi\nAnti-Doomscroll",
                        fontFamily = TtInterphases,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        color = InkPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Kunci HP ${state.lockDurationMinutes} menit jika doom scrolling ${state.doomScrollLimitMinutes} menit tanpa henti.",
                        fontFamily = TtInterphases,
                        fontSize = 13.sp,
                        color = InkPrimary.copy(alpha = 0.72f)
                    )
                }

                Switch(
                    checked = state.isProtectionEnabled,
                    onCheckedChange = onToggleProtection,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ChromeBlack,
                        uncheckedThumbColor = ChromeBlack,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.75f),
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Frosted white timer pill ("Watching 00:30" style)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.85f))
                        .border(1.dp, Color.White, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = InkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${formatMmSs(state.snapshot.elapsedMs)} / ${state.doomScrollLimitMinutes}:00",
                        fontFamily = TtInterphasesMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = InkPrimary
                    )
                }

                Text(
                    text = if (state.snapshot.isDoomScrollingConfirmed) "Sedang Scroll" else "Siap Memantau",
                    fontFamily = TtInterphases,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = PastelLavenderAccent
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { state.snapshot.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = ChromeBlack,
                trackColor = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
private fun PermissionBentoCard(
    title: String,
    description: String,
    granted: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    extraFooter: (@Composable () -> Unit)? = null
) {
    GlassBentoCard(
        tintColor = Color.White,
        tintAlpha = 0.78f,
        cornerRadius = 24.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontFamily = TtInterphases,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = InkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = description,
                        fontFamily = TtInterphases,
                        fontSize = 12.sp,
                        color = InkSecondary,
                        lineHeight = 17.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Top-right pastel circle icon badge (matching Dei card corner badge)
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (granted) PastelMint else Color(0xFFEEEEEC)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (granted) PastelMintAccent else InkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status Pill (Completed / Perlu Izin)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (granted) PastelMint else PastelButter)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (granted) "Aktif ✓" else "Perlu Izin",
                        fontFamily = TtInterphases,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = if (granted) PastelMintAccent else PastelButterAccent
                    )
                }

                // Circular black action button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ChromeBlack)
                        .clickable { onClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (granted) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            extraFooter?.invoke()
        }
    }
}

@Composable
private fun TimerRulesGlassCard(
    doomScrollLimitMinutes: Int,
    lockDurationMinutes: Int,
    onChangeDoomScrollLimit: (Int) -> Unit,
    onChangeLockDuration: (Int) -> Unit
) {
    GlassBentoCard(
        tintColor = PastelButter,
        tintAlpha = 0.66f,
        cornerRadius = 26.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = InkPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Aturan Waktu",
                    fontFamily = TtInterphases,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = InkPrimary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Batas Doom Scrolling",
                    fontFamily = TtInterphases,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = InkPrimary
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.85f))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$doomScrollLimitMinutes menit",
                        fontFamily = TtInterphases,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = InkPrimary
                    )
                }
            }
            Slider(
                value = doomScrollLimitMinutes.toFloat(),
                onValueChange = { onChangeDoomScrollLimit(it.roundToInt()) },
                valueRange = 5f..60f,
                steps = 10,
                colors = SliderDefaults.colors(
                    thumbColor = ChromeBlack,
                    activeTrackColor = ChromeBlack,
                    inactiveTrackColor = Color.White.copy(alpha = 0.7f)
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Durasi Kunci HP",
                    fontFamily = TtInterphases,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = InkPrimary
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.85f))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$lockDurationMinutes menit",
                        fontFamily = TtInterphases,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = InkPrimary
                    )
                }
            }
            Slider(
                value = lockDurationMinutes.toFloat(),
                onValueChange = { onChangeLockDuration(it.roundToInt()) },
                valueRange = 1f..60f,
                steps = 58,
                colors = SliderDefaults.colors(
                    thumbColor = ChromeBlack,
                    activeTrackColor = ChromeBlack,
                    inactiveTrackColor = Color.White.copy(alpha = 0.7f)
                )
            )
        }
    }
}

@Composable
private fun FloatingBlackDock(
    modifier: Modifier = Modifier,
    isProtectionEnabled: Boolean,
    canTestLock: Boolean,
    onToggleProtection: () -> Unit,
    onOpenApps: () -> Unit,
    onScrollToRules: () -> Unit,
    onTestLock: () -> Unit
) {
    Row(
        modifier = modifier
            .shadow(16.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(ChromeBlack)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DockCircleButton(
            bgColor = if (isProtectionEnabled) PastelLavender else Color(0xFF2B2B30),
            iconTint = if (isProtectionEnabled) InkPrimary else Color.White,
            icon = Icons.Default.Shield,
            contentDescription = "Toggle Proteksi",
            onClick = onToggleProtection
        )
        DockCircleButton(
            bgColor = PastelSky,
            iconTint = InkPrimary,
            icon = Icons.Default.Apps,
            contentDescription = "Aplikasi Target",
            onClick = onOpenApps
        )
        DockCircleButton(
            bgColor = PastelButter,
            iconTint = InkPrimary,
            icon = Icons.Default.Tune,
            contentDescription = "Aturan Waktu",
            onClick = onScrollToRules
        )
        DockCircleButton(
            bgColor = if (canTestLock) PastelMint else Color(0xFF2B2B30),
            iconTint = if (canTestLock) InkPrimary else Color(0xFF71717A),
            icon = Icons.Default.Lock,
            contentDescription = "Uji Kunci 15 Detik",
            enabled = canTestLock,
            onClick = onTestLock
        )
    }
}

@Composable
private fun DockCircleButton(
    bgColor: Color,
    iconTint: Color,
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun formatMmSs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format("%02d:%02d", min, sec)
}
