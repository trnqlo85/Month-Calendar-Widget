package com.trnqlo85.monthcalendar.widget

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon

object ShortcutHelper {

    fun registerShortcuts(context: Context) {
        val shortcutManager = context.getSystemService(ShortcutManager::class.java) ?: return

        val settingsIntent = Intent(context, WidgetConfigActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val settingsShortcut = ShortcutInfo.Builder(context, "widget_settings")
            .setShortLabel("Widget Settings")
            .setLongLabel("Customize Calendar Widget")
            .setIcon(Icon.createWithResource(context, R.drawable.ic_settings))
            .setIntent(settingsIntent)
            .build()

        val refreshIntent = Intent(context, MainActivity::class.java).apply {
            action = MonthCalendarWidgetProvider.ACTION_REFRESH
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val refreshShortcut = ShortcutInfo.Builder(context, "sync_calendar")
            .setShortLabel("Sync Calendar")
            .setLongLabel("Sync Google Calendar Now")
            .setIcon(Icon.createWithResource(context, R.drawable.ic_refresh))
            .setIntent(refreshIntent)
            .build()

        try {
            shortcutManager.dynamicShortcuts = listOf(settingsShortcut, refreshShortcut)
        } catch (_: Exception) {
            // Ignore on launchers that restrict dynamic shortcuts
        }
    }
}
