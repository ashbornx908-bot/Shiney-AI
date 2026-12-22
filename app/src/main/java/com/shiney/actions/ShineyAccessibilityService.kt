package com.shiney.actions

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Single accessibility front-end for all screen reading and phone automation.
 * Every public entry point is null-safe on [rootInActiveWindow] and never throws
 * when the service is disconnected or the active window has no content tree.
 *
 * Upgraded with:
 * - [dumpScreenNodes]: emits clickable/editable nodes with text, contentDescription,
 *   resourceId and center (x,y) bounds.
 * - [tapByCoordinates] / [swipeByCoordinates]: gesture-based fallback for WebView,
 *   Canvas, games and custom UIs where accessibility nodes are missing.
 * - [withRetry]: multi-step retry helper (up to 3 retries, 500–800ms backoff).
 */
class ShineyAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: ShineyAccessibilityService? = null
            private set

        fun isConnected(): Boolean = instance != null
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    /** Returns a compact, de-duplicated list of readable nodes on the active screen. */
    fun dumpScreenText(maxItems: Int = 80): String {
        val root = rootInActiveWindow ?: return "(no active window)"
        val items = mutableListOf<String>()

        fun walk(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 40 || items.size >= maxItems) return
            val text = node.text?.toString()?.trim().orEmpty()
            val description = node.contentDescription?.toString()?.trim().orEmpty()
            val label = text.ifEmpty { description }
            if (label.isNotEmpty()) {
                val kind = when {
                    node.isEditable -> "[INPUT]"
                    node.isClickable -> "[BTN]"
                    else -> "[TXT]"
                }
                val entry = "$kind ${label.take(80)}"
                if (entry !in items) items.add(entry)
            }
            for (index in 0 until node.childCount) {
                walk(node.getChild(index), depth + 1)
            }
        }

        walk(root, 0)
        return if (items.isEmpty()) "(no readable elements)" else items.joinToString("\n")
    }

    /**
     * Dumps all visible clickable/editable accessibility nodes with their
     * text, content description, resource ID and center (x, y) bounds.
     * Safe on restricted/system screens — returns an empty report instead of crashing.
     */
    fun dumpScreenNodes(maxItems: Int = 120): String {
        val root = rootInActiveWindow ?: return "(no active window)"
        val items = mutableListOf<String>()

        fun walk(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 40 || items.size >= maxItems) return
            val isInteractive = node.isClickable || node.isEditable || node.isFocusable
            if (isInteractive) {
                val text = node.text?.toString()?.trim() ?: ""
                val description = node.contentDescription?.toString()?.trim() ?: ""
                val resId = node.viewIdResourceName?.toString() ?: ""
                val bounds = Rect()
                node.getBoundsInScreen(bounds)
                val cx = bounds.centerX()
                val cy = bounds.centerY()
                val label = text.ifEmpty { description }.ifEmpty { resId }.ifEmpty { "(unnamed)" }
                val entry = "[${if (node.isEditable) "INPUT" else if (node.isClickable) "BTN" else "FOCUS"}] " +
                    "${label.take(60)} | res=$resId | center=($cx,$cy)"
                if (entry !in items) items.add(entry)
            }
            for (index in 0 until node.childCount) {
                walk(node.getChild(index), depth + 1)
            }
        }

        walk(root, 0)
        return if (items.isEmpty()) "(no interactive nodes)" else items.joinToString("\n")
    }

    /** Taps the first matching text or content-description node, climbing to a clickable parent. */
    fun clickByText(target: String): Boolean {
        val value = target.trim()
        if (value.isEmpty()) return false
        val root = rootInActiveWindow ?: return false

        val matches = root.findAccessibilityNodeInfosByText(value).toMutableList()
        collectByDescription(root, value, matches)

        for (match in matches) {
            var current: AccessibilityNodeInfo? = match
            while (current != null) {
                if (current.isClickable && current.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    return true
                }
                current = current.parent
            }
        }
        return false
    }

    private fun collectByDescription(
        node: AccessibilityNodeInfo?,
        target: String,
        matches: MutableList<AccessibilityNodeInfo>
    ) {
        if (node == null || matches.size >= 40) return
        val description = node.contentDescription?.toString()?.trim().orEmpty()
        if (description.isNotEmpty() && (description == target || description.contains(target, ignoreCase = true))) {
            matches.add(node)
        }
        for (index in 0 until node.childCount) {
            collectByDescription(node.getChild(index), target, matches)
        }
    }

    /** Types into the focused input field, or the first editable field when none is focused. */
    fun typeText(text: String): Boolean {
        if (text.isEmpty()) return false
        val root = rootInActiveWindow ?: return false
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        val target = focused ?: findFirstEditable(root) ?: return false
        val arguments = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
    }

    private fun findFirstEditable(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.isEditable) return node
        for (index in 0 until node.childCount) {
            val found = findFirstEditable(node.getChild(index))
            if (found != null) return found
        }
        return null
    }

    /** Scrolls the first scrollable node, falling back to a device gesture. */
    fun scroll(up: Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        val action = if (up) {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        }
        if (findScrollable(root, action)) return true
        return gestureScroll(up)
    }

    private fun findScrollable(node: AccessibilityNodeInfo?, action: Int): Boolean {
        if (node == null) return false
        if (node.isScrollable && node.performAction(action)) return true
        for (index in 0 until node.childCount) {
            if (findScrollable(node.getChild(index), action)) return true
        }
        return false
    }

    private fun gestureScroll(up: Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        val bounds = Rect()
        root.getBoundsInWindow(bounds)
        if (bounds.width() <= 0 || bounds.height() <= 0) return false

        val centerX = bounds.centerX().toFloat()
        val startY = if (up) bounds.bottom.toFloat() - 120f else bounds.top.toFloat() + 120f
        val endY = if (up) bounds.top.toFloat() + 120f else bounds.bottom.toFloat() - 120f
        val path = Path().apply {
            moveTo(centerX, startY)
            lineTo(centerX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 320L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return runCatching { dispatchGesture(gesture, null, mainHandler) }.getOrDefault(false)
    }

    /**
     * Coordinate-based tap using dispatchGesture(). Fallback for WebView, Canvas,
     * games and custom UIs where accessibility nodes are missing.
     * Coordinates are in screen pixels. Safe — never throws on restricted screens.
     */
    fun tapByCoordinates(x: Int, y: Int): Boolean {
        val root = rootInActiveWindow ?: return false
        val bounds = Rect()
        root.getBoundsInWindow(bounds)
        if (bounds.width() <= 0 || bounds.height() <= 0) return false
        // Clamp coordinates inside the visible window bounds
        val clampedX = x.coerceIn(bounds.left, bounds.right - 1)
        val clampedY = y.coerceIn(bounds.top, bounds.bottom - 1)
        val path = Path().apply {
            moveTo(clampedX.toFloat(), clampedY.toFloat())
            lineTo(clampedX.toFloat(), clampedY.toFloat())
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 120L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return runCatching { dispatchGesture(gesture, null, mainHandler) }.getOrDefault(false)
    }

    /**
     * Coordinate-based swipe using dispatchGesture(). Fallback for scrollable
     * content where accessibility scroll nodes are missing.
     * Coordinates are in screen pixels. Safe — never throws on restricted screens.
     */
    fun swipeByCoordinates(x1: Int, y1: Int, x2: Int, y2: Int): Boolean {
        val root = rootInActiveWindow ?: return false
        val bounds = Rect()
        root.getBoundsInWindow(bounds)
        if (bounds.width() <= 0 || bounds.height() <= 0) return false
        val clampedX1 = x1.coerceIn(bounds.left, bounds.right - 1).toFloat()
        val clampedY1 = y1.coerceIn(bounds.top, bounds.bottom - 1).toFloat()
        val clampedX2 = x2.coerceIn(bounds.left, bounds.right - 1).toFloat()
        val clampedY2 = y2.coerceIn(bounds.top, bounds.bottom - 1).toFloat()
        val path = Path().apply {
            moveTo(clampedX1, clampedY1)
            lineTo(clampedX2, clampedY2)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 400L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return runCatching { dispatchGesture(gesture, null, mainHandler) }.getOrDefault(false)
    }

    /**
     * Retry helper for multi-step goals: retries [action] up to [maxRetries] times
     * with [delayMs] backoff when it returns false (element not immediately visible
     * after opening an app, etc.). Returns true on first success.
     */
    fun withRetry(maxRetries: Int = 3, delayMs: Long = 650, action: () -> Boolean): Boolean {
        for (attempt in 1..maxRetries) {
            if (action()) return true
            if (attempt < maxRetries) {
                try { Thread.sleep(delayMs) } catch (_: InterruptedException) { Thread.currentThread().interrupt() }
            }
        }
        return false
    }

    /** Wraps the accessibility global action so callers get a Boolean, never a throw. */
    fun performGlobal(action: Int): Boolean =
        runCatching { performGlobalAction(action) }.getOrDefault(false)

    fun takeScreenshot(): Boolean {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) return false
        return performGlobal(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
    }

    fun openNotifications(): Boolean = performGlobal(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)

    fun openQuickSettings(): Boolean = performGlobal(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)

    fun goBack(): Boolean = performGlobal(AccessibilityService.GLOBAL_ACTION_BACK)

    fun goHome(): Boolean = performGlobal(AccessibilityService.GLOBAL_ACTION_HOME)

    fun openRecents(): Boolean = performGlobal(AccessibilityService.GLOBAL_ACTION_RECENTS)
}
