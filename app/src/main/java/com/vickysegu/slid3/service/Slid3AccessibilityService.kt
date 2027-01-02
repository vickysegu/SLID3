package com.vickysegu.slid3.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Lightweight gesture-only AccessibilityService used by modern Android launchers
 * (Android 9-15, MIUI/HyperOS, OneUI, ColorOS, Pixel) to expand the native
 * System Control Center (Quick Settings) and Notification Shade reliably.
 * Does not inspect or read any window content.
 */
class Slid3AccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally unused: gesture-only service.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: Slid3AccessibilityService? = null

        fun isConnected(): Boolean = instance != null

        fun expandQuickSettings(): Boolean {
            val svc = instance ?: return false
            return svc.performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
        }

        fun expandNotifications(): Boolean {
            val svc = instance ?: return false
            return svc.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
        }
    }
}
