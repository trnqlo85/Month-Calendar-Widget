package com.trnqlo85.monthcalendar.widget

import android.appwidget.AppWidgetManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.content.ContextCompat

import java.util.Calendar

class EventsRemoteViewsService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        return EventsRemoteViewsFactory(applicationContext, appWidgetId)
    }
}

class EventsRemoteViewsFactory(
    private val context: Context,
    private val appWidgetId: Int
) : RemoteViewsService.RemoteViewsFactory {

    private var events: List<CalendarEventItem> = emptyList()
    private var config: WidgetConfig = WidgetConfig()
    private var activeStartMillis: Long = System.currentTimeMillis()

    override fun onCreate() {
        reloadData()
    }

    override fun onDataSetChanged() {
        reloadData()
    }

    private fun reloadData() {
        config = WidgetPrefs.load(context, appWidgetId)
        val selectedDate = WidgetPrefs.getSelectedDate(context, appWidgetId)
        val now = Calendar.getInstance()
        val activeYear = selectedDate?.year ?: now.get(Calendar.YEAR)
        val activeMonth = selectedDate?.month ?: now.get(Calendar.MONTH)
        val activeDay = selectedDate?.day ?: now.get(Calendar.DAY_OF_MONTH)
        activeStartMillis = Calendar.getInstance().apply {
            set(activeYear, activeMonth, activeDay, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        events = CalendarRepository.getEventsForWidget(context, config, selectedDate)
    }

    override fun onDestroy() {
        events = emptyList()
    }

    override fun getCount(): Int = if (events.isEmpty()) 0 else events.size + 1

    override fun getViewAt(position: Int): RemoteViews {
        if (position < 0 || events.isEmpty() || position > events.size) {
            return RemoteViews(context.packageName, R.layout.item_event)
        }

        val isDark = config.isDarkTheme(context)
        val primaryText = ContextCompat.getColor(
            context,
            if (isDark) R.color.text_primary_dark else R.color.text_primary_light
        )
        val secondaryText = ContextCompat.getColor(
            context,
            if (isDark) R.color.text_secondary_dark else R.color.text_secondary_light
        )

        if (position == events.size) {
            return WidgetRenderer.buildAddEventItemRemoteViews(context, secondaryText, activeStartMillis)
        }

        return WidgetRenderer.buildEventItemRemoteViews(context, events[position], primaryText, secondaryText)
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 2

    override fun getItemId(position: Int): Long {
        if (position == events.size) return -100L
        return events.getOrNull(position)?.eventId ?: position.toLong()
    }

    override fun hasStableIds(): Boolean = false
}
