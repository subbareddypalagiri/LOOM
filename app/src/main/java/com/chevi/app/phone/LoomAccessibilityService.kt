package com.chevi.app.phone

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.chevi.app.data.SettingsStore
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.security.SecurityGuard

data class ScreenNodeInfo(
    val label: String,
    val viewId: String,
    val isClickable: Boolean,
    val isEditable: Boolean,
    val bounds: Rect,
    val node: AccessibilityNodeInfo?,
)

data class FeedHabitSnapshot(
    val appName: String,
    val minutes: Long,
    val scrollCount: Int,
)

/**
 * Accessibility screen-control engine enabling permanent hands-free actions across all apps:
 * scroll feeds/reels, tap buttons/tabs/chats/shutter, read screen labels (excluding passwords/PINs),
 * track short-video feed scroll streaks, type text, and execute system navigation.
 */
class LoomAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        CheviLogger.i("ScreenAgent", "LoomAccessibilityService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val ev = event ?: return
        val pkg = ev.packageName?.toString().orEmpty()
        if (pkg.isBlank()) return
        when (ev.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> recordFeedWindow(pkg)
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> recordFeedScroll(pkg)
        }
    }

    override fun onInterrupt() {
        // Required override
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun currentPackageName(): String =
        rootInActiveWindow?.packageName?.toString().orEmpty()

    fun isCameraOpen(): Boolean {
        val pkg = currentPackageName().lowercase()
        return "camera" in pkg
    }

    fun extractVisibleLabels(maxItems: Int = 40): List<String> {
        if (SettingsStore.get(this).current().privacyShieldEnabled) return emptyList()
        val root = rootInActiveWindow ?: return emptyList()
        val pkg = root.packageName?.toString().orEmpty()
        if (isSensitiveFinancialScreen(pkg)) return emptyList()
        val raw = collectInteractiveNodes(root, maxNodes = 120)
            .map { it.label }
            .filter { it.isNotBlank() }
            .distinct()
            .take(maxItems)
        if (SecurityGuard.containsSensitiveScreenContent(raw.joinToString(" "))) return emptyList()
        return raw.map { SecurityGuard.redactSensitiveText(it) }
    }

    fun extractOrderedScreenContent(maxItems: Int = 75): String {
        if (SettingsStore.get(this).current().privacyShieldEnabled) {
            return "Blocked: Privacy Shield is enabled."
        }
        val root = rootInActiveWindow ?: return "No active screen visible right now."
        val pkg = root.packageName?.toString().orEmpty()
        if (isSensitiveFinancialScreen(pkg)) {
            return "Screen ($pkg) is protected for banking/2FA/password safety."
        }
        val lines = collectInteractiveNodes(root, maxNodes = 180)
            .map { it.label.trim() }
            .filter { it.length >= 2 }
            .distinct()
            .take(maxItems)
        if (lines.isEmpty()) return "Screen (${pkg.substringAfterLast('.')}) has no readable text."
        val joined = lines.joinToString(" • ").take(2400)
        if (SecurityGuard.containsSensitiveScreenContent(joined)) {
            return "Blocked: Sensitive PIN/OTP/password input detected on screen."
        }
        return "App: ${pkg.substringAfterLast('.')} | Content: ${SecurityGuard.redactSensitiveText(joined)}"
    }

    fun readScreenSummary(maxItems: Int = 50): String {
        if (SettingsStore.get(this).current().privacyShieldEnabled) {
            return "Blocked: Privacy Shield is enabled."
        }
        val root = rootInActiveWindow ?: return "No active screen window visible."
        val pkg = root.packageName?.toString().orEmpty()
        if (isSensitiveFinancialScreen(pkg)) {
            return "Screen ($pkg) is protected for banking/2FA/password safety."
        }
        val items = collectInteractiveNodes(root, maxNodes = 120)
        if (items.isEmpty()) return "Screen ($pkg) has no readable labels."
        val combinedText = items.joinToString(" ") { it.label }
        if (SecurityGuard.containsSensitiveScreenContent(combinedText)) {
            return "Blocked: Sensitive PIN/OTP/password content detected on screen."
        }
        val summary = items
            .filter { it.label.isNotBlank() }
            .distinctBy { "${it.label}:${it.isClickable}:${it.isEditable}" }
            .take(maxItems)
            .joinToString(" | ") { item ->
                val tag = when {
                    item.isEditable -> "[input]"
                    item.isClickable -> "[tap]"
                    else -> "[txt]"
                }
                "$tag ${SecurityGuard.redactSensitiveText(item.label).take(48)}"
            }
        return "App: ${pkg.substringAfterLast('.')} | Elements: $summary"
    }

    fun tapByQuery(query: String): String {
        if (SettingsStore.get(this).current().privacyShieldEnabled) {
            return "Blocked: Privacy Shield is enabled."
        }
        val root = rootInActiveWindow ?: return "No active window to tap."
        val pkg = root.packageName?.toString().orEmpty()
        if (isSensitiveFinancialScreen(pkg)) {
            return "Blocked on sensitive banking/2FA/password screen for safety."
        }
        val q = query.trim().lowercase()
        if (q.isBlank()) return "Tell me what button or item to tap."

        if ("camera" in pkg.lowercase() && isShutterQuery(q)) {
            return if (tapCameraShutter()) {
                "Captured 1 photo"
            } else {
                "Shutter cooldown active or button unavailable — wait 3 seconds before another shot."
            }
        }

        val nodes = collectInteractiveNodes(root, maxNodes = 140)
        val best = nodes
            .mapNotNull { info ->
                val score = scoreNodeMatch(q, info.label, info.viewId, info.isClickable)
                if (score > 0) score to info else null
            }
            .maxByOrNull { it.first }
            ?.second
            ?: return "Could not find '$query' on screen right now."

        val clicked = clickNodeOrCoordinates(best)
        return if (clicked) {
            "Tapped '${best.label.ifBlank { query }}'"
        } else {
            "Found '${best.label.ifBlank { query }}' but tap failed."
        }
    }

    fun waitForWindowPackageContains(pkgPart: String, timeoutMs: Long = 3200L): Boolean {
        val needle = pkgPart.trim().lowercase()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val pkg = rootInActiveWindow?.packageName?.toString()?.lowercase().orEmpty()
            if (needle in pkg) return true
            runCatching { Thread.sleep(150L) }
        }
        return false
    }

    fun tapCameraSwitch(): Boolean {
        val root = rootInActiveWindow ?: return false
        val nodes = collectInteractiveNodes(root, maxNodes = 120)
        // If button already offers switching to rear/back, front camera is already active.
        val alreadyFront = nodes.any { info ->
            val combined = "${info.label} ${info.viewId}".lowercase()
            isFrontCameraToggle(info.label, info.viewId) && ("rear" in combined || "back camera" in combined)
        }
        if (alreadyFront) return true

        val target = nodes.firstOrNull { info ->
            isFrontCameraToggle(info.label, info.viewId)
        }
        return target != null && clickNodeOrCoordinates(target)
    }

    @Synchronized
    fun tapCameraShutter(): Boolean {
        val now = System.currentTimeMillis()
        if (!canAcceptShutterTap(lastShutterTapAtMs, now)) {
            return false
        }
        val root = rootInActiveWindow ?: return false
        val nodes = collectInteractiveNodes(root, maxNodes = 120)
        val target = nodes.firstOrNull { info ->
            isCameraShutterNode(info.label, info.viewId)
        }
        val triggered = if (target != null && clickNodeOrCoordinates(target)) {
            true
        } else {
            val pkg = root.packageName?.toString().orEmpty().lowercase()
            if ("camera" in pkg || "snapchat" in pkg || "instagram" in pkg) {
                val dm = resources.displayMetrics
                performTapAt(dm.widthPixels * 0.5f, dm.heightPixels * 0.84f)
            } else {
                false
            }
        }
        if (triggered) {
            lastShutterTapAtMs = System.currentTimeMillis()
        }
        return triggered
    }

    fun scroll(direction: String): String {
        val dm = resources.displayMetrics
        val w = dm.widthPixels.toFloat()
        val h = dm.heightPixels.toFloat()
        val norm = direction.trim().lowercase()

        val (x1, y1, x2, y2) = when {
            norm in setOf("up", "previous", "prev", "top") ->
                listOf(w * 0.5f, h * 0.30f, w * 0.5f, h * 0.78f)
            norm in setOf("left", "next_tab") ->
                listOf(w * 0.84f, h * 0.5f, w * 0.16f, h * 0.5f)
            norm in setOf("right", "prev_tab") ->
                listOf(w * 0.16f, h * 0.5f, w * 0.84f, h * 0.5f)
            else -> // "down", "next", "scroll", "reel" -> swipe upward to advance feed/reels
                listOf(w * 0.5f, h * 0.78f, w * 0.5f, h * 0.24f)
        }

        val ok = performSwipe(x1, y1, x2, y2, durationMs = 280L)
        return if (ok) "Scrolled $norm" else "Scroll gesture could not run."
    }

    fun typeText(text: String, fieldHint: String = "", submit: Boolean = false): String {
        val root = rootInActiveWindow ?: return "No active window to type into."
        val pkg = root.packageName?.toString().orEmpty()
        if (isSensitiveFinancialScreen(pkg)) {
            return "Blocked typing on sensitive banking/payment screen."
        }
        val nodes = collectInteractiveNodes(root, maxNodes = 120)
        val hintLower = fieldHint.trim().lowercase()
        val editTarget = nodes.firstOrNull {
            it.isEditable && (hintLower.isBlank() || it.label.lowercase().contains(hintLower))
        }?.node ?: root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.takeIf { !it.isPassword }
            ?: return "No editable text box found on screen."

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        editTarget.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val ok = editTarget.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        if (!ok) return "Could not enter text into input box."

        if (submit) {
            val sendBtn = nodes.firstOrNull {
                it.isClickable && it.label.lowercase() in setOf("send", "search", "go", "submit", "post")
            }
            if (sendBtn != null) {
                clickNodeOrCoordinates(sendBtn)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                editTarget.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
            }
        }
        return "Typed '$text'${if (submit) " and submitted" else ""}"
    }

    fun performGlobal(actionName: String): String {
        val norm = actionName.trim().lowercase()
        val code = when (norm) {
            "back" -> GLOBAL_ACTION_BACK
            "home" -> GLOBAL_ACTION_HOME
            "recents", "recent", "apps" -> GLOBAL_ACTION_RECENTS
            "notifications", "notification_shade" -> GLOBAL_ACTION_NOTIFICATIONS
            "quick_settings" -> GLOBAL_ACTION_QUICK_SETTINGS
            "screenshot" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) GLOBAL_ACTION_TAKE_SCREENSHOT else -1
            else -> -1
        }
        if (code < 0) return "Unsupported navigation action '$actionName'."
        return if (performGlobalAction(code)) "Executed $norm" else "Could not perform $norm."
    }

    private fun collectInteractiveNodes(
        root: AccessibilityNodeInfo,
        maxNodes: Int,
    ): List<ScreenNodeInfo> {
        val out = mutableListOf<ScreenNodeInfo>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty() && out.size < maxNodes) {
            val n = queue.removeFirst()
            if (!n.isVisibleToUser) continue
            // Never capture or interact with password fields
            if (n.isPassword) continue

            val txt = n.text?.toString()?.trim().orEmpty()
            val desc = n.contentDescription?.toString()?.trim().orEmpty()
            val hint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) n.hintText?.toString()?.trim().orEmpty() else ""
            val label = txt.ifBlank { desc }.ifBlank { hint }
            val viewId = n.viewIdResourceName?.substringAfterLast("/")?.trim().orEmpty()
            val bounds = Rect().also { n.getBoundsInScreen(it) }

            if (label.isNotBlank() || viewId.isNotBlank() || n.isClickable || n.isEditable) {
                out.add(
                    ScreenNodeInfo(
                        label = label,
                        viewId = viewId,
                        isClickable = n.isClickable,
                        isEditable = n.isEditable,
                        bounds = bounds,
                        node = n,
                    ),
                )
            }
            for (i in 0 until n.childCount) {
                n.getChild(i)?.let { queue.add(it) }
            }
        }
        return out
    }

    private fun clickNodeOrCoordinates(info: ScreenNodeInfo): Boolean {
        var cur: AccessibilityNodeInfo? = info.node
        var hops = 0
        while (cur != null && hops < 4) {
            if (cur.isClickable && cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
            cur = cur.parent
            hops++
        }
        val b = info.bounds
        if (!b.isEmpty) {
            return performTapAt(b.exactCenterX(), b.exactCenterY())
        }
        return false
    }

    private fun performTapAt(x: Float, y: Float): Boolean {
        val p = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(p, 0L, 45L)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun performSwipe(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long): Boolean {
        val p = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }
        val stroke = GestureDescription.StrokeDescription(p, 0L, durationMs)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun isSensitiveFinancialScreen(pkg: String): Boolean =
        SecurityGuard.isSensitiveAppPackage(pkg)

    companion object {
        private const val SHUTTER_COOLDOWN_MS = 3500L

        @Volatile
        var instance: LoomAccessibilityService? = null
            private set

        @Volatile
        private var lastShutterTapAtMs: Long = 0L

        @Volatile
        private var activeFeedPkg: String = ""

        @Volatile
        private var feedSessionStartMs: Long = 0L

        @Volatile
        private var feedScrollCount: Int = 0

        fun recordFeedWindow(pkg: String, nowMs: Long = System.currentTimeMillis()) {
            if (isShortFeedPackage(pkg)) {
                if (activeFeedPkg != pkg) {
                    activeFeedPkg = pkg
                    feedSessionStartMs = nowMs
                    feedScrollCount = 0
                }
            } else if (pkg != "com.android.systemui" && pkg != "com.chevi.app") {
                resetFeedHabit()
            }
        }

        fun recordFeedScroll(pkg: String, nowMs: Long = System.currentTimeMillis()) {
            if (!isShortFeedPackage(pkg)) return
            if (activeFeedPkg != pkg || feedSessionStartMs == 0L) {
                activeFeedPkg = pkg
                feedSessionStartMs = nowMs
                feedScrollCount = 1
            } else {
                feedScrollCount++
            }
        }

        fun getFeedHabitSnapshot(nowMs: Long = System.currentTimeMillis()): FeedHabitSnapshot {
            val pkg = activeFeedPkg
            if (pkg.isBlank() || feedSessionStartMs <= 0L) {
                return FeedHabitSnapshot("none", 0L, 0)
            }
            val mins = ((nowMs - feedSessionStartMs) / 60_000L).coerceAtLeast(0L)
            val appName = when (pkg.trim().lowercase()) {
                "com.instagram.android" -> "Instagram"
                "com.google.android.youtube" -> "YouTube"
                "com.zhiliaoapp.musically", "com.ss.android.ugc.trill" -> "TikTok"
                "com.snapchat.android" -> "Snapchat"
                "in.mohalla.sharechat" -> "ShareChat"
                "in.mohalla.video" -> "Moj"
                else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
            }
            return FeedHabitSnapshot(appName, mins, feedScrollCount)
        }

        fun resetFeedHabit() {
            activeFeedPkg = ""
            feedSessionStartMs = 0L
            feedScrollCount = 0
        }

        fun isShortFeedPackage(pkg: String): Boolean {
            val p = pkg.trim().lowercase()
            return p in setOf(
                "com.instagram.android",
                "com.google.android.youtube",
                "com.zhiliaoapp.musically",
                "com.ss.android.ugc.trill",
                "com.snapchat.android",
                "in.mohalla.sharechat",
                "in.mohalla.video",
            )
        }

        fun canAcceptShutterTap(
            lastTapMs: Long,
            nowMs: Long,
            cooldownMs: Long = SHUTTER_COOLDOWN_MS,
        ): Boolean = lastTapMs <= 0L || (nowMs - lastTapMs) >= cooldownMs

        fun isShutterQuery(query: String): Boolean {
            val q = query.trim().lowercase()
            return q == "shutter" ||
                q == "capture" ||
                q == "snap" ||
                q == "take photo" ||
                q == "take picture" ||
                q == "click photo" ||
                q.contains("shutter")
        }

        fun isEnabled(context: Context): Boolean {
            if (instance != null) return true
            val cn = ComponentName(context, LoomAccessibilityService::class.java).flattenToString()
            val flat = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
            return flat.contains(cn)
        }

        fun openSettings(context: Context) {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }

        fun scoreNodeMatch(query: String, label: String, viewId: String, isClickable: Boolean): Int {
            val q = query.trim().lowercase()
            if (q.isBlank()) return 0
            val l = label.trim().lowercase()
            val v = viewId.trim().lowercase()
            var score = when {
                l == q -> 100
                l.startsWith(q) -> 80
                l.contains(q) -> 60
                v == q -> 55
                v.contains(q) -> 40
                else -> 0
            }
            if (score > 0 && isClickable) score += 15
            return score
        }

        fun isFrontCameraToggle(label: String, viewId: String): Boolean {
            val l = label.trim().lowercase()
            val v = viewId.trim().lowercase()
            val labelMatch = l.contains("switch camera") ||
                l.contains("flip camera") ||
                l.contains("front camera") ||
                l.contains("rear camera") ||
                l.contains("back camera") ||
                l.contains("selfie") ||
                l == "flip" ||
                l == "switch"
            val idMatch = v.contains("camera_switch") ||
                v.contains("switch_camera") ||
                v.contains("toggle_camera") ||
                v.contains("facing_switch") ||
                v.contains("front_rear") ||
                v.contains("btn_flip") ||
                v.contains("lens_flip")
            return labelMatch || idMatch
        }

        fun isCameraShutterNode(label: String, viewId: String): Boolean {
            val l = label.trim().lowercase()
            val v = viewId.trim().lowercase()
            return l.contains("shutter") ||
                l.contains("take photo") ||
                l.contains("take picture") ||
                l == "capture" ||
                l == "snap" ||
                v.contains("shutter") ||
                v.contains("camera_capture")
        }
    }
}
