package com.monthcal.widget;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.widget.Toast;

/**
 * Invisible hop that opens the calendar app (on a day or on an event).
 * Widget clicks go through an explicit activity of our own, which is what
 * Android 12-15 require for widget PendingIntents.
 */
public class OpenActivity extends Activity {
    static final String EXTRA_MODE = "mode", EXTRA_ID = "id", EXTRA_BEGIN = "begin", EXTRA_END = "end";
    static final String MODE_DAY = "day", MODE_EVENT = "event";
    private static final String GOOGLE_CALENDAR = "com.google.android.calendar";

    static PendingIntent dayIntent(Context ctx, int widgetId, long millis) {
        Intent i = new Intent(ctx, OpenActivity.class)
                .setData(Uri.parse("monthcal://day/" + widgetId + "/" + millis))
                .putExtra(EXTRA_MODE, MODE_DAY)
                .putExtra(EXTRA_BEGIN, millis)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(ctx, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static PendingIntent eventIntent(Context ctx, int widgetId, int slot, long id, long begin, long end) {
        Intent i = new Intent(ctx, OpenActivity.class)
                .setData(Uri.parse("monthcal://event/" + widgetId + "/" + slot + "/" + id + "/" + begin))
                .putExtra(EXTRA_MODE, MODE_EVENT)
                .putExtra(EXTRA_ID, id)
                .putExtra(EXTRA_BEGIN, begin)
                .putExtra(EXTRA_END, end)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(ctx, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent in = getIntent();
        String mode = in.getStringExtra(EXTRA_MODE);
        long begin = in.getLongExtra(EXTRA_BEGIN, System.currentTimeMillis());
        Intent target;
        if (MODE_EVENT.equals(mode)) {
            long id = in.getLongExtra(EXTRA_ID, -1);
            target = new Intent(Intent.ACTION_VIEW,
                    ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id))
                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
                    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, in.getLongExtra(EXTRA_END, begin));
        } else {
            Uri.Builder b = CalendarContract.CONTENT_URI.buildUpon().appendPath("time");
            ContentUris.appendId(b, begin);
            target = new Intent(Intent.ACTION_VIEW, b.build());
        }
        target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        if (!tryStart(target)) {
            Intent launch = getPackageManager().getLaunchIntentForPackage(GOOGLE_CALENDAR);
            if (launch == null || !tryStart(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
                Toast.makeText(this, R.string.no_calendar_app, Toast.LENGTH_LONG).show();
            }
        }
        finish();
        overridePendingTransition(0, 0);
    }

    private boolean tryStart(Intent i) {
        try {
            startActivity(i);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }
}
