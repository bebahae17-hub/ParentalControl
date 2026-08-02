package com.example.parentalcontrol

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat

class AppWatcherAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return
        val prefs = AppPreferences(applicationContext)

        if (!prefs.isLockModeEnabled()) return

        val whitelist = prefs.getWhitelistedApps()
        val ownPackage = applicationContext.packageName
        val launcherPackages = listOf(
            "com.android.systemui",
            "com.google.android.apps.nexuslauncher",
            "com.android.launcher3"
        )

        if (packageName != ownPackage &&
            packageName !in whitelist &&
            packageName !in launcherPackages
        ) {
            // App not allowed -> go home and re-show the lock overlay
            performGlobalAction(GLOBAL_ACTION_HOME)

            val overlayIntent = Intent(this, LockOverlayService::class.java)
            ContextCompat.startForegroundService(this, overlayIntent)
        }
    }

    override fun onInterrupt() {}

    override fun onServiceConnected() {
        super.onServiceConnected()
        val info = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            notificationTimeout = 100
            flags = AccessibilityServiceInfo.DEFAULT
        }
        serviceInfo = info
    }
}
