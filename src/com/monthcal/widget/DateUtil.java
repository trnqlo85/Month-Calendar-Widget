package com.monthcal.widget;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;

/** Local-date helpers based on "epoch days" (days since 1970-01-01). */
final class DateUtil {
    private DateUtil() {}

    static final long DAY_MS = 86400000L;
    /** Julian day number of 1970-01-01, used by CalendarContract.Instances. */
    static final int JULIAN_OFFSET = 2440588;
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    static int epochDay(int year, int month0, int day) {
        GregorianCalendar g = new GregorianCalendar(UTC);
        g.clear();
        g.set(year, month0, day);
        return (int) Math.floor(g.getTimeInMillis() / (double) DAY_MS);
    }

    static int epochDay(Calendar local) {
        return epochDay(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH));
    }

    static int today() {
        return epochDay(Calendar.getInstance());
    }

    /** Local midnight (start of day) in millis for an epoch day. */
    static long startMillis(int epochDay) {
        GregorianCalendar g = new GregorianCalendar(UTC);
        g.setTimeInMillis(epochDay * DAY_MS);
        Calendar local = Calendar.getInstance();
        local.clear();
        local.set(g.get(Calendar.YEAR), g.get(Calendar.MONTH), g.get(Calendar.DAY_OF_MONTH), 0, 0, 0);
        return local.getTimeInMillis();
    }

    static int julian(int epochDay) {
        return epochDay + JULIAN_OFFSET;
    }
}
