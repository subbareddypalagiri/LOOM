package com.chevi.app.brain

import android.content.Context
import android.content.Intent
import com.chevi.app.data.SettingsStore
import com.chevi.app.diagnostics.CheviLogger
import com.chevi.app.phone.LoomAccessibilityService
import com.chevi.app.tools.AppAndDeviceTools
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

sealed interface AutoStepCommand {
    data class Tap(val target: String) : AutoStepCommand
    data class Type(val fieldHint: String, val text: String, val submit: Boolean) : AutoStepCommand
    data class Scroll(val direction: String) : AutoStepCommand
    data object Back : AutoStepCommand
    data class ConfirmRequired(val question: String) : AutoStepCommand
    data class Done(val summary: String) : AutoStepCommand
}

/**
 * Multi-step Observe -> Decide -> Act cross-app UI automation loop powered by LoomAccessibilityService
 * and Gemini fast UI planner. Automatically halts before irreversible payment/order/send actions.
 */
object AutonomousAgentRunner {
    private const val MAX_STEPS = 7

    fun runFlow(
        context: Context,
        appName: String,
        goal: String,
        launchOrNotify: (Context, Intent, String) -> String,
    ): String {
        val svc = LoomAccessibilityService.instance
            ?: return "permission_needed: Enable 'Loom Screen Control' in Accessibility Settings so Auto-Pilot can navigate inside apps."
        val settings = SettingsStore.get(context).current()
        val apiKey = settings.debugApiKey.replace(Regex("\\s+"), "")
        if (apiKey.isBlank()) {
            return "Add your Gemini API key in Settings to unlock Autonomous Multi-Step Navigation."
        }

        if (appName.isNotBlank()) {
            val launchMsg = AppAndDeviceTools.launchAppByName(context, appName, launchOrNotify)
            if (launchMsg.startsWith("Could not find") || launchMsg.startsWith("App ")) {
                return launchMsg
            }
            runCatching { Thread.sleep(1600L) }
        }

        val trace = mutableListOf<String>()
        val model = settings.modelName.takeIf { it.startsWith("gemini") } ?: "gemini-2.5-flash"

        for (step in 1..MAX_STEPS) {
            val screenSummary = svc.readScreenSummary(maxItems = 60)
            val stepPrompt = buildStepPrompt(goal, step, MAX_STEPS, trace, screenSummary)
            val rawDecision = queryPlanner(apiKey, model, stepPrompt)
                ?: return "Auto-Pilot paused at step $step (${trace.joinToString(" -> ")}). Screen: ${screenSummary.take(180)}"

            val cmd = parseStepCommand(rawDecision)
            when (cmd) {
                is AutoStepCommand.Tap -> {
                    if (isIrreversibleActionLabel(cmd.target)) {
                        return "AUTO_PILOT_CONFIRM: Reached '${cmd.target}' on screen. Ask the user to confirm before tapping payment/order/send!"
                    }
                    val res = svc.tapByQuery(cmd.target)
                    trace += "Tap(${cmd.target})"
                    CheviLogger.i("AutoPilot", "Step $step: Tap('${cmd.target}') -> $res")
                }
                is AutoStepCommand.Type -> {
                    val res = svc.typeText(cmd.text, cmd.fieldHint, cmd.submit)
                    trace += "Type('${cmd.text}')"
                    CheviLogger.i("AutoPilot", "Step $step: Type -> $res")
                }
                is AutoStepCommand.Scroll -> {
                    svc.scroll(cmd.direction)
                    trace += "Scroll(${cmd.direction})"
                }
                is AutoStepCommand.Back -> {
                    svc.performGlobal("back")
                    trace += "Back"
                }
                is AutoStepCommand.ConfirmRequired -> {
                    return "AUTO_PILOT_CONFIRM: ${cmd.question} (Steps taken: ${trace.joinToString(" -> ")})"
                }
                is AutoStepCommand.Done -> {
                    trace += "Done"
                    return "Auto-Pilot completed '$goal': ${cmd.summary} (Steps: ${trace.joinToString(" -> ")})"
                }
            }
            runCatching { Thread.sleep(850L) }
        }

        val finalScreen = svc.readScreenSummary(maxItems = 25)
        return "Auto-Pilot reached step limit ($MAX_STEPS). Steps: ${trace.joinToString(" -> ")} | Current screen: $finalScreen"
    }

    private fun buildStepPrompt(
        goal: String,
        step: Int,
        maxSteps: Int,
        history: List<String>,
        screenSummary: String,
    ): String {
        val hist = if (history.isEmpty()) "none yet" else history.joinToString(" -> ")
        return """
You control an Android phone via Accessibility UI tree to achieve a user's multi-step goal.
User Goal: "$goal"
Step: $step of $maxSteps
Previous steps: $hist
Current Screen State:
$screenSummary

Pick EXACTLY ONE next action line using one of these strict formats:
TAP:<exact clickable or visible text on screen>
TYPE:<field hint or empty>|||<text to enter>|||<true or false to submit>
SCROLL:<down or up>
BACK
CONFIRM:<short confirmation question BEFORE tapping Pay, Place Order, Checkout, Send Money, or final Send>
DONE:<short 1-line summary when the goal screen/state has already been reached>

Output ONLY that single command line, no markdown or extra text.
        """.trimIndent()
    }

    private fun queryPlanner(apiKey: String, model: String, prompt: String): String? {
        val candidates = listOf(model, "gemini-2.5-flash", "gemini-2.0-flash").distinct()
        for (m in candidates) {
            var conn: HttpURLConnection? = null
            try {
                val url = "https://generativelanguage.googleapis.com/v1beta/models/${URLEncoder.encode(m, "UTF-8")}:generateContent"
                val body = JSONObject().put(
                    "contents",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("parts", JSONArray().put(JSONObject().put("text", prompt))),
                    ),
                ).toString()
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 8_000
                    readTimeout = 15_000
                    setRequestProperty("content-type", "application/json")
                    setRequestProperty("x-goog-api-key", apiKey)
                }
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode in 200..299) {
                    val raw = conn.inputStream.bufferedReader().use { it.readText() }
                    return VisionEyeHelper.extractVisionAnswer(raw)
                }
            } catch (e: Exception) {
                CheviLogger.w("AutoPilot", "Planner error on $m", e)
            } finally {
                conn?.disconnect()
            }
        }
        return null
    }

    fun parseStepCommand(rawLine: String): AutoStepCommand {
        val clean = rawLine.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
        val upper = clean.uppercase()
        return when {
            upper.startsWith("TAP:") -> AutoStepCommand.Tap(clean.substringAfter(":").trim())
            upper.startsWith("TYPE:") -> {
                val rest = clean.substringAfter(":")
                val parts = rest.split("|||")
                val hint = parts.getOrNull(0)?.trim().orEmpty()
                val text = parts.getOrNull(1)?.trim().orEmpty()
                val submit = parts.getOrNull(2)?.trim()?.equals("true", ignoreCase = true) ?: true
                AutoStepCommand.Type(hint, text, submit)
            }
            upper.startsWith("SCROLL:") -> AutoStepCommand.Scroll(clean.substringAfter(":").trim().lowercase().ifBlank { "down" })
            upper == "BACK" -> AutoStepCommand.Back
            upper.startsWith("CONFIRM:") -> AutoStepCommand.ConfirmRequired(clean.substringAfter(":").trim())
            upper.startsWith("DONE:") -> AutoStepCommand.Done(clean.substringAfter(":").trim())
            else -> AutoStepCommand.Done(clean.ifBlank { "Step paused" })
        }
    }

    fun isIrreversibleActionLabel(label: String): Boolean {
        val low = label.trim().lowercase()
        return listOf(
            "pay ", "pay ₹", "pay rs", "place order", "confirm order", "checkout",
            "send money", "transfer", "proceed to pay", "delete account", "upi pin",
        ).any { it in low } || low == "pay"
    }
}
