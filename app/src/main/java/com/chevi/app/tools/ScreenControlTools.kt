package com.chevi.app.tools

import com.chevi.app.phone.LoomAccessibilityService

/**
 * Registers universal in-app screen control tools powered by LoomAccessibilityService:
 * reading active screen buttons/elements, tapping any item by voice, scrolling feeds/reels,
 * typing text, and global navigation (back/home/recents/screenshot).
 */
object ScreenControlTools {
    fun registerAll(register: (ToolDefinition) -> Unit) {
        register(
            ToolDefinition(
                name = "read_screen",
                description = "Read visible interactive buttons, tabs, chats, and text fields on the current app screen so you know what to tap",
                properties = emptyList(),
                executor = { ctx, _ ->
                    val svc = LoomAccessibilityService.instance
                        ?: return@ToolDefinition permissionPrompt(ctx)
                    svc.readScreenSummary()
                },
            ),
        )

        register(
            ToolDefinition(
                name = "tap_on_screen",
                description = "Tap a button, tab, video, message, contact, or camera shutter currently visible on screen by name or description",
                properties = listOf(
                    ToolProp("target", "string", "Visible text or button name (e.g. Reels, Messages, Search, Shutter, Send, Switch camera)"),
                ),
                executor = { ctx, a ->
                    val svc = LoomAccessibilityService.instance
                        ?: return@ToolDefinition permissionPrompt(ctx)
                    svc.tapByQuery(a.getString("target"))
                },
            ),
        )

        register(
            ToolDefinition(
                name = "scroll_screen",
                description = "Scroll or swipe the current app screen (e.g. scroll Instagram reels/feed down, go up, or swipe left/right)",
                properties = listOf(
                    ToolProp("direction", "string", "One of: down, up, left, right (down advances reels/feeds)", required = false),
                ),
                executor = { ctx, a ->
                    val svc = LoomAccessibilityService.instance
                        ?: return@ToolDefinition permissionPrompt(ctx)
                    svc.scroll(a.optString("direction", "down"))
                },
            ),
        )

        register(
            ToolDefinition(
                name = "type_on_screen",
                description = "Type text into a focused input/search box or chat field on screen and optionally submit it",
                properties = listOf(
                    ToolProp("text", "string", "Text to type"),
                    ToolProp("field_hint", "string", "Optional input hint/label to target", required = false),
                    ToolProp("submit", "boolean", "Whether to tap Send/Search after typing", required = false),
                ),
                executor = { ctx, a ->
                    val svc = LoomAccessibilityService.instance
                        ?: return@ToolDefinition permissionPrompt(ctx)
                    svc.typeText(
                        text = a.getString("text"),
                        fieldHint = a.optString("field_hint", ""),
                        submit = a.optBoolean("submit", false),
                    )
                },
            ),
        )

        register(
            ToolDefinition(
                name = "system_navigation",
                description = "Perform global phone navigation: go back, go home, open recents, pull notifications, or take screenshot",
                properties = listOf(
                    ToolProp("action", "string", "One of: back, home, recents, notifications, quick_settings, screenshot"),
                ),
                executor = { ctx, a ->
                    val svc = LoomAccessibilityService.instance
                        ?: return@ToolDefinition permissionPrompt(ctx)
                    svc.performGlobal(a.getString("action"))
                },
            ),
        )
    }

    private fun permissionPrompt(ctx: android.content.Context): String {
        val enabled = LoomAccessibilityService.isEnabled(ctx)
        return if (enabled) {
            "Loom Screen Control service is starting up; try again in a second."
        } else {
            "permission_needed: Enable 'Loom Screen Control' in Phone Accessibility Settings (or tap Enable Screen Control on Loom Home) to scroll, tap buttons, and take photos hands-free."
        }
    }
}
