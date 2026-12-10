package com.trnqlo85.monthcalendar.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.CalendarContract
import android.widget.Toast
import java.util.Calendar

class MonthCalendarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
        ShortcutHelper.registerShortcuts(context)
        scheduleMidnightUpdate(context)
        schedulePeriodicSync(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleMidnightUpdate(context)
        schedulePeriodicSync(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelMidnightUpdate(context)
        cancelPeriodicSync(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (appWidgetId in appWidgetIds) {
            WidgetPrefs.delete(context, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_SELECT_DAY -> {
                val appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                val year = intent.getIntExtra(EXTRA_YEAR, -1)
                val month = intent.getIntExtra(EXTRA_MONTH, -1)
                val dayNum = intent.getIntExtra(EXTRA_DAY_NUM, -1)
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID &&
                    year >= 1970 &&
                    month in 0..11 &&
                    dayNum in 1..31
                ) {
                    val now = Calendar.getInstance()
                    val todayDate = SelectedDate(
                        now.get(Calendar.YEAR),
                        now.get(Calendar.MONTH),
                        now.get(Calendar.DAY_OF_MONTH)
                    )
                    val tapped = SelectedDate(year, month, dayNum)

                    // Tapping today resets to Today; tapping any other date keeps it selected
                    val newSelected = if (tapped == todayDate) null else tapped
                    WidgetPrefs.setSelectedDate(context, appWidgetId, newSelected)

                    val appWidgetManager = AppWidgetManager.getInstance(context)
                    updateWidget(context, appWidgetManager, appWidgetId)
                }
            }
            ACTION_PREV_MONTH -> {
                val appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val nextOffset = WidgetPrefs.getMonthOffset(context, appWidgetId) - 1
                    WidgetPrefs.setMonthOffset(context, appWidgetId, nextOffset)
                    updateWidget(context, AppWidgetManager.getInstance(context), appWidgetId)
                }
            }
            ACTION_NEXT_MONTH -> {
                val appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val nextOffset = WidgetPrefs.getMonthOffset(context, appWidgetId) + 1
                    WidgetPrefs.setMonthOffset(context, appWidgetId, nextOffset)
                    updateWidget(context, AppWidgetManager.getInstance(context), appWidgetId)
                }
            }
            ACTION_RESET_TODAY -> {
                val appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    WidgetPrefs.setMonthOffset(context, appWidgetId, 0)
                    WidgetPrefs.setSelectedDate(context, appWidgetId, null)
                    updateWidget(context, AppWidgetManager.getInstance(context), appWidgetId)
                }
            }
            ACTION_OPEN_EVENT -> {
                if (intent.getBooleanExtra(EXTRA_IS_ADD_EVENT, false)) {
                    val startMillis = intent.getLongExtra(EXTRA_START_MILLIS, System.currentTimeMillis())
                    val insertIntent = Intent(Intent.ACTION_INSERT).apply {
                        data = CalendarContract.Events.CONTENT_URI
                        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
                        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 60L * 60L * 1000L)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    try {
                        context.startActivity(insertIntent)
                    } catch (_: Exception) {
                        // Ignore if no calendar app is installed
                    }
                } else {
                    val eventId = intent.getLongExtra(EXTRA_EVENT_ID, -1L)
                    if (eventId != -1L) {
                        val eventUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
                        val openIntent = Intent(Intent.ACTION_VIEW, eventUri).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        try {
                            context.startActivity(openIntent)
                        } catch (_: Exception) {
                            // Ignore if no calendar app is installed
                        }
                    }
                }
            }
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            ACTION_MIDNIGHT_UPDATE -> {
                for (id in getActiveWidgetIds(context)) {
                    WidgetPrefs.setSelectedDate(context, id, null)
                    WidgetPrefs.setMonthOffset(context, id, 0)
                }
                updateAllWidgets(context)
                scheduleMidnightUpdate(context)
                schedulePeriodicSync(context)
            }
            ACTION_MANUAL_SYNC -> {
                updateAllWidgets(context)
                scheduleMidnightUpdate(context)
                schedulePeriodicSync(context)
                Toast.makeText(
                    context,
                    context.getString(R.string.calendar_synced_toast),
                    Toast.LENGTH_SHORT
                ).show()
            }
            Intent.ACTION_PROVIDER_CHANGED,
            ACTION_PERIODIC_SYNC,
            ACTION_REFRESH -> {
                updateAllWidgets(context)
                scheduleMidnightUpdate(context)
                schedulePeriodicSync(context)
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.trnqlo85.monthcalendar.widget.ACTION_REFRESH"
        const val ACTION_PERIODIC_SYNC = "com.trnqlo85.monthcalendar.widget.ACTION_PERIODIC_SYNC"
        const val ACTION_MANUAL_SYNC = "com.trnqlo85.monthcalendar.widget.ACTION_MANUAL_SYNC"
        const val ACTION_MIDNIGHT_UPDATE = "com.trnqlo85.monthcalendar.widget.ACTION_MIDNIGHT_UPDATE"
        const val ACTION_OPEN_EVENT = "com.trnqlo85.monthcalendar.widget.ACTION_OPEN_EVENT"
        const val ACTION_SELECT_DAY = "com.trnqlo85.monthcalendar.widget.ACTION_SELECT_DAY"
        const val ACTION_PREV_MONTH = "com.trnqlo85.monthcalendar.widget.ACTION_PREV_MONTH"
        const val ACTION_NEXT_MONTH = "com.trnqlo85.monthcalendar.widget.ACTION_NEXT_MONTH"
        const val ACTION_RESET_TODAY = "com.trnqlo85.monthcalendar.widget.ACTION_RESET_TODAY"
        const val EXTRA_EVENT_ID = "extra_event_id"
        const val EXTRA_IS_ADD_EVENT = "extra_is_add_event"
        const val EXTRA_START_MILLIS = "extra_start_millis"
        const val EXTRA_YEAR = "extra_year"
        const val EXTRA_MONTH = "extra_month"
        const val EXTRA_DAY_NUM = "extra_day_num"

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            if (CalendarRepository.hasCalendarPermission(context)) {
                WidgetPrefs.setLastSyncMillis(context)
            }
            val config = WidgetPrefs.load(context, appWidgetId)
            val views = WidgetRenderer.buildRemoteViews(context, appWidgetId)
            appWidgetManager.updateAppWidget(appWidgetId, views)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S &&
                config.layoutMode != WidgetPrefs.LAYOUT_DUAL_MONTH
            ) {
                appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.events_list)
            }
        }

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = getActiveWidgetIds(context)
            if (ids.isEmpty()) return
            for (id in ids) {
                updateWidget(context, appWidgetManager, id)
            }
        }

        fun getActiveWidgetIds(context: Context): IntArray {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, MonthCalendarWidgetProvider::class.java)
            return appWidgetManager.getAppWidgetIds(component)
        }

        fun scheduleMidnightUpdate(context: Context) {
            if (getActiveWidgetIds(context).isEmpty()) return
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val nextMidnight = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 5)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val pi = midnightPendingIntent(context)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMidnight, pi)
                } catch (_: SecurityException) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMidnight, pi)
                }
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMidnight, pi)
            }
        }

        private fun cancelMidnightUpdate(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(midnightPendingIntent(context))
        }

        private fun midnightPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, MonthCalendarWidgetProvider::class.java).apply {
                action = ACTION_MIDNIGHT_UPDATE
            }
            return PendingIntent.getBroadcast(
                context,
                9001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun schedulePeriodicSync(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            alarmManager?.cancel(periodicSyncPendingIntent(context))

            if (getActiveWidgetIds(context).isEmpty()) {
                CalendarContentJobService.cancel(context)
                return
            }

            CalendarContentJobService.schedule(context)

            val intervalMinutes = WidgetPrefs.getSyncIntervalMinutes(context)
            if (intervalMinutes <= 0) return

            val triggerAtMillis = System.currentTimeMillis() + intervalMinutes * 60_000L
            alarmManager?.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                periodicSyncPendingIntent(context)
            )
        }

        fun cancelPeriodicSync(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            alarmManager?.cancel(periodicSyncPendingIntent(context))
            CalendarContentJobService.cancel(context)
        }

        private fun periodicSyncPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, MonthCalendarWidgetProvider::class.java).apply {
                action = ACTION_PERIODIC_SYNC
            }
            return PendingIntent.getBroadcast(
                context,
                9002,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
