package com.monthcal.widget;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

/** Global widget settings plus per-widget state (selected day, month offset). */
final class Prefs {
    static final int THEME_DARK = 0, THEME_LIGHT = 1, THEME_SYSTEM = 2;
    static final int NO_SELECTION = Integer.MIN_VALUE;

    int transparency = 15;           // 0 = opaque, 100 = fully transparent
    int theme = THEME_DARK;
    int weekStart = Calendar.SUNDAY;
    boolean sundayRed = true;
    boolean saturdayBlue = false;
    boolean eventMarks = false;
    boolean arrows = false;
    Set<String> hiddenCalendars = new HashSet<String>();

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    static Prefs load(Context c) {
        SharedPreferences s = sp(c);
        Prefs p = new Prefs();
        p.transparency = s.getInt("transparency", p.transparency);
        p.theme = s.getInt("theme", p.theme);
        p.weekStart = s.getInt("weekStart", p.weekStart);
        p.sundayRed = s.getBoolean("sundayRed", p.sundayRed);
        p.saturdayBlue = s.getBoolean("saturdayBlue", p.saturdayBlue);
        p.eventMarks = s.getBoolean("eventMarks", p.eventMarks);
        p.arrows = s.getBoolean("arrows", p.arrows);
        p.hiddenCalendars = new HashSet<String>(s.getStringSet("hidden", new HashSet<String>()));
        return p;
    }

    void save(Context c) {
        sp(c).edit()
                .putInt("transparency", transparency)
                .putInt("theme", theme)
                .putInt("weekStart", weekStart)
                .putBoolean("sundayRed", sundayRed)
                .putBoolean("saturdayBlue", saturdayBlue)
                .putBoolean("eventMarks", eventMarks)
                .putBoolean("arrows", arrows)
                .putStringSet("hidden", new HashSet<String>(hiddenCalendars))
                .apply();
    }

    // ---- per widget state ----

    static int getSelected(Context c, int id) {
        return sp(c).getInt("sel_" + id, NO_SELECTION);
    }

    static void setSelected(Context c, int id, int epochDay) {
        sp(c).edit().putInt("sel_" + id, epochDay).apply();
    }

    static int getOffset(Context c, int id) {
        return sp(c).getInt("off_" + id, 0);
    }

    static void setOffset(Context c, int id, int offset) {
        sp(c).edit().putInt("off_" + id, offset).apply();
    }

    static void resetWidget(Context c, int id) {
        sp(c).edit().remove("sel_" + id).remove("off_" + id).apply();
    }
}
