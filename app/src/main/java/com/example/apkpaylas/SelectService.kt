package com.example.apkpaylas

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class SelectService : AccessibilityService() {
    companion object {
        var selecting = false
        var connected = false
    }

    override fun onServiceConnected() {
        connected = true
    }

    override fun onUnbind(intent: Intent?): Boolean {
        connected = false
        return super.onUnbind(intent)
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!selecting || event.eventType != AccessibilityEvent.TYPE_VIEW_LONG_CLICKED) return

        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launcher = packageManager.resolveActivity(home, 0)?.activityInfo?.packageName
        if (event.packageName?.toString() != launcher) return

        val names = (event.text + listOfNotNull(event.contentDescription))
            .flatMap { listOf(it.toString(), it.toString().substringBefore(",")) }
            .map { it.trim() }

        val app = Apps.list(this).firstOrNull { (label, _) ->
            names.any { it.equals(label, ignoreCase = true) }
        } ?: return

        selecting = false
        startActivity(
            Intent(this, PanelActivity::class.java)
                .putExtra("package", app.second.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }
}
