package com.trnqlo85.monthcalendar.widget

import android.content.Context
import android.content.res.Configuration
import java.util.Calendar

data class SelectedDate(
    val year: Int,
    val month: Int,
    val day: Int
)

data class WidgetConfig(
    val themeMode: Int = WidgetPrefs.THEME_DARK,
    val transparencyPercent: Int = 25,
    val dayNumberSizeSp: Float = WidgetPrefs.DEFAULT_DAY_NUMBER_SIZE_SP,
    val redSunday: Boolean = true,
    val blueSaturday: Boolean = false,
    val cornerRadiusDp: Int = WidgetPrefs.DEFAULT_CORNER_RADIUS_DP,
    val weekStartsMonday: Boolean = false,
    val showUpcomingIfEmpty: Boolean = false,
    val showEventDots: Boolean = true,
    val layoutMode: Int = WidgetPrefs.LAYOUT_CALENDAR_LEFT,
    val selectedCalendarIds: Set<Long>? = null
) {
    /** Opacity percent for UI slider: 0 = fully transparent (left), 100 = fully solid (right). */
    val opacityPercent: Int
        get() = (100 - transparencyPercent).coerceIn(0, 100)

    fun isDarkTheme(context: Context): Boolean {
        return when (themeMode) {
            WidgetPrefs.THEME_DARK -> true
            WidgetPrefs.THEME_LIGHT -> false
            else -> {
                val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                uiMode == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    fun backgroundAlpha255(): Int {
        return (opacityPercent * 255) / 100
    }
}

object WidgetPrefs {
    private const val PREFS_NAME = "month_calendar_widget_prefs"

    const val THEME_DARK = 0
    const val THEME_LIGHT = 1
    const val THEME_SYSTEM = 2

    const val LAYOUT_CALENDAR_LEFT = 0
    const val LAYOUT_EVENTS_LEFT = 1
    const val LAYOUT_DUAL_MONTH = 2

    const val DEFAULT_WIDGET_ID = -1
    const val DEFAULT_DAY_NUMBER_SIZE_SP = 10.0f
    const val MIN_DAY_NUMBER_SIZE_SP = 8.0f
    const val MAX_DAY_NUMBER_SIZE_SP = 14.5f
    const val DEFAULT_CORNER_RADIUS_DP = 22

    const val SYNC_INTERVAL_OFF = 0
    const val SYNC_INTERVAL_15_MIN = 15
    const val SYNC_INTERVAL_30_MIN = 30
    const val SYNC_INTERVAL_60_MIN = 60
    const val SYNC_INTERVAL_180_MIN = 180
    const val SYNC_INTERVAL_24_H = 1440
    const val DEFAULT_SYNC_INTERVAL_MINUTES = SYNC_INTERVAL_15_MIN

    private val VALID_SYNC_INTERVALS = setOf(
        SYNC_INTERVAL_OFF,
        SYNC_INTERVAL_15_MIN,
        SYNC_INTERVAL_30_MIN,
        SYNC_INTERVAL_60_MIN,
        SYNC_INTERVAL_180_MIN,
        SYNC_INTERVAL_24_H
    )
    private const val KEY_SYNC_INTERVAL_MINUTES = "global_sync_interval_minutes"
    private const val KEY_LAST_SYNC_MILLIS = "global_last_sync_millis"
    private const val KEY_ONBOARDING_COMPLETE = "global_onboarding_complete"

    private fun key(widgetId: Int, suffix: String) = "w_${widgetId}_$suffix"

    private fun todayYmdKey(): Int {
        val now = Calendar.getInstance()
        return now.get(Calendar.YEAR) * 10000 +
            now.get(Calendar.MONTH) * 100 +
            now.get(Calendar.DAY_OF_MONTH)
    }

    fun hasWidgetConfig(context: Context, widgetId: Int): Boolean {
        if (widgetId == DEFAULT_WIDGET_ID) return false
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.contains(key(widgetId, "theme"))
    }

    fun load(context: Context, widgetId: Int): WidgetConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val effectiveId = if (widgetId != DEFAULT_WIDGET_ID && prefs.contains(key(widgetId, "theme"))) {
            widgetId
        } else {
            DEFAULT_WIDGET_ID
        }

        val hasCalFilter = prefs.getBoolean(key(effectiveId, "has_cal_filter"), false)
        val calIds = if (hasCalFilter) {
            prefs.getStringSet(key(effectiveId, "cal_ids"), emptySet())
                ?.mapNotNull { it.toLongOrNull() }
                ?.toSet() ?: emptySet()
        } else {
            null
        }

        return WidgetConfig(
            themeMode = prefs.getInt(key(effectiveId, "theme"), THEME_DARK),
            transparencyPercent = prefs.getInt(key(effectiveId, "transparency"), 25),
            dayNumberSizeSp = prefs.getFloat(key(effectiveId, "day_size"), DEFAULT_DAY_NUMBER_SIZE_SP)
                .coerceIn(MIN_DAY_NUMBER_SIZE_SP, MAX_DAY_NUMBER_SIZE_SP),
            redSunday = prefs.getBoolean(key(effectiveId, "red_sunday"), true),
            blueSaturday = prefs.getBoolean(key(effectiveId, "blue_saturday"), false),
            cornerRadiusDp = prefs.getInt(key(effectiveId, "corner_radius"), DEFAULT_CORNER_RADIUS_DP),
            weekStartsMonday = prefs.getBoolean(key(effectiveId, "week_monday"), false),
            showUpcomingIfEmpty = prefs.getBoolean(key(effectiveId, "upcoming_empty"), false),
            showEventDots = prefs.getBoolean(key(effectiveId, "show_event_dots"), true),
            layoutMode = prefs.getInt(key(effectiveId, "layout_mode"), LAYOUT_CALENDAR_LEFT)
                .coerceIn(LAYOUT_CALENDAR_LEFT, LAYOUT_DUAL_MONTH),
            selectedCalendarIds = calIds
        )
    }

    fun save(context: Context, widgetId: Int, config: WidgetConfig) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putInt(key(widgetId, "theme"), config.themeMode)
            putInt(key(widgetId, "transparency"), config.transparencyPercent.coerceIn(0, 100))
            putFloat(
                key(widgetId, "day_size"),
                config.dayNumberSizeSp.coerceIn(MIN_DAY_NUMBER_SIZE_SP, MAX_DAY_NUMBER_SIZE_SP)
            )
            putBoolean(key(widgetId, "red_sunday"), config.redSunday)
            putBoolean(key(widgetId, "blue_saturday"), config.blueSaturday)
            putInt(key(widgetId, "corner_radius"), config.cornerRadiusDp.coerceIn(0, 36))
            putBoolean(key(widgetId, "week_monday"), config.weekStartsMonday)
            putBoolean(key(widgetId, "upcoming_empty"), config.showUpcomingIfEmpty)
            putBoolean(key(widgetId, "show_event_dots"), config.showEventDots)
            putInt(key(widgetId, "layout_mode"), config.layoutMode.coerceIn(LAYOUT_CALENDAR_LEFT, LAYOUT_DUAL_MONTH))
            if (config.selectedCalendarIds == null) {
                putBoolean(key(widgetId, "has_cal_filter"), false)
                remove(key(widgetId, "cal_ids"))
            } else {
                putBoolean(key(widgetId, "has_cal_filter"), true)
                putStringSet(
                    key(widgetId, "cal_ids"),
                    config.selectedCalendarIds.map { it.toString() }.toSet()
                )
            }
            commit()
        }
    }

    fun delete(context: Context, widgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            remove(key(widgetId, "theme"))
            remove(key(widgetId, "transparency"))
            remove(key(widgetId, "day_size"))
            remove(key(widgetId, "red_sunday"))
            remove(key(widgetId, "blue_saturday"))
            remove(key(widgetId, "corner_radius"))
            remove(key(widgetId, "week_monday"))
            remove(key(widgetId, "upcoming_empty"))
            remove(key(widgetId, "show_event_dots"))
            remove(key(widgetId, "layout_mode"))
            remove(key(widgetId, "has_cal_filter"))
            remove(key(widgetId, "cal_ids"))
            remove(key(widgetId, "sel_year"))
            remove(key(widgetId, "sel_month"))
            remove(key(widgetId, "sel_day"))
            remove(key(widgetId, "sel_for_ymd"))
            remove(key(widgetId, "month_offset"))
            remove(key(widgetId, "month_offset_for_ymd"))
            commit()
        }
    }

    /** Returns the selected date for this widget, or null if viewing Today. */
    fun getSelectedDate(context: Context, widgetId: Int): SelectedDate? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val y = prefs.getInt(key(widgetId, "sel_year"), -1)
        val m = prefs.getInt(key(widgetId, "sel_month"), -1)
        val d = prefs.getInt(key(widgetId, "sel_day"), -1)
        val forYmd = prefs.getInt(key(widgetId, "sel_for_ymd"), -1)
        if (forYmd != -1 && forYmd != todayYmdKey()) {
            return null
        }
        return if (y >= 1970 && m in 0..11 && d in 1..31) SelectedDate(y, m, d) else null
    }

    fun setSelectedDate(context: Context, widgetId: Int, date: SelectedDate?) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val todayYmd = todayYmdKey()
        prefs.edit().apply {
            if (date == null) {
                remove(key(widgetId, "sel_year"))
                remove(key(widgetId, "sel_month"))
                remove(key(widgetId, "sel_day"))
                remove(key(widgetId, "sel_for_ymd"))
            } else {
                putInt(key(widgetId, "sel_year"), date.year)
                putInt(key(widgetId, "sel_month"), date.month)
                putInt(key(widgetId, "sel_day"), date.day)
                putInt(key(widgetId, "sel_for_ymd"), todayYmd)
            }
            commit()
        }
    }

    /** Returns the displayed month offset from current month (0 = current month). */
    fun getMonthOffset(context: Context, widgetId: Int): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val forYmd = prefs.getInt(key(widgetId, "month_offset_for_ymd"), -1)
        if (forYmd != -1 && forYmd != todayYmdKey()) {
            return 0
        }
        return prefs.getInt(key(widgetId, "month_offset"), 0)
    }

    fun setMonthOffset(context: Context, widgetId: Int, offset: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val todayYmd = todayYmdKey()
        prefs.edit().apply {
            if (offset == 0) {
                remove(key(widgetId, "month_offset"))
                remove(key(widgetId, "month_offset_for_ymd"))
            } else {
                putInt(key(widgetId, "month_offset"), offset)
                putInt(key(widgetId, "month_offset_for_ymd"), todayYmd)
            }
            commit()
        }
    }

    fun getSyncIntervalMinutes(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val value = prefs.getInt(KEY_SYNC_INTERVAL_MINUTES, DEFAULT_SYNC_INTERVAL_MINUTES)
        return if (value in VALID_SYNC_INTERVALS) value else DEFAULT_SYNC_INTERVAL_MINUTES
    }

    fun setSyncIntervalMinutes(context: Context, minutes: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val sanitized = if (minutes in VALID_SYNC_INTERVALS) minutes else DEFAULT_SYNC_INTERVAL_MINUTES
        prefs.edit().putInt(KEY_SYNC_INTERVAL_MINUTES, sanitized).commit()
    }

    fun getLastSyncMillis(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_LAST_SYNC_MILLIS, 0L)
    }

    fun setLastSyncMillis(context: Context, millis: Long = System.currentTimeMillis()) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_SYNC_MILLIS, millis).apply()
    }

    fun isOnboardingComplete(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ONBOARDING_COMPLETE, false)
    }

    fun setOnboardingComplete(context: Context, complete: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETE, complete).commit()
    }
}
