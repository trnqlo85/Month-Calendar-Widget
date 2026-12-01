package com.monthcal.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import java.util.Calendar;

public class MonthWidgetProvider extends AppWidgetProvider {
    static final String ACTION_SELECT = "com.monthcal.widget.SELECT";
    static final String ACTION_PREV = "com.monthcal.widget.PREV";
    static final String ACTION_NEXT = "com.monthcal.widget.NEXT";
    static final String ACTION_TODAY = "com.monthcal.widget.TODAY";
    static final String ACTION_MIDNIGHT = "com.monthcal.widget.MIDNIGHT";
    static final String EXTRA_WIDGET = "widget", EXTRA_DAY = "day";

    @Override
    public void onReceive(Context ctx, Intent intent) {
        String a = intent.getAction();
        if (a == null) {
            super.onReceive(ctx, intent);
            return;
        }
        int id = intent.getIntExtra(EXTRA_WIDGET, AppWidgetManager.INVALID_APPWIDGET_ID);
        switch (a) {
            case ACTION_SELECT:
                if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    int day = intent.getIntExtra(EXTRA_DAY, Prefs.NO_SELECTION);
                    Prefs.setSelected(ctx, id, day == DateUtil.today() ? Prefs.NO_SELECTION : day);
                    update(ctx, AppWidgetManager.getInstance(ctx), id);
                }
                return;
            case ACTION_PREV:
            case ACTION_NEXT:
                if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    int off = Prefs.getOffset(ctx, id) + (ACTION_NEXT.equals(a) ? 1 : -1);
                    Prefs.setOffset(ctx, id, Math.max(-240, Math.min(240, off)));
                    update(ctx, AppWidgetManager.getInstance(ctx), id);
                }
                return;
            case ACTION_TODAY:
                if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    Prefs.resetWidget(ctx, id);
                    update(ctx, AppWidgetManager.getInstance(ctx), id);
                }
                return;
            case ACTION_MIDNIGHT:
                for (int w : ids(ctx)) Prefs.resetWidget(ctx, w);
                updateAll(ctx);
                return;
            case Intent.ACTION_PROVIDER_CHANGED:
            case Intent.ACTION_TIME_CHANGED:
            case Intent.ACTION_TIMEZONE_CHANGED:
            case Intent.ACTION_LOCALE_CHANGED:
            case Intent.ACTION_BOOT_COMPLETED:
            case Intent.ACTION_MY_PACKAGE_REPLACED:
                updateAll(ctx);
                return;
            default:
                super.onReceive(ctx, intent);
        }
    }

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] appWidgetIds) {
        for (int id : appWidgetIds) update(ctx, mgr, id);
        scheduleMidnight(ctx);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager mgr, int id, Bundle newOptions) {
        update(ctx, mgr, id);
    }

    @Override
    public void onDeleted(Context ctx, int[] appWidgetIds) {
        for (int id : appWidgetIds) Prefs.resetWidget(ctx, id);
    }

    @Override
    public void onEnabled(Context ctx) {
        scheduleMidnight(ctx);
    }

    @Override
    public void onDisabled(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(midnightIntent(ctx));
    }

    static int[] ids(Context ctx) {
        return AppWidgetManager.getInstance(ctx).getAppWidgetIds(new ComponentName(ctx, MonthWidgetProvider.class));
    }

    static void updateAll(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        for (int id : ids(ctx)) update(ctx, mgr, id);
        scheduleMidnight(ctx);
    }

    static void update(Context ctx, AppWidgetManager mgr, int id) {
        Bundle o = mgr.getAppWidgetOptions(id);
        // Portrait size: min width x max height (launcher convention).
        int w = o == null ? 0 : o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        int h = o == null ? 0 : o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        try {
            mgr.updateAppWidget(id, WidgetRenderer.build(ctx, id, w, h, false));
        } catch (RuntimeException ignored) {
            // Never crash the launcher callback; next refresh will retry.
        }
    }

    private static PendingIntent midnightIntent(Context ctx) {
        Intent i = new Intent(ctx, MonthWidgetProvider.class).setAction(ACTION_MIDNIGHT);
        return PendingIntent.getBroadcast(ctx, 1, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** Refresh shortly after local midnight so "today" moves on. */
    static void scheduleMidnight(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Calendar t = Calendar.getInstance();
        t.add(Calendar.DAY_OF_YEAR, 1);
        t.set(Calendar.HOUR_OF_DAY, 0);
        t.set(Calendar.MINUTE, 0);
        t.set(Calendar.SECOND, 5);
        t.set(Calendar.MILLISECOND, 0);
        try {
            // Inexact, non-wakeup: fires right after midnight or when the phone next wakes.
            am.setWindow(AlarmManager.RTC, t.getTimeInMillis(), 10 * 60 * 1000L, midnightIntent(ctx));
        } catch (RuntimeException ignored) {
        }
    }
}
