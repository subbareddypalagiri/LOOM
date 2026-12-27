package com.chevi.app.ui

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.chevi.app.brain.MeetingNotesHelper
import com.chevi.app.data.SettingsStore
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.phone.LoomAccessibilityService
import com.chevi.app.service.BudsService
import com.chevi.app.service.VoicePhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Dynamic Floating Obsidian + Champagne Gold AI HUD Pill powered by SYSTEM_ALERT_WINDOW.
 * Floats cleanly above any open app (Instagram/YouTube/Chrome/WhatsApp) for 1-tap Talk, Camera Vision,
 * or Screen TL;DR without leaving the active app.
 */
class FloatingHudController(private val context: Context) {
    private val appCtx = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager = appCtx.getSystemService(WindowManager::class.java)
    private val prefs = appCtx.getSharedPreferences("loom_hud_prefs", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var stateJob: Job? = null

    private var rootView: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var expanded = false
    private var dotViewRef: View? = null
    private var pillLabel: TextView? = null
    private var actionRow: LinearLayout? = null
    private var notesChip: TextView? = null

    fun show() {
        mainHandler.post {
            if (rootView != null || !Settings.canDrawOverlays(appCtx)) return@post
            try {
                val container = LinearLayout(appCtx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    val padH = dp(12)
                    val padV = dp(7)
                    setPadding(padH, padV, padH, padV)
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(24).toFloat()
                        setColor(Color.parseColor("#EC0C111C"))
                        setStroke(dp(1), Color.parseColor("#D4AF37"))
                    }
                    elevation = dp(10).toFloat()
                }

                val dotView = View(appCtx).apply {
                    val sz = dp(9)
                    layoutParams = LinearLayout.LayoutParams(sz, sz).apply { rightMargin = dp(7) }
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.parseColor("#38E5C0"))
                    }
                }
                dotViewRef = dotView

                val titleTv = TextView(appCtx).apply {
                    text = "Loom"
                    textSize = 12f
                    setTextColor(Color.parseColor("#F5E6B8"))
                    setPadding(0, 0, dp(4), 0)
                }
                pillLabel = titleTv

                val row = LinearLayout(appCtx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    visibility = View.GONE
                    setPadding(dp(6), 0, 0, 0)
                }
                row.addView(makeChip("Talk", "#38E5C0") {
                    BudsService.startTalk(appCtx, "floating_hud")
                    collapse()
                })
                row.addView(makeChip("See", "#F5D06F") {
                    BudsService.sendTextPrompt(appCtx, "Look through my back camera and tell me what you see")
                    collapse()
                })
                row.addView(makeChip("Read", "#E2E8F0") {
                    BudsService.sendTextPrompt(appCtx, "Summarize what is on my current screen briefly")
                    collapse()
                })
                val notesBtn = makeChip(if (MeetingNotesHelper.isRecording()) "Sum" else "Notes", "#F59E0B") {
                    BudsService.toggleMeetingScribe(appCtx)
                    collapse()
                }
                notesChip = notesBtn
                row.addView(notesBtn)
                row.addView(makeChip("✕", "#FB7185") { dismissHudOnly() })
                actionRow = row

                container.addView(dotView)
                container.addView(titleTv)
                container.addView(row)

                val typeFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                }

                val lp = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    typeFlag,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT,
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = prefs.getInt("hud_x", dp(14))
                    y = prefs.getInt("hud_y", dp(180))
                }

                attachDragAndClick(container, lp)
                windowManager.addView(container, lp)
                rootView = container
                params = lp
                observeServiceState()
                CheviLogger.i("FloatingHud", "Floating AI HUD attached")
            } catch (e: Exception) {
                CheviLogger.w("FloatingHud", "Failed attaching Floating AI HUD", e)
            }
        }
    }

    fun hide() {
        mainHandler.post {
            stateJob?.cancel()
            stateJob = null
            val view = rootView ?: return@post
            runCatching { windowManager.removeView(view) }
            rootView = null
            params = null
            dotViewRef = null
            pillLabel = null
            actionRow = null
            notesChip = null
            expanded = false
        }
    }

    private fun observeServiceState() {
        stateJob?.cancel()
        stateJob = scope.launch {
            BudsService.uiState.collectLatest { st ->
                val (dotHex, label) = when {
                    st.liveCallActive && st.liveCallMuted -> "#64748B" to "Muted"
                    st.liveCallActive -> "#10B981" to "Live"
                    st.phase == VoicePhase.LISTENING -> "#10B981" to "Listening"
                    st.phase == VoicePhase.THINKING -> "#F5D06F" to "Thinking"
                    st.phase == VoicePhase.SPEAKING -> "#38E5C0" to "Speaking"
                    st.phase == VoicePhase.CONFIRMING -> "#F59E0B" to "Confirm?"
                    st.lastError.isNotBlank() -> "#FB7185" to "Loom !"
                    else -> "#38E5C0" to "Loom"
                }
                (dotViewRef?.background as? GradientDrawable)?.setColor(Color.parseColor(dotHex))
                if (!expanded) pillLabel?.text = label
            }
        }
    }

    private fun dismissHudOnly() {
        SettingsStore.get(appCtx).update { it.copy(floatingHudEnabled = false) }
        BudsService.refreshSuperpowers(appCtx)
        hide()
        Toast.makeText(appCtx, "Floating pill hidden — Loom voice & features stay active", Toast.LENGTH_SHORT).show()
    }

    private fun makeChip(label: String, hexColor: String, onClick: () -> Unit): TextView =
        TextView(appCtx).apply {
            text = label
            textSize = 11f
            setTextColor(Color.parseColor(hexColor))
            setPadding(dp(8), dp(4), dp(8), dp(4))
            val margin = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { leftMargin = dp(4) }
            layoutParams = margin
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor("#1D2436"))
            }
            setOnClickListener { onClick() }
        }

    private fun collapse() {
        expanded = false
        actionRow?.visibility = View.GONE
        pillLabel?.text = "Loom"
    }

    private fun toggleExpanded() {
        expanded = !expanded
        actionRow?.visibility = if (expanded) View.VISIBLE else View.GONE
        notesChip?.text = if (MeetingNotesHelper.isRecording()) "Sum" else "Notes"
        val ctxTag = currentContextShortLabel()
        pillLabel?.text = if (expanded && ctxTag.isNotBlank()) ctxTag else "Loom"
    }

    private fun currentContextShortLabel(): String {
        val pkg = LoomAccessibilityService.instance?.currentPackageName().orEmpty().lowercase()
        return when {
            "instagram" in pkg -> "IG"
            "youtube" in pkg -> "YT"
            "whatsapp" in pkg -> "WA"
            "chrome" in pkg -> "Web"
            "maps" in pkg -> "Maps"
            else -> "Loom"
        }
    }

    private fun attachDragAndClick(view: View, lp: WindowManager.LayoutParams) {
        val touchSlop = ViewConfiguration.get(appCtx).scaledTouchSlop.coerceAtLeast(10)
        var initX = 0
        var initY = 0
        var downRawX = 0f
        var downRawY = 0f
        var moved = false

        view.setOnTouchListener { _, ev ->
            val dm = appCtx.resources.displayMetrics
            val maxW = (dm.widthPixels - view.width.coerceAtLeast(dp(64))).coerceAtLeast(0)
            val maxH = (dm.heightPixels - view.height.coerceAtLeast(dp(44))).coerceAtLeast(dp(80))
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = lp.x
                    initY = lp.y
                    downRawX = ev.rawX
                    downRawY = ev.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (ev.rawX - downRawX).toInt()
                    val dy = (ev.rawY - downRawY).toInt()
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                        moved = true
                        lp.x = (initX + dx).coerceIn(dp(6), maxW)
                        lp.y = (initY + dy).coerceIn(dp(42), maxH)
                        runCatching { windowManager.updateViewLayout(view, lp) }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (!moved && ev.action == MotionEvent.ACTION_UP) {
                        toggleExpanded()
                    } else if (moved) {
                        // Magnetic edge-snap left or right + persist coordinates
                        val snapX = if (lp.x + view.width / 2 < dm.widthPixels / 2) dp(10) else (dm.widthPixels - view.width - dp(10)).coerceAtLeast(dp(10))
                        lp.x = snapX
                        runCatching { windowManager.updateViewLayout(view, lp) }
                        prefs.edit().putInt("hud_x", lp.x).putInt("hud_y", lp.y).apply()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun dp(v: Int): Int = Math.round(v * appCtx.resources.displayMetrics.density)
}
