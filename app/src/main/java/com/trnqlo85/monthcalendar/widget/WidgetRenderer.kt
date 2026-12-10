package com.trnqlo85.monthcalendar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.text.SpannableString
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object WidgetRenderer {

    val DOW_IDS = intArrayOf(
        R.id.dow_0, R.id.dow_1, R.id.dow_2, R.id.dow_3, R.id.dow_4, R.id.dow_5, R.id.dow_6
    )

    val DAY_CELL_IDS = intArrayOf(
        R.id.day_cell_0, R.id.day_cell_1, R.id.day_cell_2, R.id.day_cell_3, R.id.day_cell_4, R.id.day_cell_5, R.id.day_cell_6,
        R.id.day_cell_7, R.id.day_cell_8, R.id.day_cell_9, R.id.day_cell_10, R.id.day_cell_11, R.id.day_cell_12, R.id.day_cell_13,
        R.id.day_cell_14, R.id.day_cell_15, R.id.day_cell_16, R.id.day_cell_17, R.id.day_cell_18, R.id.day_cell_19, R.id.day_cell_20,
        R.id.day_cell_21, R.id.day_cell_22, R.id.day_cell_23, R.id.day_cell_24, R.id.day_cell_25, R.id.day_cell_26, R.id.day_cell_27,
        R.id.day_cell_28, R.id.day_cell_29, R.id.day_cell_30, R.id.day_cell_31, R.id.day_cell_32, R.id.day_cell_33, R.id.day_cell_34,
        R.id.day_cell_35, R.id.day_cell_36, R.id.day_cell_37, R.id.day_cell_38, R.id.day_cell_39, R.id.day_cell_40, R.id.day_cell_41
    )

    val DAY_IDS = intArrayOf(
        R.id.day_0, R.id.day_1, R.id.day_2, R.id.day_3, R.id.day_4, R.id.day_5, R.id.day_6,
        R.id.day_7, R.id.day_8, R.id.day_9, R.id.day_10, R.id.day_11, R.id.day_12, R.id.day_13,
        R.id.day_14, R.id.day_15, R.id.day_16, R.id.day_17, R.id.day_18, R.id.day_19, R.id.day_20,
        R.id.day_21, R.id.day_22, R.id.day_23, R.id.day_24, R.id.day_25, R.id.day_26, R.id.day_27,
        R.id.day_28, R.id.day_29, R.id.day_30, R.id.day_31, R.id.day_32, R.id.day_33, R.id.day_34,
        R.id.day_35, R.id.day_36, R.id.day_37, R.id.day_38, R.id.day_39, R.id.day_40, R.id.day_41
    )

    val DAY_DOT_IDS = intArrayOf(
        R.id.day_dot_0, R.id.day_dot_1, R.id.day_dot_2, R.id.day_dot_3, R.id.day_dot_4, R.id.day_dot_5, R.id.day_dot_6,
        R.id.day_dot_7, R.id.day_dot_8, R.id.day_dot_9, R.id.day_dot_10, R.id.day_dot_11, R.id.day_dot_12, R.id.day_dot_13,
        R.id.day_dot_14, R.id.day_dot_15, R.id.day_dot_16, R.id.day_dot_17, R.id.day_dot_18, R.id.day_dot_19, R.id.day_dot_20,
        R.id.day_dot_21, R.id.day_dot_22, R.id.day_dot_23, R.id.day_dot_24, R.id.day_dot_25, R.id.day_dot_26, R.id.day_dot_27,
        R.id.day_dot_28, R.id.day_dot_29, R.id.day_dot_30, R.id.day_dot_31, R.id.day_dot_32, R.id.day_dot_33, R.id.day_dot_34,
        R.id.day_dot_35, R.id.day_dot_36, R.id.day_dot_37, R.id.day_dot_38, R.id.day_dot_39, R.id.day_dot_40, R.id.day_dot_41
    )

    val DOW2_IDS = intArrayOf(
        R.id.dow2_0, R.id.dow2_1, R.id.dow2_2, R.id.dow2_3, R.id.dow2_4, R.id.dow2_5, R.id.dow2_6
    )

    val DAY2_CELL_IDS = intArrayOf(
        R.id.day2_cell_0, R.id.day2_cell_1, R.id.day2_cell_2, R.id.day2_cell_3, R.id.day2_cell_4, R.id.day2_cell_5, R.id.day2_cell_6,
        R.id.day2_cell_7, R.id.day2_cell_8, R.id.day2_cell_9, R.id.day2_cell_10, R.id.day2_cell_11, R.id.day2_cell_12, R.id.day2_cell_13,
        R.id.day2_cell_14, R.id.day2_cell_15, R.id.day2_cell_16, R.id.day2_cell_17, R.id.day2_cell_18, R.id.day2_cell_19, R.id.day2_cell_20,
        R.id.day2_cell_21, R.id.day2_cell_22, R.id.day2_cell_23, R.id.day2_cell_24, R.id.day2_cell_25, R.id.day2_cell_26, R.id.day2_cell_27,
        R.id.day2_cell_28, R.id.day2_cell_29, R.id.day2_cell_30, R.id.day2_cell_31, R.id.day2_cell_32, R.id.day2_cell_33, R.id.day2_cell_34,
        R.id.day2_cell_35, R.id.day2_cell_36, R.id.day2_cell_37, R.id.day2_cell_38, R.id.day2_cell_39, R.id.day2_cell_40, R.id.day2_cell_41
    )

    val DAY2_IDS = intArrayOf(
        R.id.day2_0, R.id.day2_1, R.id.day2_2, R.id.day2_3, R.id.day2_4, R.id.day2_5, R.id.day2_6,
        R.id.day2_7, R.id.day2_8, R.id.day2_9, R.id.day2_10, R.id.day2_11, R.id.day2_12, R.id.day2_13,
        R.id.day2_14, R.id.day2_15, R.id.day2_16, R.id.day2_17, R.id.day2_18, R.id.day2_19, R.id.day2_20,
        R.id.day2_21, R.id.day2_22, R.id.day2_23, R.id.day2_24, R.id.day2_25, R.id.day2_26, R.id.day2_27,
        R.id.day2_28, R.id.day2_29, R.id.day2_30, R.id.day2_31, R.id.day2_32, R.id.day2_33, R.id.day2_34,
        R.id.day2_35, R.id.day2_36, R.id.day2_37, R.id.day2_38, R.id.day2_39, R.id.day2_40, R.id.day2_41
    )

    val DAY2_DOT_IDS = intArrayOf(
        R.id.day2_dot_0, R.id.day2_dot_1, R.id.day2_dot_2, R.id.day2_dot_3, R.id.day2_dot_4, R.id.day2_dot_5, R.id.day2_dot_6,
        R.id.day2_dot_7, R.id.day2_dot_8, R.id.day2_dot_9, R.id.day2_dot_10, R.id.day2_dot_11, R.id.day2_dot_12, R.id.day2_dot_13,
        R.id.day2_dot_14, R.id.day2_dot_15, R.id.day2_dot_16, R.id.day2_dot_17, R.id.day2_dot_18, R.id.day2_dot_19, R.id.day2_dot_20,
        R.id.day2_dot_21, R.id.day2_dot_22, R.id.day2_dot_23, R.id.day2_dot_24, R.id.day2_dot_25, R.id.day2_dot_26, R.id.day2_dot_27,
        R.id.day2_dot_28, R.id.day2_dot_29, R.id.day2_dot_30, R.id.day2_dot_31, R.id.day2_dot_32, R.id.day2_dot_33, R.id.day2_dot_34,
        R.id.day2_dot_35, R.id.day2_dot_36, R.id.day2_dot_37, R.id.day2_dot_38, R.id.day2_dot_39, R.id.day2_dot_40, R.id.day2_dot_41
    )

    private data class ThemeColors(
        val isDark: Boolean,
        val bgColor: Int,
        val primaryText: Int,
        val secondaryText: Int,
        val sundayRed: Int,
        val saturdayBlue: Int,
        val todayTextColor: Int,
        val timelineColor: Int
    )

    fun computeSafeDayNumberSizeDp(
        requestedSp: Float,
        widgetWidthDp: Int,
        layoutMode: Int,
        fontScale: Float
    ): Float {
        val calendarWidthDp = if (layoutMode == WidgetPrefs.LAYOUT_DUAL_MONTH) {
            (widgetWidthDp - 32f) * 0.50f
        } else {
            (widgetWidthDp - 20f) * 0.49f
        }
        val cellWidthDp = (calendarWidthDp / 7f).coerceAtLeast(14f)
        // Bold 2-digit numbers (e.g. "28") need ~1.25x fontSize + ~3dp padding/breathing room
        val maxFitDp = ((cellWidthDp - 3.0f) / 1.25f).coerceIn(WidgetPrefs.MIN_DAY_NUMBER_SIZE_SP, 16.0f)
        val requestedDp = requestedSp.coerceIn(
            WidgetPrefs.MIN_DAY_NUMBER_SIZE_SP,
            WidgetPrefs.MAX_DAY_NUMBER_SIZE_SP
        ) * fontScale.coerceAtLeast(1.0f)
        return requestedDp.coerceIn(WidgetPrefs.MIN_DAY_NUMBER_SIZE_SP, maxFitDp)
    }

    fun formatOrdinalDayMonth(year: Int, month: Int, day: Int, currentYear: Int): String {
        val cal = Calendar.getInstance().apply {
            set(year, month, day, 12, 0, 0)
        }
        val rawMonth = SimpleDateFormat("MMMM", Locale.getDefault()).format(cal.time)
        val monthName = rawMonth.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
        val suffix = if (day in 11..13) {
            "th"
        } else {
            when (day % 10) {
                1 -> "st"
                2 -> "nd"
                3 -> "rd"
                else -> "th"
            }
        }
        return if (year == currentYear) {
            "$day$suffix $monthName"
        } else {
            "$day$suffix $monthName $year"
        }
    }

    fun formatMonthHeader(year: Int, month: Int, currentYear: Int): String {
        val cal = Calendar.getInstance().apply {
            set(year, month, 1, 12, 0, 0)
        }
        val pattern = if (year == currentYear) "MMMM" else "MMM yyyy"
        val raw = SimpleDateFormat(pattern, Locale.getDefault()).format(cal.time)
        return raw.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
    }

    fun buildRemoteViews(context: Context, appWidgetId: Int): RemoteViews {
        val config = WidgetPrefs.load(context, appWidgetId)
        val isDark = config.isDarkTheme(context)
        val layoutRes = when (config.layoutMode) {
            WidgetPrefs.LAYOUT_EVENTS_LEFT -> R.layout.widget_month_calendar_events_left
            WidgetPrefs.LAYOUT_DUAL_MONTH -> R.layout.widget_month_calendar_dual
            else -> R.layout.widget_month_calendar
        }
        val views = RemoteViews(context.packageName, layoutRes)

        val colors = ThemeColors(
            isDark = isDark,
            bgColor = ContextCompat.getColor(
                context,
                if (isDark) R.color.widget_bg_dark else R.color.widget_bg_light
            ),
            primaryText = ContextCompat.getColor(
                context,
                if (isDark) R.color.text_primary_dark else R.color.text_primary_light
            ),
            secondaryText = ContextCompat.getColor(
                context,
                if (isDark) R.color.text_secondary_dark else R.color.text_secondary_light
            ),
            sundayRed = ContextCompat.getColor(
                context,
                if (isDark) R.color.sunday_red_dark else R.color.sunday_red_light
            ),
            saturdayBlue = ContextCompat.getColor(
                context,
                if (isDark) R.color.saturday_blue_dark else R.color.saturday_blue_light
            ),
            todayTextColor = ContextCompat.getColor(
                context,
                if (isDark) R.color.text_primary_light else R.color.text_primary_dark
            ),
            timelineColor = ContextCompat.getColor(
                context,
                if (isDark) R.color.timeline_dark else R.color.timeline_light
            )
        )

        // 1. Dynamic rounded-corner background with exact aspect ratio & opacity
        val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320).takeIf { it > 0 } ?: 320
        val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 160).takeIf { it > 0 } ?: 160
        val bgBitmap = createRoundedBgBitmap(
            widthDp = widthDp,
            heightDp = heightDp,
            density = context.resources.displayMetrics.density,
            bgColor = colors.bgColor,
            alpha255 = config.backgroundAlpha255(),
            cornerRadiusDp = config.cornerRadiusDp
        )
        views.setImageViewBitmap(R.id.widget_bg, bgBitmap)

        // 2. Date & navigation state
        val now = Calendar.getInstance()
        val todayYear = now.get(Calendar.YEAR)
        val todayMonth = now.get(Calendar.MONTH)
        val todayDay = now.get(Calendar.DAY_OF_MONTH)

        val monthOffset = WidgetPrefs.getMonthOffset(context, appWidgetId)
        val selectedDate = WidgetPrefs.getSelectedDate(context, appWidgetId)

        val displayCal = Calendar.getInstance().apply {
            set(todayYear, todayMonth, 1, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, monthOffset)
        }
        val displayYear = displayCal.get(Calendar.YEAR)
        val displayMonth = displayCal.get(Calendar.MONTH)

        // 3. Month prev/next arrows

        views.setInt(R.id.btn_prev_month, "setColorFilter", colors.secondaryText)
        views.setOnClickPendingIntent(
            R.id.btn_prev_month,
            createActionBroadcastPendingIntent(
                context = context,
                appWidgetId = appWidgetId,
                action = MonthCalendarWidgetProvider.ACTION_PREV_MONTH,
                uriTag = "prev",
                requestCode = appWidgetId * 1000 + 901
            )
        )

        views.setInt(R.id.btn_next_month, "setColorFilter", colors.secondaryText)
        views.setOnClickPendingIntent(
            R.id.btn_next_month,
            createActionBroadcastPendingIntent(
                context = context,
                appWidgetId = appWidgetId,
                action = MonthCalendarWidgetProvider.ACTION_NEXT_MONTH,
                uriTag = "next",
                requestCode = appWidgetId * 1000 + 902
            )
        )

        // 4. Render layout mode
        if (config.layoutMode == WidgetPrefs.LAYOUT_DUAL_MONTH) {
            renderMonthGrid(
                context = context,
                views = views,
                appWidgetId = appWidgetId,
                config = config,
                colors = colors,
                widgetWidthDp = widthDp,
                targetYear = displayYear,
                targetMonth = displayMonth,
                todayYear = todayYear,
                todayMonth = todayMonth,
                todayDay = todayDay,
                selectedDate = null,
                monthOffset = monthOffset,
                allowDaySelection = false,
                isSecondMonth = false,
                monthTitleId = R.id.month_title,
                dowIds = DOW_IDS,
                weekRow5Id = R.id.week_row_5,
                dayCellIds = DAY_CELL_IDS,
                dayIds = DAY_IDS,
                dayDotIds = DAY_DOT_IDS
            )

            val nextCal = Calendar.getInstance().apply {
                set(displayYear, displayMonth, 1, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MONTH, 1)
            }
            renderMonthGrid(
                context = context,
                views = views,
                appWidgetId = appWidgetId,
                config = config,
                colors = colors,
                widgetWidthDp = widthDp,
                targetYear = nextCal.get(Calendar.YEAR),
                targetMonth = nextCal.get(Calendar.MONTH),
                todayYear = todayYear,
                todayMonth = todayMonth,
                todayDay = todayDay,
                selectedDate = null,
                monthOffset = monthOffset,
                allowDaySelection = false,
                isSecondMonth = true,
                monthTitleId = R.id.month_title_2,
                dowIds = DOW2_IDS,
                weekRow5Id = R.id.week2_row_5,
                dayCellIds = DAY2_CELL_IDS,
                dayIds = DAY2_IDS,
                dayDotIds = DAY2_DOT_IDS
            )

            views.setInt(R.id.timeline_line, "setBackgroundColor", colors.timelineColor)
        } else {
            renderMonthGrid(
                context = context,
                views = views,
                appWidgetId = appWidgetId,
                config = config,
                colors = colors,
                widgetWidthDp = widthDp,
                targetYear = displayYear,
                targetMonth = displayMonth,
                todayYear = todayYear,
                todayMonth = todayMonth,
                todayDay = todayDay,
                selectedDate = selectedDate,
                monthOffset = monthOffset,
                allowDaySelection = true,
                isSecondMonth = false,
                monthTitleId = R.id.month_title,
                dowIds = DOW_IDS,
                weekRow5Id = R.id.week_row_5,
                dayCellIds = DAY_CELL_IDS,
                dayIds = DAY_IDS,
                dayDotIds = DAY_DOT_IDS
            )

            val activeDate = selectedDate ?: SelectedDate(todayYear, todayMonth, todayDay)
            val activeCal = Calendar.getInstance().apply {
                set(activeDate.year, activeDate.month, activeDate.day, 9, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val isViewingToday = (
                activeDate.year == todayYear &&
                    activeDate.month == todayMonth &&
                    activeDate.day == todayDay
                )

            // Always show the selected date header (e.g. "15th December")
            views.setViewVisibility(R.id.selected_date_header, View.VISIBLE)
            views.setTextViewText(
                R.id.selected_date_header,
                formatOrdinalDayMonth(activeDate.year, activeDate.month, activeDate.day, todayYear)
            )
            views.setTextColor(R.id.selected_date_header, colors.primaryText)
            views.setOnClickPendingIntent(
                R.id.selected_date_header,
                createOpenDatePendingIntent(context, appWidgetId * 1000 + 907, activeCal.timeInMillis)
            )

            views.setInt(R.id.timeline_line, "setBackgroundColor", colors.timelineColor)

            val hasPermission = CalendarRepository.hasCalendarPermission(context)
            views.setTextColor(R.id.empty_events_view, colors.secondaryText)
            if (!hasPermission) {
                views.setTextViewText(R.id.empty_events_view, context.getString(R.string.grant_permission_hint))
                views.setOnClickPendingIntent(
                    R.id.empty_events_view,
                    createOpenSettingsPendingIntent(context, appWidgetId, requestCodeOffset = 908)
                )
            } else {
                val emptyText = when {
                    !isViewingToday -> "No events\nTap to add"
                    config.showUpcomingIfEmpty -> context.getString(R.string.no_events_upcoming)
                    else -> "No events\nTap to add"
                }
                views.setTextViewText(R.id.empty_events_view, emptyText)
                views.setOnClickPendingIntent(
                    R.id.empty_events_view,
                    createInsertEventPendingIntent(context, appWidgetId * 1000 + 909, activeCal.timeInMillis)
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val events = if (hasPermission) {
                    CalendarRepository.getEventsForWidget(context, config, selectedDate)
                } else {
                    emptyList()
                }
                val builder = RemoteViews.RemoteCollectionItems.Builder()
                    .setHasStableIds(false)
                    .setViewTypeCount(2)
                for ((index, item) in events.withIndex()) {
                    builder.addItem(
                        index.toLong(),
                        buildEventItemRemoteViews(context, item, colors.primaryText, colors.secondaryText)
                    )
                }
                if (events.isNotEmpty()) {
                    builder.addItem(
                        events.size.toLong(),
                        buildAddEventItemRemoteViews(context, colors.secondaryText, activeCal.timeInMillis)
                    )
                }
                views.setRemoteAdapter(R.id.events_list, builder.build())
                if (!hasPermission || events.isEmpty()) {
                    views.setViewVisibility(R.id.events_list, View.GONE)
                    views.setViewVisibility(R.id.empty_events_view, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.events_list, View.VISIBLE)
                    views.setViewVisibility(R.id.empty_events_view, View.GONE)
                }
            } else {
                val serviceIntent = Intent(context, EventsRemoteViewsService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    data = Uri.parse("monthcalendarwidget://events/$appWidgetId")
                }
                views.setRemoteAdapter(R.id.events_list, serviceIntent)
                views.setEmptyView(R.id.events_list, R.id.empty_events_view)
            }

            val eventClickTemplate = Intent(context, MonthCalendarWidgetProvider::class.java).apply {
                action = MonthCalendarWidgetProvider.ACTION_OPEN_EVENT
            }
            val eventClickPi = PendingIntent.getBroadcast(
                context,
                appWidgetId * 1000 + 910,
                eventClickTemplate,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.events_list, eventClickPi)
        }

        return views
    }

    fun buildEventItemRemoteViews(
        context: Context,
        item: CalendarEventItem,
        primaryText: Int,
        secondaryText: Int
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.item_event)
        views.setTextViewText(R.id.event_title, item.title)
        views.setTextColor(R.id.event_title, primaryText)

        views.setTextViewText(R.id.event_time, item.timeLabel)
        views.setTextColor(R.id.event_time, secondaryText)

        views.setInt(R.id.event_dot, "setColorFilter", item.color)

        val fillInIntent = Intent().apply {
            putExtra(MonthCalendarWidgetProvider.EXTRA_EVENT_ID, item.eventId)
        }
        views.setOnClickFillInIntent(R.id.event_item_root, fillInIntent)
        return views
    }

    fun buildAddEventItemRemoteViews(
        context: Context,
        secondaryText: Int,
        startMillis: Long
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.item_add_event)
        views.setTextViewText(R.id.add_event_label, context.getString(R.string.add_event))
        views.setTextColor(R.id.add_event_label, secondaryText)
        views.setInt(R.id.add_event_icon, "setColorFilter", secondaryText)
        views.setInt(R.id.add_event_icon, "setImageAlpha", 200)

        val fillInIntent = Intent().apply {
            putExtra(MonthCalendarWidgetProvider.EXTRA_IS_ADD_EVENT, true)
            putExtra(MonthCalendarWidgetProvider.EXTRA_START_MILLIS, startMillis)
        }
        views.setOnClickFillInIntent(R.id.add_event_item_root, fillInIntent)
        return views
    }

    private fun renderMonthGrid(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        config: WidgetConfig,
        colors: ThemeColors,
        widgetWidthDp: Int,
        targetYear: Int,
        targetMonth: Int,
        todayYear: Int,
        todayMonth: Int,
        todayDay: Int,
        selectedDate: SelectedDate?,
        monthOffset: Int,
        allowDaySelection: Boolean,
        isSecondMonth: Boolean,
        monthTitleId: Int,
        dowIds: IntArray,
        weekRow5Id: Int,
        dayCellIds: IntArray,
        dayIds: IntArray,
        dayDotIds: IntArray
    ) {
        val safeDaySizeDp = computeSafeDayNumberSizeDp(
            requestedSp = config.dayNumberSizeSp,
            widgetWidthDp = widgetWidthDp,
            layoutMode = config.layoutMode,
            fontScale = context.resources.configuration.fontScale
        )
        val monthName = formatMonthHeader(targetYear, targetMonth, todayYear)
        views.setTextViewText(monthTitleId, monthName)
        views.setTextColor(monthTitleId, colors.primaryText)
        views.setTextViewTextSize(monthTitleId, TypedValue.COMPLEX_UNIT_DIP, 13.5f)

        if (monthOffset != 0) {
            views.setOnClickPendingIntent(
                monthTitleId,
                createActionBroadcastPendingIntent(
                    context = context,
                    appWidgetId = appWidgetId,
                    action = MonthCalendarWidgetProvider.ACTION_RESET_TODAY,
                    uriTag = if (isSecondMonth) "reset2" else "reset",
                    requestCode = appWidgetId * 1000 + (if (isSecondMonth) 904 else 903)
                )
            )
        } else {
            views.setOnClickPendingIntent(
                monthTitleId,
                createOpenDatePendingIntent(
                    context,
                    appWidgetId * 1000 + (if (isSecondMonth) 906 else 905),
                    System.currentTimeMillis()
                )
            )
        }

        val dowLabels = if (config.weekStartsMonday) {
            arrayOf("M", "T", "W", "T", "F", "S", "S")
        } else {
            arrayOf("S", "M", "T", "W", "T", "F", "S")
        }
        val sundayCol = if (config.weekStartsMonday) 6 else 0
        val saturdayCol = if (config.weekStartsMonday) 5 else 6
        val dowSizeDp = (safeDaySizeDp * 0.88f).coerceIn(7.5f, 13.5f)

        for (col in 0..6) {
            views.setTextViewText(dowIds[col], dowLabels[col])
            views.setTextViewTextSize(dowIds[col], TypedValue.COMPLEX_UNIT_DIP, dowSizeDp)
            val color = when {
                col == sundayCol && config.redSunday -> colors.sundayRed
                col == saturdayCol && config.blueSaturday -> colors.saturdayBlue
                else -> colors.primaryText
            }
            views.setTextColor(dowIds[col], color)
        }

        val monthCal = Calendar.getInstance().apply {
            set(targetYear, targetMonth, 1, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val firstDow = monthCal.get(Calendar.DAY_OF_WEEK)
        val startOffset = if (config.weekStartsMonday) {
            (firstDow + 5) % 7
        } else {
            firstDow - 1
        }
        val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalCellsNeeded = startOffset + daysInMonth

        views.setViewVisibility(
            weekRow5Id,
            if (totalCellsNeeded > 35) View.VISIBLE else View.GONE
        )

        val eventDays = if (config.showEventDots) {
            CalendarRepository.getEventDaysForMonth(context, config, targetYear, targetMonth)
        } else {
            emptyMap()
        }
        val isCurrentRealMonth = (targetYear == todayYear && targetMonth == todayMonth)

        for (i in 0 until 42) {
            val cellId = dayCellIds[i]
            val dayId = dayIds[i]
            val dotId = dayDotIds[i]
            val dayNum = i - startOffset + 1
            val col = i % 7
            val isSunday = col == sundayCol
            val isSaturday = col == saturdayCol

            views.setTextViewTextSize(dayId, TypedValue.COMPLEX_UNIT_DIP, safeDaySizeDp)

            if (dayNum in 1..daysInMonth) {
                if (allowDaySelection) {
                    views.setOnClickPendingIntent(
                        cellId,
                        createSelectDayPendingIntent(context, appWidgetId, targetYear, targetMonth, dayNum)
                    )
                } else {
                    val dayTime = Calendar.getInstance().apply {
                        set(targetYear, targetMonth, dayNum, 9, 0, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    views.setOnClickPendingIntent(
                        cellId,
                        createOpenDatePendingIntent(
                            context,
                            appWidgetId * 1000 + (if (isSecondMonth) 300 else 200) + dayNum,
                            dayTime
                        )
                    )
                }

                val boldDay = SpannableString(dayNum.toString()).apply {
                    setSpan(StyleSpan(Typeface.BOLD), 0, length, 0)
                }
                views.setTextViewText(dayId, boldDay)

                val isTodayCell = isCurrentRealMonth && dayNum == todayDay
                val isSelectedCell = allowDaySelection &&
                    selectedDate != null &&
                    selectedDate.year == targetYear &&
                    selectedDate.month == targetMonth &&
                    selectedDate.day == dayNum &&
                    !isTodayCell

                when {
                    isTodayCell -> {
                        when {
                            isSunday && config.redSunday -> {
                                views.setInt(dayId, "setBackgroundResource", R.drawable.bg_today_red)
                                views.setTextColor(dayId, 0xFFFFFFFF.toInt())
                            }
                            isSaturday && config.blueSaturday -> {
                                views.setInt(dayId, "setBackgroundResource", R.drawable.bg_today_blue)
                                views.setTextColor(dayId, 0xFFFFFFFF.toInt())
                            }
                            else -> {
                                views.setInt(
                                    dayId,
                                    "setBackgroundResource",
                                    if (colors.isDark) R.drawable.bg_today_dark else R.drawable.bg_today_light
                                )
                                views.setTextColor(dayId, colors.todayTextColor)
                            }
                        }
                    }
                    isSelectedCell -> {
                        views.setInt(
                            dayId,
                            "setBackgroundResource",
                            if (colors.isDark) R.drawable.bg_selected_dark else R.drawable.bg_selected_light
                        )
                        val color = when {
                            isSunday && config.redSunday -> colors.sundayRed
                            isSaturday && config.blueSaturday -> colors.saturdayBlue
                            else -> colors.primaryText
                        }
                        views.setTextColor(dayId, color)
                    }
                    else -> {
                        views.setInt(dayId, "setBackgroundResource", 0)
                        val color = when {
                            isSunday && config.redSunday -> colors.sundayRed
                            isSaturday && config.blueSaturday -> colors.saturdayBlue
                            else -> colors.primaryText
                        }
                        views.setTextColor(dayId, color)
                    }
                }

                if (!config.showEventDots) {
                    views.setViewVisibility(dotId, View.GONE)
                } else {
                    val dotColor = eventDays[dayNum]
                    if (dotColor != null) {
                        views.setViewVisibility(dotId, View.VISIBLE)
                        views.setInt(dotId, "setColorFilter", dotColor)
                    } else {
                        views.setViewVisibility(dotId, View.INVISIBLE)
                    }
                }
            } else {
                views.setTextViewText(dayId, "")
                views.setInt(dayId, "setBackgroundResource", 0)
                views.setViewVisibility(
                    dotId,
                    if (config.showEventDots) View.INVISIBLE else View.GONE
                )
            }
        }
    }

    private fun createSelectDayPendingIntent(
        context: Context,
        appWidgetId: Int,
        year: Int,
        month: Int,
        dayNum: Int
    ): PendingIntent {
        val intent = Intent(context, MonthCalendarWidgetProvider::class.java).apply {
            action = MonthCalendarWidgetProvider.ACTION_SELECT_DAY
            data = Uri.parse("monthcalendarwidget://select/$appWidgetId/$year/$month/$dayNum")
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(MonthCalendarWidgetProvider.EXTRA_YEAR, year)
            putExtra(MonthCalendarWidgetProvider.EXTRA_MONTH, month)
            putExtra(MonthCalendarWidgetProvider.EXTRA_DAY_NUM, dayNum)
        }
        return PendingIntent.getBroadcast(
            context,
            appWidgetId * 1000 + 100 + dayNum,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createActionBroadcastPendingIntent(
        context: Context,
        appWidgetId: Int,
        action: String,
        uriTag: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MonthCalendarWidgetProvider::class.java).apply {
            this.action = action
            data = Uri.parse("monthcalendarwidget://$uriTag/$appWidgetId")
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createOpenSettingsPendingIntent(
        context: Context,
        appWidgetId: Int,
        requestCodeOffset: Int = 900
    ): PendingIntent {
        val intent = Intent(context, WidgetConfigActivity::class.java).apply {
            data = Uri.parse("monthcalendarwidget://settings/$appWidgetId")
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            appWidgetId * 1000 + requestCodeOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createRoundedBgBitmap(
        widthDp: Int,
        heightDp: Int,
        density: Float,
        bgColor: Int,
        alpha255: Int,
        cornerRadiusDp: Int
    ): Bitmap {
        val clampedW = widthDp.coerceIn(180, 520).toFloat()
        val clampedH = heightDp.coerceIn(100, 420).toFloat()
        val targetScale = density.coerceIn(2.0f, 3.0f)
        // Cap at ~260k pixels (~1.0 MB ARGB_8888) for crisp corners with zero RemoteViews Binder risk
        val maxPixels = 260_000f
        val scale = minOf(targetScale, kotlin.math.sqrt(maxPixels / (clampedW * clampedH)))
        val w = (clampedW * scale).toInt().coerceAtLeast(1)
        val h = (clampedH * scale).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            color = Color.argb(alpha255, Color.red(bgColor), Color.green(bgColor), Color.blue(bgColor))
            style = Paint.Style.FILL
            isFilterBitmap = true
        }
        val maxR = minOf(w, h) / 2f
        val r = (cornerRadiusDp.coerceIn(0, 36) * scale).coerceAtMost(maxR)
        canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, paint)
        return bmp
    }

    private fun createOpenDatePendingIntent(context: Context, requestCode: Int, timeMillis: Long): PendingIntent {
        val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
        ContentUris.appendId(builder, timeMillis)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = builder.build()
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createInsertEventPendingIntent(context: Context, requestCode: Int, startMillis: Long): PendingIntent {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 60L * 60L * 1000L)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
