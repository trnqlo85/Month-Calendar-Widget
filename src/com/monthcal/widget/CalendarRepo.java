package com.monthcal.widget;

import android.Manifest;
import android.content.ContentUris;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reads events from Android's calendar provider. Google Calendar syncs your
 * Google account into this provider, so everything here stays in sync with
 * calendar.google.com automatically.
 */
final class CalendarRepo {
    private CalendarRepo() {}

    static final class Event {
        long id, begin, end;
        String title;
        boolean allDay;
        int color;
        int startDay, endDay; // Julian days, already in local time
    }

    static final class Cal {
        long id;
        String name, account, accountType;
        int color;
    }

    static boolean hasPermission(Context c) {
        return c.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }

    private static final String[] EVENT_PROJ = {
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.START_DAY,
            CalendarContract.Instances.END_DAY,
    };

    private static String hiddenClause(Set<String> hidden) {
        StringBuilder sb = new StringBuilder();
        for (String h : hidden) {
            try {
                long id = Long.parseLong(h);
                if (sb.length() > 0) sb.append(',');
                sb.append(id);
            } catch (NumberFormatException ignored) {
            }
        }
        return sb.length() == 0 ? null : CalendarContract.Instances.CALENDAR_ID + " NOT IN (" + sb + ")";
    }

    private static String and(String a, String b) {
        if (a == null) return b;
        if (b == null) return a;
        return "(" + a + ") AND (" + b + ")";
    }

    private static final String BASE_FILTER =
            CalendarContract.Instances.VISIBLE + "=1 AND ("
                    + CalendarContract.Instances.SELF_ATTENDEE_STATUS + " IS NULL OR "
                    + CalendarContract.Instances.SELF_ATTENDEE_STATUS + "!="
                    + CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED + ")";

    private static Cursor queryInstances(Context c, int startJulian, int endJulian, String[] proj,
                                         Set<String> hidden, String sort) {
        Uri.Builder b = CalendarContract.Instances.CONTENT_BY_DAY_URI.buildUpon();
        ContentUris.appendId(b, startJulian);
        ContentUris.appendId(b, endJulian);
        Uri uri = b.build();
        String hiddenSel = hiddenClause(hidden);
        try {
            return c.getContentResolver().query(uri, proj, and(BASE_FILTER, hiddenSel), null, sort);
        } catch (Exception e) {
            // Some OEM providers reject the extra columns; fall back to the bare query.
            try {
                return c.getContentResolver().query(uri, proj, hiddenSel, null, sort);
            } catch (Exception e2) {
                return null;
            }
        }
    }

    /** Events overlapping the given local day, all-day first, then by start time. */
    static List<Event> eventsForDay(Context c, int epochDay, Set<String> hidden) {
        List<Event> list = new ArrayList<Event>();
        if (!hasPermission(c)) return list;
        int j = DateUtil.julian(epochDay);
        Cursor cur = queryInstances(c, j, j, EVENT_PROJ, hidden,
                CalendarContract.Instances.ALL_DAY + " DESC, "
                        + CalendarContract.Instances.BEGIN + " ASC, "
                        + CalendarContract.Instances.TITLE + " ASC");
        if (cur == null) return list;
        try {
            while (cur.moveToNext()) {
                Event e = new Event();
                e.id = cur.getLong(0);
                e.title = cur.getString(1);
                e.begin = cur.getLong(2);
                e.end = cur.getLong(3);
                e.allDay = cur.getInt(4) != 0;
                e.color = cur.isNull(5) ? 0xFF4C8DFF : (cur.getInt(5) | 0xFF000000);
                e.startDay = cur.getInt(6);
                e.endDay = cur.getInt(7);
                list.add(e);
            }
        } finally {
            cur.close();
        }
        return list;
    }

    /** Epoch days in [firstEpochDay, lastEpochDay] that have at least one event. */
    static Set<Integer> daysWithEvents(Context c, int firstEpochDay, int lastEpochDay, Set<String> hidden) {
        Set<Integer> days = new HashSet<Integer>();
        if (!hasPermission(c)) return days;
        int j1 = DateUtil.julian(firstEpochDay), j2 = DateUtil.julian(lastEpochDay);
        Cursor cur = queryInstances(c, j1, j2, new String[]{
                CalendarContract.Instances.START_DAY, CalendarContract.Instances.END_DAY}, hidden, null);
        if (cur == null) return days;
        try {
            while (cur.moveToNext()) {
                int s = Math.max(cur.getInt(0), j1), e = Math.min(cur.getInt(1), j2);
                for (int d = s; d <= e; d++) days.add(d - DateUtil.JULIAN_OFFSET);
            }
        } finally {
            cur.close();
        }
        return days;
    }

    static List<Cal> calendars(Context c) {
        List<Cal> list = new ArrayList<Cal>();
        if (!hasPermission(c)) return list;
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(CalendarContract.Calendars.CONTENT_URI, new String[]{
                            CalendarContract.Calendars._ID,
                            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                            CalendarContract.Calendars.ACCOUNT_NAME,
                            CalendarContract.Calendars.ACCOUNT_TYPE,
                            CalendarContract.Calendars.CALENDAR_COLOR},
                    null, null,
                    CalendarContract.Calendars.ACCOUNT_NAME + " ASC, " + CalendarContract.Calendars.CALENDAR_DISPLAY_NAME + " ASC");
            if (cur == null) return list;
            while (cur.moveToNext()) {
                Cal cal = new Cal();
                cal.id = cur.getLong(0);
                cal.name = cur.getString(1);
                cal.account = cur.getString(2);
                cal.accountType = cur.getString(3);
                cal.color = cur.isNull(4) ? 0xFF4C8DFF : (cur.getInt(4) | 0xFF000000);
                list.add(cal);
            }
        } catch (Exception ignored) {
        } finally {
            if (cur != null) cur.close();
        }
        return list;
    }
}
