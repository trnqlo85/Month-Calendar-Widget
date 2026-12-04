package com.trnqlo.samsungcalendarwidget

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

    override fun onCreate() {
        reloadData()
    }

    override fun onDataSetChanged() {
        reloadData()
    }

    private fun reloadData() {
        config = WidgetPrefs.load(context, appWidgetId)
        val selectedDate = WidgetPrefs.getSelectedDate(context, appWidgetId)
        events = CalendarRepository.getEventsForWidget(context, config, selectedDate)
    }

    override fun onDestroy() {
        events = emptyList()
    }

    override fun getCount(): Int = events.size

    override fun getViewAt(position: Int): RemoteViews {
        if (position < 0 || position >= events.size) {
            return RemoteViews(context.packageName, R.layout.item_event)
        }

        val item = events[position]
        val isDark = config.isDarkTheme(context)
        val primaryText = ContextCompat.getColor(
            context,
            if (isDark) R.color.text_primary_dark else R.color.text_primary_light
        )
        val secondaryText = ContextCompat.getColor(
            context,
            if (isDark) R.color.text_secondary_dark else R.color.text_secondary_light
        )

        return WidgetRenderer.buildEventItemRemoteViews(context, item, primaryText, secondaryText)
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long {
        return events.getOrNull(position)?.eventId ?: position.toLong()
    }

    override fun hasStableIds(): Boolean = false
}
