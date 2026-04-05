package com.example.reelsblockerapp

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.text

// REMOVED THE COMPOSE SEMANTICS IMPORT - IT WAS CAUSING ERRORS

class ReelsBlockerService : AccessibilityService() {

    private var lastRedirectTime: Long = 0
    private val COOLDOWN_MS = 1500 // Gives Instagram time to finish the tab switch animation

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return

        // 1. Performance: Only process Instagram
        if (event.packageName?.toString() != "com.instagram.android") return

        // 2. Only trigger on major UI changes to save battery
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return

        val root = rootInActiveWindow ?: return

        // 3. Throttle: If we just redirected, wait a moment before checking again
        if (System.currentTimeMillis() - lastRedirectTime < COOLDOWN_MS) return

        // 4. Logic: Detect if we are on the Reels Tab
        if (isUserOnReelsTab(root)) {
            Log.d("ReelsBlocker", "Reels Tab detected! Redirecting to Home...")

            if (tryClickHomeTab(root)) {
                lastRedirectTime = System.currentTimeMillis()
            }
        }
    }

    private fun isUserOnReelsTab(root: AccessibilityNodeInfo): Boolean {
        // We look specifically for the Reels button in the bottom bar.
        // It must be SELECTED and it must NOT have text (tabs are usually icons only).
        val reelsTab = findBottomTab(root, listOf("reels", "reel", "clips"))

        // Only block if the tab is SELECTED (meaning user is actually looking at it)
        return reelsTab?.isSelected == true
    }

    private fun tryClickHomeTab(root: AccessibilityNodeInfo): Boolean {
        val homeTab = findBottomTab(root, listOf("home", "feed"))

        if (homeTab != null) {
            // CRITICAL: If Home is already selected, don't click it!
            // This prevents the "reloading home page" loop.
            if (homeTab.isSelected) return false

            return performClick(homeTab)
        }
        return false
    }

    /**
     * Finds a node that is likely a bottom navigation tab.
     * Bottom tabs in IG usually:
     * 1. Have a specific contentDescription.
     * 2. Are clickable.
     * 3. Do NOT have text labels (usually).
     */
    private fun findBottomTab(root: AccessibilityNodeInfo, keywords: List<String>): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)

        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()

            val desc = node.contentDescription?.toString()?.lowercase() ?: ""
            val hasText = !node.text.isNullOrEmpty()

            // A tab usually has the keyword in the description and is clickable
            if (keywords.any { it == desc || desc.contains(it) } && !hasText) {
                // Return the node if it's clickable, or check its parent
                if (node.isClickable || node.parent?.isClickable == true) {
                    return node
                }
            }

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    private fun performClick(node: AccessibilityNodeInfo?): Boolean {
        var current = node
        while (current != null) {
            if (current.isClickable) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
        }
        return false
    }

    override fun onInterrupt() {}
}