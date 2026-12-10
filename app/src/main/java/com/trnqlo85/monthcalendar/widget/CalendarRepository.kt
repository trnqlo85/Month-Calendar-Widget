package com.trnqlo85.monthcalendar.widget

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.graphics.Color
import android.provider.CalendarContract
import android.text.format.DateFormat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class CalendarAccountInfo(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val color: Int,
    val isVisible: Boolean
)

data class CalendarEventItem(
    val eventId: Long,
    val title: String,
    val timeLabel: String,
    val color: Int,
    val isAllDay: Boolean,
    val startMillis: Long
)

object CalendarRepository {

    private const val DEFAULT_EVENT_COLOR = 0xFF4E8DF5.toInt()

    private val INSTANCE_PROJECTION = arrayOf(
        CalendarContract.Instances.EVENT_ID,
        CalendarContract.Instances.CALENDAR_ID,
        CalendarContract.Instances.TITLE,
        CalendarContract.Instances.BEGIN,
        CalendarContract.Instances.END,
        CalendarContract.Instances.ALL_DAY,
        CalendarContract.Instances.DISPLAY_COLOR,
        CalendarContract.Instances.CALENDAR_COLOR,
        CalendarContract.Instances.VISIBLE,
        CalendarContract.Instances.STATUS
    )

    fun hasCalendarPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun getCalendars(context: Context): List<CalendarAccountInfo> {
        if (!hasCalendarPermission(context)) return emptyList()

        val result = mutableListOf<CalendarAccountInfo>()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.VISIBLE
        )

        try {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                "${CalendarContract.Calendars.ACCOUNT_NAME} ASC, ${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CalendarContract.Calendars._ID)
                val nameIdx = cursor.getColumnIndex(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val accIdx = cursor.getColumnIndex(CalendarContract.Calendars.ACCOUNT_NAME)
                val colorIdx = cursor.getColumnIndex(CalendarContract.Calendars.CALENDAR_COLOR)
                val visIdx = cursor.getColumnIndex(CalendarContract.Calendars.VISIBLE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIdx)
                    val displayName = cursor.getString(nameIdx).orEmpty().ifBlank { "Calendar" }
                    val accountName = cursor.getString(accIdx).orEmpty()
                    val color = if (colorIdx >= 0 && !cursor.isNull(colorIdx)) {
                        ensureOpaqueColor(cursor.getInt(colorIdx))
                    } else {
                        DEFAULT_EVENT_COLOR
                    }
                    val visible = visIdx < 0 || cursor.getInt(visIdx) != 0
                    result.add(CalendarAccountInfo(id, displayName, accountName, color, visible))
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }

        return result
    }

    fun formatSelectedCalendarsSummary(context: Context, selectedIds: Set<Long>?): String {
        val calendars = getCalendars(context)
        if (calendars.isEmpty()) {
            return "No synced calendars found. Ensure Google Calendar is signed in."
        }
        val included = if (selectedIds == null) {
            calendars.filter { it.isVisible }
        } else {
            calendars.filter { selectedIds.contains(it.id) }
        }
        val accounts = included.mapNotNull { it.accountName.takeIf { acc -> acc.isNotBlank() } }.distinct()
        val accountLabel = when {
            accounts.isEmpty() -> ""
            accounts.size == 1 -> accounts[0]
            else -> "${accounts.size} accounts"
        }
        val countLabel = when {
            selectedIds == null -> "All synced (${included.size} visible)"
            selectedIds.isEmpty() -> "No calendars selected"
            else -> "${included.size} of ${calendars.size} calendars"
        }
        return if (accountLabel.isNotEmpty()) "$accountLabel • $countLabel" else countLabel
    }

    fun getEventsForWidget(
        context: Context,
        config: WidgetConfig,
        selectedDate: SelectedDate? = null
    ): List<CalendarEventItem> {
        if (!hasCalendarPermission(context)) return emptyList()

        val now = Calendar.getInstance()
        val nowYear = now.get(Calendar.YEAR)
        val nowMonth = now.get(Calendar.MONTH)
        val nowDay = now.get(Calendar.DAY_OF_MONTH)

        val targetYear = selectedDate?.year ?: nowYear
        val targetMonth = selectedDate?.month ?: nowMonth
        val targetDay = selectedDate?.day ?: nowDay
        val isViewingToday = (targetYear == nowYear && targetMonth == nowMonth && targetDay == nowDay)

        val dayEvents = queryEventsForDay(context, config.selectedCalendarIds, targetYear, targetMonth, targetDay)
        if (dayEvents.isNotEmpty() || !isViewingToday || !config.showUpcomingIfEmpty) {
            return dayEvents
        }
        return queryUpcomingEvents(context, config.selectedCalendarIds, daysAhead = 7)
    }

    /**
     * Returns a map of dayOfMonth (1..daysInMonth) -> first matching event color
     * for every day in (year, month) that has at least one event.
     */
    fun getEventDaysForMonth(
        context: Context,
        config: WidgetConfig,
        year: Int,
        month: Int
    ): Map<Int, Int> {
        if (!hasCalendarPermission(context)) return emptyMap()

        val monthCal = Calendar.getInstance().apply {
            set(year, month, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val localStarts = LongArray(daysInMonth + 1)
        val localEnds = LongArray(daysInMonth + 1)
        val utcStarts = LongArray(daysInMonth + 1)
        val localCal = Calendar.getInstance()
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))

        for (d in 1..daysInMonth) {
            localCal.set(year, month, d, 0, 0, 0)
            localCal.set(Calendar.MILLISECOND, 0)
            localStarts[d] = localCal.timeInMillis

            localCal.set(year, month, d, 23, 59, 59)
            localCal.set(Calendar.MILLISECOND, 999)
            localEnds[d] = localCal.timeInMillis

            utcCal.set(year, month, d, 0, 0, 0)
            utcCal.set(Calendar.MILLISECOND, 0)
            utcStarts[d] = utcCal.timeInMillis
        }

        val queryStart = localStarts[1] - 24L * 60L * 60L * 1000L
        val queryEnd = localEnds[daysInMonth] + 24L * 60L * 60L * 1000L

        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, queryStart)
        ContentUris.appendId(uriBuilder, queryEnd)

        val dayColors = mutableMapOf<Int, Int>()
        try {
            context.contentResolver.query(
                uriBuilder.build(),
                INSTANCE_PROJECTION,
                null,
                null,
                "${CalendarContract.Instances.ALL_DAY} DESC, ${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val calIdIdx = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_ID)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val displayColorIdx = cursor.getColumnIndex(CalendarContract.Instances.DISPLAY_COLOR)
                val calColorIdx = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_COLOR)
                val visibleIdx = cursor.getColumnIndex(CalendarContract.Instances.VISIBLE)
                val statusIdx = cursor.getColumnIndex(CalendarContract.Instances.STATUS)

                while (cursor.moveToNext()) {
                    if (!shouldIncludeInstance(cursor, config.selectedCalendarIds, calIdIdx, visibleIdx, statusIdx)) {
                        continue
                    }

                    val isAllDay = cursor.getInt(allDayIdx) != 0
                    val begin = cursor.getLong(beginIdx)
                    val end = cursor.getLong(endIdx)
                    val color = extractInstanceColor(cursor, displayColorIdx, calColorIdx)

                    for (d in 1..daysInMonth) {
                        val matchesDay = if (isAllDay) {
                            utcStarts[d] >= begin && utcStarts[d] < end
                        } else {
                            end > localStarts[d] && begin <= localEnds[d]
                        }
                        if (matchesDay) {
                            dayColors.putIfAbsent(d, color)
                        }
                    }
                }
            }
        } catch (_: SecurityException) {
            return emptyMap()
        } catch (_: Exception) {
            return emptyMap()
        }

        return dayColors
    }

    private fun queryEventsForDay(
        context: Context,
        selectedCalendarIds: Set<Long>?,
        year: Int,
        month: Int,
        day: Int
    ): List<CalendarEventItem> {
        val localStart = Calendar.getInstance().apply {
            set(year, month, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val localEnd = Calendar.getInstance().apply {
            set(year, month, day, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        // UTC midnight for accurate all-day event matching (Android stores all-day in UTC)
        val utcStartOfTargetDay = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year, month, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val queryStart = localStart - 24L * 60L * 60L * 1000L
        val queryEnd = localEnd + 24L * 60L * 60L * 1000L

        val timeFmt = if (DateFormat.is24HourFormat(context)) {
            SimpleDateFormat("HH:mm", Locale.getDefault())
        } else {
            SimpleDateFormat("h:mm a", Locale.getDefault())
        }

        val items = mutableListOf<CalendarEventItem>()
        val seenKeys = mutableSetOf<String>()

        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, queryStart)
        ContentUris.appendId(uriBuilder, queryEnd)

        try {
            context.contentResolver.query(
                uriBuilder.build(),
                INSTANCE_PROJECTION,
                null,
                null,
                "${CalendarContract.Instances.ALL_DAY} DESC, ${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val eventIdIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val calIdIdx = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_ID)
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val displayColorIdx = cursor.getColumnIndex(CalendarContract.Instances.DISPLAY_COLOR)
                val calColorIdx = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_COLOR)
                val visibleIdx = cursor.getColumnIndex(CalendarContract.Instances.VISIBLE)
                val statusIdx = cursor.getColumnIndex(CalendarContract.Instances.STATUS)

                while (cursor.moveToNext()) {
                    if (!shouldIncludeInstance(cursor, selectedCalendarIds, calIdIdx, visibleIdx, statusIdx)) {
                        continue
                    }

                    val isAllDay = cursor.getInt(allDayIdx) != 0
                    val begin = cursor.getLong(beginIdx)
                    val end = cursor.getLong(endIdx)

                    val matchesDay = if (isAllDay) {
                        utcStartOfTargetDay >= begin && utcStartOfTargetDay < end
                    } else {
                        end > localStart && begin <= localEnd
                    }
                    if (!matchesDay) continue

                    val eventId = cursor.getLong(eventIdIdx)
                    val title = cursor.getString(titleIdx).orEmpty().ifBlank { "(No title)" }
                    val dedupKey = "${eventId}_${begin}"
                    if (!seenKeys.add(dedupKey)) continue

                    val color = extractInstanceColor(cursor, displayColorIdx, calColorIdx)

                    val timeLabel = if (isAllDay) {
                        context.getString(R.string.all_day)
                    } else {
                        val startStr = timeFmt.format(Date(begin))
                        val endStr = timeFmt.format(Date(end))
                        if (end > begin) "$startStr - $endStr" else startStr
                    }

                    items.add(
                        CalendarEventItem(
                            eventId = eventId,
                            title = title,
                            timeLabel = timeLabel,
                            color = color,
                            isAllDay = isAllDay,
                            startMillis = if (isAllDay) 0L else begin
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }

        return items.sortedWith(compareByDescending<CalendarEventItem> { it.isAllDay }.thenBy { it.startMillis })
    }

    private fun queryUpcomingEvents(
        context: Context,
        selectedCalendarIds: Set<Long>?,
        daysAhead: Int
    ): List<CalendarEventItem> {
        val now = Calendar.getInstance()
        val startMillis = Calendar.getInstance().apply {
            set(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, 1)
        }.timeInMillis

        val endMillis = startMillis + daysAhead * 24L * 60L * 60L * 1000L

        val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        val utcDateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val timeFmt = if (DateFormat.is24HourFormat(context)) {
            SimpleDateFormat("HH:mm", Locale.getDefault())
        } else {
            SimpleDateFormat("h:mm a", Locale.getDefault())
        }

        val items = mutableListOf<CalendarEventItem>()
        val seenKeys = mutableSetOf<String>()

        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, startMillis)
        ContentUris.appendId(uriBuilder, endMillis)

        try {
            context.contentResolver.query(
                uriBuilder.build(),
                INSTANCE_PROJECTION,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val eventIdIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val calIdIdx = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_ID)
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val displayColorIdx = cursor.getColumnIndex(CalendarContract.Instances.DISPLAY_COLOR)
                val calColorIdx = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_COLOR)
                val visibleIdx = cursor.getColumnIndex(CalendarContract.Instances.VISIBLE)
                val statusIdx = cursor.getColumnIndex(CalendarContract.Instances.STATUS)

                while (cursor.moveToNext() && items.size < 10) {
                    if (!shouldIncludeInstance(cursor, selectedCalendarIds, calIdIdx, visibleIdx, statusIdx)) {
                        continue
                    }

                    val eventId = cursor.getLong(eventIdIdx)
                    val begin = cursor.getLong(beginIdx)
                    val dedupKey = "${eventId}_${begin}"
                    if (!seenKeys.add(dedupKey)) continue

                    val isAllDay = cursor.getInt(allDayIdx) != 0
                    val title = cursor.getString(titleIdx).orEmpty().ifBlank { "(No title)" }
                    val color = extractInstanceColor(cursor, displayColorIdx, calColorIdx)

                    val dateLabel = if (isAllDay) {
                        "${utcDateFmt.format(Date(begin))} • ${context.getString(R.string.all_day)}"
                    } else {
                        "${dateFmt.format(Date(begin))} • ${timeFmt.format(Date(begin))}"
                    }

                    items.add(
                        CalendarEventItem(
                            eventId = eventId,
                            title = title,
                            timeLabel = dateLabel,
                            color = color,
                            isAllDay = isAllDay,
                            startMillis = begin
                        )
                    )
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }

        return items
    }

    private fun shouldIncludeInstance(
        cursor: Cursor,
        selectedCalendarIds: Set<Long>?,
        calIdIdx: Int,
        visibleIdx: Int,
        statusIdx: Int
    ): Boolean {
        val calId = cursor.getLong(calIdIdx)
        if (selectedCalendarIds != null) {
            if (!selectedCalendarIds.contains(calId)) return false
        } else if (visibleIdx >= 0 && cursor.getInt(visibleIdx) == 0) {
            return false
        }
        if (statusIdx >= 0 && cursor.getInt(statusIdx) == CalendarContract.Events.STATUS_CANCELED) {
            return false
        }
        return true
    }

    private fun extractInstanceColor(cursor: Cursor, displayColorIdx: Int, calColorIdx: Int): Int {
        val rawColor = when {
            displayColorIdx >= 0 && !cursor.isNull(displayColorIdx) -> cursor.getInt(displayColorIdx)
            calColorIdx >= 0 && !cursor.isNull(calColorIdx) -> cursor.getInt(calColorIdx)
            else -> DEFAULT_EVENT_COLOR
        }
        return ensureOpaqueColor(rawColor)
    }

    private fun ensureOpaqueColor(color: Int): Int {
        return if (color == 0) DEFAULT_EVENT_COLOR else (color or Color.BLACK)
    }
}
