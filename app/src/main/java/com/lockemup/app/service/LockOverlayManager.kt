package com.lockemup.app.service

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.lockemup.app.R
import kotlin.math.ceil

/**
 * Displays a full-screen, non-dismissible cooldown overlay using SYSTEM_ALERT_WINDOW.
 * Styled with frosted pastel glassmorphism and TT Interphases Pro typography.
 */
class LockOverlayManager(
    private val context: Context,
    private val onEmergencyRequested: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var rootView: View? = null
    private var timerTextView: TextView? = null
    private var progressBar: ProgressBar? = null
    private var totalLockDurationMs: Long = 10 * 60 * 1000L

    val isShowing: Boolean
        get() = rootView != null

    fun show(totalDurationMs: Long, remainingMs: Long) {
        if (!Settings.canDrawOverlays(context)) return
        totalLockDurationMs = totalDurationMs.coerceAtLeast(1000L)

        if (rootView == null) {
            val view = buildOverlayView()
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                },
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    // Enable native Android 12+ glassmorphism blur behind the overlay window!
                    flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                    blurBehindRadius = 60
                }
            }

            try {
                windowManager.addView(view, params)
                rootView = view
            } catch (_: Exception) {
                rootView = null
                return
            }
        }

        updateCountdown(remainingMs)
    }

    fun updateCountdown(remainingMs: Long) {
        val clamped = remainingMs.coerceAtLeast(0L)
        val totalSeconds = ceil(clamped / 1000.0).toLong()
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        timerTextView?.text = String.format("%02d:%02d", minutes, seconds)

        val progress = if (totalLockDurationMs > 0L) {
            (((totalLockDurationMs - clamped).toFloat() / totalLockDurationMs.toFloat()) * 1000f)
                .toInt()
                .coerceIn(0, 1000)
        } else {
            1000
        }
        progressBar?.progress = progress
    }

    fun hide() {
        val view = rootView ?: return
        try {
            windowManager.removeViewImmediate(view)
        } catch (_: Exception) {
            // View was already detached
        } finally {
            rootView = null
            timerTextView = null
            progressBar = null
        }
    }

    private fun buildOverlayView(): View {
        val dp = { value: Int ->
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value.toFloat(),
                context.resources.displayMetrics
            ).toInt()
        }

        val fontRegular = ResourcesCompat.getFont(context, R.font.tt_interphases_regular) ?: Typeface.DEFAULT
        val fontSemiBold = ResourcesCompat.getFont(context, R.font.tt_interphases_demibold) ?: Typeface.DEFAULT_BOLD
        val fontBold = ResourcesCompat.getFont(context, R.font.tt_interphases_bold) ?: Typeface.DEFAULT_BOLD
        val fontMonoBold = ResourcesCompat.getFont(context, R.font.tt_interphases_mono_bold) ?: Typeface.MONOSPACE

        val root = object : FrameLayout(context) {
            override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
                if (event?.keyCode == KeyEvent.KEYCODE_BACK || event?.keyCode == KeyEvent.KEYCODE_MENU) {
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            // Soft frosted pastel-gradient glass backdrop (translucent so Android 12+ blur-behind shines)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#EBF6F6F3"),
                    Color.parseColor("#EBF0CBFF"),
                    Color.parseColor("#EBD9F3FF")
                )
            )
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(26), dp(48), dp(26), dp(48))
        }

        // Matte black brand pill ("Lockemup")
        val badge = TextView(context).apply {
            text = "LOCKEMUP · MODE ISTIRAHAT"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = fontSemiBold
            letterSpacing = 0.08f
            setPadding(dp(18), dp(8), dp(18), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FF0E0E11"))
                cornerRadius = dp(50).toFloat()
            }
        }

        val title = TextView(context).apply {
            text = "Waktunya Istirahat"
            setTextColor(Color.parseColor("#FF141417"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
            typeface = fontBold
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(context).apply {
            text = "Kamu terdeteksi doom scrolling tanpa henti.\nLetakkan HP-mu sejenak, tarik napas, dan istirahatkan mata."
            setTextColor(Color.parseColor("#FF52555E"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = fontRegular
            gravity = Gravity.CENTER
            setLineSpacing(dp(4).toFloat(), 1f)
        }

        // Frosted Glass Countdown Card
        val timerCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(32), dp(30), dp(32), dp(28))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#CCFFFFFF"))
                cornerRadius = dp(28).toFloat()
                setStroke(dp(2), Color.parseColor("#F2FFFFFF"))
            }
            elevation = dp(12).toFloat()
        }

        val timerText = TextView(context).apply {
            text = "10:00"
            setTextColor(Color.parseColor("#FF0E0E11"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 62f)
            typeface = fontMonoBold
            gravity = Gravity.CENTER
        }.also { timerTextView = it }

        val progress = ProgressBar(
            context,
            null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            max = 1000
            this.progress = 0
            progressDrawable?.setTint(Color.parseColor("#FF0E0E11"))
        }.also { progressBar = it }

        val hintPill = TextView(context).apply {
            text = "Terbuka otomatis saat hitungan selesai"
            setTextColor(Color.parseColor("#FF15803D"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = fontSemiBold
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(6), dp(14), dp(6))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFCCF5D6"))
                cornerRadius = dp(50).toFloat()
            }
        }

        timerCard.addView(timerText)
        timerCard.addView(
            progress,
            LinearLayout.LayoutParams(dp(220), dp(8)).apply {
                topMargin = dp(18)
                bottomMargin = dp(16)
            }
        )
        timerCard.addView(hintPill)

        // Pastel Rose Emergency Call Pill Button
        val emergencyButton = Button(context).apply {
            text = "Panggilan Darurat"
            isAllCaps = false
            setTextColor(Color.parseColor("#FFBE123C"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = fontSemiBold
            setPadding(dp(26), dp(12), dp(26), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E6FFD6DC"))
                cornerRadius = dp(50).toFloat()
                setStroke(dp(1), Color.parseColor("#FFFFFFFF"))
            }
            setOnClickListener {
                onEmergencyRequested()
                openEmergencyDialer()
            }
        }

        container.addView(badge, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(20) })

        container.addView(title, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(8) })

        container.addView(subtitle, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(28) })

        container.addView(timerCard, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(32) })

        container.addView(emergencyButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        root.addView(
            container,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        return root
    }

    private fun openEmergencyDialer() {
        val dialIntent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:112")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(dialIntent)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_DIAL).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            try {
                context.startActivity(fallback)
            } catch (_: Exception) {
                // No dialer available on device
            }
        }
    }
}
