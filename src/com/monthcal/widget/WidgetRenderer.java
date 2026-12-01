package com.monthcal.widget;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Builds the RemoteViews for one widget (or for the in-app preview). */
final class WidgetRenderer {
    private WidgetRenderer() {}

    /** Colours for one theme. */
    static final class Palette {
        final int bg, text, text2, sunday, saturday, line, todayText, mark;

        Palette(int bg, int text, int text2, int sunday, int saturday, int line, int todayText, int mark) {
            this.bg = bg; this.text = text; this.text2 = text2; this.sunday = sunday;
            this.saturday = saturday; this.line = line; this.todayText = todayText; this.mark = mark;
        }
    }

    static final Palette DARK = new Palette(0xFF1E1E20, 0xFFFFFFFF, 0xFFA9A9AE, 0xFFFF5757,
            0xFF7FA6FF, 0xFF5A5A5F, 0xFF111111, 0xFF9C9CA2);
    static final Palette LIGHT = new Palette(0xFFFFFFFF, 0xFF1B1B1D, 0xFF6C6C72, 0xFFE53935,
            0xFF1F6FE5, 0xFFC9C9CE, 0xFFFFFFFF, 0xFF8E8E94);

    /**
     * Applies colours. In "System" mode on Android 12+ it uses
     * RemoteViews.setColorInt (called by reflection, since this app is compiled
     * against an older SDK) so the launcher switches light/dark by itself.
     */
    static final class Painter {
        private static Method setColorInt;
        private static boolean looked;
        final int mode;
        final boolean dark;

        Painter(Context c, int mode) {
            this.mode = mode;
            boolean night = (c.getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            dark = mode == Prefs.THEME_DARK || (mode == Prefs.THEME_SYSTEM && night);
        }

        private static Method colorMethod() {
            if (!looked) {
                looked = true;
                if (Build.VERSION.SDK_INT >= 31) {
                    try {
                        setColorInt = RemoteViews.class.getMethod("setColorInt",
                                int.class, String.class, int.class, int.class);
                    } catch (Exception ignored) {
                    }
                }
            }
            return setColorInt;
        }

        void color(RemoteViews rv, int id, String method, int light, int darkC) {
            if (mode == Prefs.THEME_SYSTEM) {
                Method m = colorMethod();
                if (m != null) {
                    try {
                        m.invoke(rv, id, method, light, darkC);
                        return;
                    } catch (Exception ignored) {
                    }
                }
            }
            rv.setInt(id, method, dark ? darkC : light);
        }

        int drawable(int lightRes, int darkRes, int autoRes) {
            if (mode == Prefs.THEME_SYSTEM) return autoRes;
            return dark ? darkRes : lightRes;
        }
    }

    // Layout metrics in dp, mirrored from res/layout/widget.xml.
    private static final float PAD_H = 30f, PAD_V = 22f, HEADER = 26f, GAP = 4f, EV_MARGIN = 12f;
    private static final float SLOT_H = 38f, SLOT_PAD = 6f, LABEL_H = 17f, MORE_H = 15f;

    static RemoteViews build(Context ctx, int widgetId, int wDp, int hDp, boolean preview) {
        Prefs p = Prefs.load(ctx);
        Painter pt = new Painter(ctx, p.theme);
        Locale locale = Locale.getDefault();
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget);

        // ---- background + transparency ----
        pt.color(rv, R.id.bg, "setColorFilter", LIGHT.bg, DARK.bg);
        int alpha = Math.round(255f * (100 - clamp(p.transparency, 0, 100)) / 100f);
        rv.setInt(R.id.bg, "setImageAlpha", alpha);

        // ---- dates ----
        Calendar now = Calendar.getInstance();
        int today = DateUtil.epochDay(now);
        int storedSel = preview ? Prefs.NO_SELECTION : Prefs.getSelected(ctx, widgetId);
        int selected = storedSel == Prefs.NO_SELECTION ? today : storedSel;
        int offset = preview ? 0 : Prefs.getOffset(ctx, widgetId);

        Calendar month = (Calendar) now.clone();
        month.set(Calendar.DAY_OF_MONTH, 1);
        month.add(Calendar.MONTH, offset);
        int year = month.get(Calendar.YEAR), m0 = month.get(Calendar.MONTH);
        int daysInMonth = month.getActualMaximum(Calendar.DAY_OF_MONTH);
        int lead = (month.get(Calendar.DAY_OF_WEEK) - p.weekStart + 7) % 7;
        int weeks = (lead + daysInMonth + 6) / 7;
        int firstDay = DateUtil.epochDay(year, m0, 1);

        // ---- sizing ----
        if (wDp <= 0) wDp = 320;
        if (hDp <= 0) hDp = 170;
        boolean showEvents = wDp >= 230;
        float bodyH = hDp - PAD_V - HEADER - GAP;
        float gridW = showEvents ? (wDp - PAD_H - EV_MARGIN) * 1.2f / 2.2f : (wDp - PAD_H);
        float rowH = bodyH / (1 + weeks);
        float ts = Math.min(rowH * 0.56f, (gridW / 7f - 6f) / 1.25f);
        ts = Math.max(8.5f, Math.min(16f, ts));

        // ---- header ----
        String title = monthTitle(month, locale, year != now.get(Calendar.YEAR));
        rv.setTextViewText(R.id.month_title, title);
        pt.color(rv, R.id.month_title, "setTextColor", LIGHT.text, DARK.text);
        int arrowsVis = p.arrows ? View.VISIBLE : View.GONE;
        rv.setViewVisibility(R.id.prev, arrowsVis);
        rv.setViewVisibility(R.id.next, arrowsVis);
        pt.color(rv, R.id.prev, "setColorFilter", LIGHT.text2, DARK.text2);
        pt.color(rv, R.id.next, "setColorFilter", LIGHT.text2, DARK.text2);

        // ---- weekday row ----
        for (int c = 0; c < 7; c++) {
            int dow = ((p.weekStart - 1 + c) % 7) + 1;
            rv.setTextViewText(Ids.WEEKDAY[c], narrowWeekday(dow, locale));
            rv.setTextViewTextSize(Ids.WEEKDAY[c], TypedValue.COMPLEX_UNIT_DIP, ts - 0.5f);
            colorForDow(pt, rv, Ids.WEEKDAY[c], dow, p);
        }

        // ---- month grid ----
        boolean perm = CalendarRepo.hasPermission(ctx);
        Set<Integer> marked = (p.eventMarks && perm)
                ? CalendarRepo.daysWithEvents(ctx, firstDay, firstDay + daysInMonth - 1, p.hiddenCalendars)
                : Collections.<Integer>emptySet();
        int todayBox = pt.drawable(R.drawable.today_light, R.drawable.today_dark, R.drawable.today_auto);
        int selBox = pt.drawable(R.drawable.sel_light, R.drawable.sel_dark, R.drawable.sel_auto);

        for (int r = 0; r < 6; r++) {
            rv.setViewVisibility(Ids.ROW[r], r < weeks ? View.VISIBLE : View.GONE);
        }
        for (int i = 0; i < 42; i++) {
            int dayNum = i - lead + 1;
            int dayId = Ids.DAY[i];
            if (i / 7 >= weeks) continue;
            if (dayNum < 1 || dayNum > daysInMonth) {
                rv.setTextViewText(dayId, "");
                rv.setInt(dayId, "setBackgroundResource", 0);
                rv.setViewVisibility(Ids.MARK[i], View.GONE);
                continue;
            }
            int ed = firstDay + dayNum - 1;
            int dow = ((p.weekStart - 1 + (i % 7)) % 7) + 1;
            rv.setTextViewText(dayId, String.format(locale, "%d", dayNum));
            rv.setTextViewTextSize(dayId, TypedValue.COMPLEX_UNIT_DIP, ts);
            if (ed == today) {
                rv.setInt(dayId, "setBackgroundResource", todayBox);
                pt.color(rv, dayId, "setTextColor", LIGHT.todayText, DARK.todayText);
            } else {
                rv.setInt(dayId, "setBackgroundResource", ed == selected ? selBox : 0);
                colorForDow(pt, rv, dayId, dow, p);
            }
            if (marked.contains(ed)) {
                rv.setViewVisibility(Ids.MARK[i], View.VISIBLE);
                pt.color(rv, Ids.MARK[i], "setColorFilter", LIGHT.mark, DARK.mark);
            } else {
                rv.setViewVisibility(Ids.MARK[i], View.GONE);
            }
            if (!preview) {
                rv.setOnClickPendingIntent(Ids.CELL[i], providerIntent(ctx, widgetId,
                        MonthWidgetProvider.ACTION_SELECT, ed));
            }
        }

        // ---- header clicks ----
        if (!preview) {
            boolean away = offset != 0 || selected != today;
            rv.setOnClickPendingIntent(R.id.month_title, away
                    ? providerIntent(ctx, widgetId, MonthWidgetProvider.ACTION_TODAY, 0)
                    : OpenActivity.dayIntent(ctx, widgetId, DateUtil.startMillis(today)));
            rv.setOnClickPendingIntent(R.id.prev, providerIntent(ctx, widgetId, MonthWidgetProvider.ACTION_PREV, 0));
            rv.setOnClickPendingIntent(R.id.next, providerIntent(ctx, widgetId, MonthWidgetProvider.ACTION_NEXT, 0));
        }

        // ---- events panel ----
        rv.setViewVisibility(R.id.events, showEvents ? View.VISIBLE : View.GONE);
        if (showEvents) {
            renderEvents(ctx, rv, pt, p, widgetId, selected, today, bodyH, perm, preview, locale);
        }
        return rv;
    }

    private static void renderEvents(Context ctx, RemoteViews rv, Painter pt, Prefs p, int widgetId,
                                     int selected, int today, float bodyH, boolean perm,
                                     boolean preview, Locale locale) {
        long dayStart = DateUtil.startMillis(selected);
        PendingIntent openDay = preview ? null : OpenActivity.dayIntent(ctx, widgetId, dayStart);
        if (openDay != null) rv.setOnClickPendingIntent(R.id.events, openDay);

        float avail = bodyH;
        if (selected != today) {
            String pattern = DateFormat.getBestDateTimePattern(locale, "EEEMMMd");
            rv.setTextViewText(R.id.ev_label, new SimpleDateFormat(pattern, locale).format(dayStart));
            rv.setViewVisibility(R.id.ev_label, View.VISIBLE);
            pt.color(rv, R.id.ev_label, "setTextColor", LIGHT.text2, DARK.text2);
            avail -= LABEL_H;
        } else {
            rv.setViewVisibility(R.id.ev_label, View.GONE);
        }

        List<CalendarRepo.Event> events = perm
                ? CalendarRepo.eventsForDay(ctx, selected, p.hiddenCalendars)
                : Collections.<CalendarRepo.Event>emptyList();

        int slots = (int) ((avail + SLOT_PAD) / SLOT_H);
        slots = Math.max(1, Math.min(Ids.EV.length, slots));
        int show = events.size(), more = 0;
        if (events.size() > slots) {
            float leftover = avail + SLOT_PAD - slots * SLOT_H;
            show = (leftover >= MORE_H || slots == 1) ? slots : slots - 1;
            more = events.size() - show;
        }

        java.text.DateFormat tf = DateFormat.getTimeFormat(ctx);
        int julian = DateUtil.julian(selected);
        for (int k = 0; k < Ids.EV.length; k++) {
            if (k >= show) {
                rv.setViewVisibility(Ids.EV[k], View.GONE);
                continue;
            }
            CalendarRepo.Event e = events.get(k);
            rv.setViewVisibility(Ids.EV[k], View.VISIBLE);
            String t = (e.title == null || e.title.trim().isEmpty()) ? ctx.getString(R.string.untitled) : e.title;
            rv.setTextViewText(Ids.EV_TITLE[k], t);
            rv.setTextViewText(Ids.EV_SUB[k], timeLabel(ctx, e, julian, tf));
            pt.color(rv, Ids.EV_TITLE[k], "setTextColor", LIGHT.text, DARK.text);
            pt.color(rv, Ids.EV_SUB[k], "setTextColor", LIGHT.text2, DARK.text2);
            rv.setInt(Ids.EV_DOT[k], "setColorFilter", e.color);
            pt.color(rv, Ids.EV_LINE_TOP[k], "setColorFilter", LIGHT.line, DARK.line);
            pt.color(rv, Ids.EV_LINE_BOTTOM[k], "setColorFilter", LIGHT.line, DARK.line);
            rv.setViewVisibility(Ids.EV_LINE_TOP[k], k == 0 ? View.INVISIBLE : View.VISIBLE);
            rv.setViewVisibility(Ids.EV_LINE_BOTTOM[k], k == show - 1 ? View.INVISIBLE : View.VISIBLE);
            if (!preview) {
                rv.setOnClickPendingIntent(Ids.EV[k], OpenActivity.eventIntent(ctx, widgetId, k, e.id, e.begin, e.end));
            }
        }

        if (more > 0) {
            rv.setTextViewText(R.id.ev_more, String.format(locale, ctx.getString(R.string.more_events), more));
            rv.setViewVisibility(R.id.ev_more, View.VISIBLE);
            pt.color(rv, R.id.ev_more, "setTextColor", LIGHT.text2, DARK.text2);
        } else {
            rv.setViewVisibility(R.id.ev_more, View.GONE);
        }

        if (!perm || events.isEmpty()) {
            rv.setTextViewText(R.id.ev_empty, ctx.getString(perm ? R.string.no_events : R.string.grant_access));
            rv.setViewVisibility(R.id.ev_empty, View.VISIBLE);
            pt.color(rv, R.id.ev_empty, "setTextColor", LIGHT.text2, DARK.text2);
            if (!perm && !preview) {
                Intent i = new Intent(ctx, SettingsActivity.class)
                        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        .setData(Uri.parse("monthcal://settings/" + widgetId));
                rv.setOnClickPendingIntent(R.id.events, PendingIntent.getActivity(ctx, 0, i,
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            }
        } else {
            rv.setViewVisibility(R.id.ev_empty, View.GONE);
        }
    }

    private static String timeLabel(Context ctx, CalendarRepo.Event e, int julian, java.text.DateFormat tf) {
        if (e.allDay) return ctx.getString(R.string.all_day);
        boolean startsToday = e.startDay >= julian;
        boolean endsToday = e.endDay <= julian;
        if (startsToday && endsToday) {
            if (e.end <= e.begin) return tf.format(e.begin);
            return tf.format(e.begin) + " - " + tf.format(e.end);
        }
        if (!startsToday && !endsToday) return ctx.getString(R.string.all_day);
        if (startsToday) return ctx.getString(R.string.from_time, tf.format(e.begin));
        return ctx.getString(R.string.until_time, tf.format(e.end));
    }

    private static void colorForDow(Painter pt, RemoteViews rv, int id, int dow, Prefs p) {
        if (dow == Calendar.SUNDAY && p.sundayRed) {
            pt.color(rv, id, "setTextColor", LIGHT.sunday, DARK.sunday);
        } else if (dow == Calendar.SATURDAY && p.saturdayBlue) {
            pt.color(rv, id, "setTextColor", LIGHT.saturday, DARK.saturday);
        } else {
            pt.color(rv, id, "setTextColor", LIGHT.text, DARK.text);
        }
    }

    private static String monthTitle(Calendar month, Locale locale, boolean withYear) {
        String s;
        try {
            if (withYear) {
                s = new SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "LLLLyyyy"), locale)
                        .format(month.getTime());
            } else {
                s = new SimpleDateFormat("LLLL", locale).format(month.getTime());
            }
        } catch (Exception ex) {
            s = new SimpleDateFormat(withYear ? "MMMM yyyy" : "MMMM", locale).format(month.getTime());
        }
        if (!s.isEmpty()) s = s.substring(0, 1).toUpperCase(locale) + s.substring(1);
        return s;
    }

    private static String narrowWeekday(int dow, Locale locale) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.DAY_OF_WEEK, dow);
        String s;
        try {
            s = new SimpleDateFormat("EEEEE", locale).format(c.getTime());
        } catch (Exception ex) {
            s = "";
        }
        if (s.isEmpty() || s.length() > 2) {
            s = new SimpleDateFormat("EEE", locale).format(c.getTime());
            s = s.isEmpty() ? "?" : s.substring(0, 1);
        }
        return s.toUpperCase(locale);
    }

    static PendingIntent providerIntent(Context ctx, int widgetId, String action, int day) {
        Intent i = new Intent(ctx, MonthWidgetProvider.class)
                .setAction(action)
                .setData(Uri.parse("monthcal://" + action + "/" + widgetId + "/" + day))
                .putExtra(MonthWidgetProvider.EXTRA_WIDGET, widgetId)
                .putExtra(MonthWidgetProvider.EXTRA_DAY, day);
        return PendingIntent.getBroadcast(ctx, 0, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
