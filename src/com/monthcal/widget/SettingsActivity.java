package com.monthcal.widget;

import android.Manifest;
import android.accounts.Account;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.RemoteViews;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Launcher screen and widget configuration screen. */
public class SettingsActivity extends Activity {
    private static final int REQ_CAL = 7;

    private int widgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private Prefs prefs;
    private FrameLayout previewHost;
    private View previewView;
    private TextView transparencyValue, calStatus, addHint;
    private Button grant, appSettings, sync, pin;
    private LinearLayout calList;
    private boolean binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent in = getIntent();
        if (in != null && in.getExtras() != null) {
            widgetId = in.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        }
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            // Accept straight away so the widget is placed even if the user just presses Back.
            setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));
        }
        setContentView(R.layout.activity_settings);
        prefs = Prefs.load(this);

        previewHost = (FrameLayout) findViewById(R.id.preview_host);
        transparencyValue = (TextView) findViewById(R.id.transparency_value);
        calStatus = (TextView) findViewById(R.id.cal_status);
        addHint = (TextView) findViewById(R.id.add_hint);
        grant = (Button) findViewById(R.id.grant);
        appSettings = (Button) findViewById(R.id.app_settings);
        sync = (Button) findViewById(R.id.sync);
        pin = (Button) findViewById(R.id.pin);
        calList = (LinearLayout) findViewById(R.id.cal_list);

        bindControls();

        grant.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { askPermission(); }
        });
        appSettings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", getPackageName(), null)));
                } catch (Exception ignored) {
                }
            }
        });
        sync.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { requestSync(); }
        });
        pin.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { requestPin(); }
        });
        findViewById(R.id.done).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                MonthWidgetProvider.updateAll(SettingsActivity.this);
                finish();
            }
        });
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            // Already adding a widget: hide the "add to home screen" button.
            pin.setVisibility(View.GONE);
            addHint.setVisibility(View.GONE);
        }

        previewHost.post(new Runnable() {
            @Override public void run() { renderPreview(true); }
        });

        if (!CalendarRepo.hasPermission(this)) askPermission();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshCalendars();
        if (previewView != null) renderPreview(false);
    }

    // ---------------- controls ----------------

    private void bindControls() {
        binding = true;
        SeekBar seek = (SeekBar) findViewById(R.id.transparency);
        seek.setProgress(prefs.transparency);
        transparencyValue.setText(prefs.transparency + "%");
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean fromUser) {
                prefs.transparency = v;
                transparencyValue.setText(v + "%");
                renderPreview(false);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) { changed(); }
        });

        RadioGroup theme = (RadioGroup) findViewById(R.id.theme_group);
        theme.check(prefs.theme == Prefs.THEME_LIGHT ? R.id.theme_light
                : prefs.theme == Prefs.THEME_SYSTEM ? R.id.theme_system : R.id.theme_dark);
        theme.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(RadioGroup g, int id) {
                prefs.theme = id == R.id.theme_light ? Prefs.THEME_LIGHT
                        : id == R.id.theme_system ? Prefs.THEME_SYSTEM : Prefs.THEME_DARK;
                changed();
            }
        });

        RadioGroup week = (RadioGroup) findViewById(R.id.week_group);
        week.check(prefs.weekStart == Calendar.MONDAY ? R.id.week_monday : R.id.week_sunday);
        week.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(RadioGroup g, int id) {
                prefs.weekStart = id == R.id.week_monday ? Calendar.MONDAY : Calendar.SUNDAY;
                changed();
            }
        });

        bindSwitch(R.id.sunday_red, prefs.sundayRed, 0);
        bindSwitch(R.id.saturday_blue, prefs.saturdayBlue, 1);
        bindSwitch(R.id.event_marks, prefs.eventMarks, 2);
        bindSwitch(R.id.month_arrows, prefs.arrows, 3);
        binding = false;
    }

    private void bindSwitch(int id, boolean value, final int which) {
        Switch s = (Switch) findViewById(id);
        s.setChecked(value);
        s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                if (which == 0) prefs.sundayRed = on;
                else if (which == 1) prefs.saturdayBlue = on;
                else if (which == 2) prefs.eventMarks = on;
                else prefs.arrows = on;
                changed();
            }
        });
    }

    private void changed() {
        if (binding) return;
        prefs.save(this);
        renderPreview(false);
        MonthWidgetProvider.updateAll(this);
    }

    // ---------------- preview ----------------

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private void renderPreview(boolean resize) {
        if (previewHost == null || previewHost.getWidth() == 0) return;
        float density = getResources().getDisplayMetrics().density;
        int wDp = Math.round(previewHost.getWidth() / density);
        int hDp = Math.max(150, Math.min(230, Math.round(wDp / 1.8f)));
        if (resize) {
            ViewGroup.LayoutParams lp = previewHost.getLayoutParams();
            lp.height = dp(hDp);
            previewHost.setLayoutParams(lp);
        }
        try {
            RemoteViews rv = WidgetRenderer.build(this, -1, wDp, hDp, true);
            if (previewView == null) {
                previewView = rv.apply(this, previewHost);
                previewHost.removeAllViews();
                previewHost.addView(previewView, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            } else {
                rv.reapply(this, previewView);
            }
        } catch (Exception e) {
            previewView = null;
        }
    }

    // ---------------- calendars ----------------

    private void askPermission() {
        requestPermissions(new String[]{Manifest.permission.READ_CALENDAR}, REQ_CAL);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        refreshCalendars();
        renderPreview(false);
        MonthWidgetProvider.updateAll(this);
    }

    private void refreshCalendars() {
        boolean perm = CalendarRepo.hasPermission(this);
        grant.setVisibility(perm ? View.GONE : View.VISIBLE);
        appSettings.setVisibility(perm ? View.GONE : View.VISIBLE);
        sync.setVisibility(perm ? View.VISIBLE : View.GONE);
        calList.removeAllViews();
        if (!perm) {
            calStatus.setText(R.string.no_permission);
            return;
        }
        List<CalendarRepo.Cal> cals = CalendarRepo.calendars(this);
        boolean hasGoogle = false;
        for (CalendarRepo.Cal c : cals) if ("com.google".equals(c.accountType)) hasGoogle = true;
        calStatus.setText(hasGoogle ? R.string.calendars_hint : R.string.no_google);

        String lastAccount = null;
        for (final CalendarRepo.Cal c : cals) {
            if (c.account != null && !c.account.equals(lastAccount)) {
                lastAccount = c.account;
                TextView h = new TextView(this);
                h.setText(c.account);
                h.setTextSize(12);
                h.setTextColor(0xFFA7A7AC);
                h.setPadding(0, dp(12), 0, dp(2));
                calList.addView(h);
            }
            CheckBox cb = new CheckBox(this);
            cb.setText(c.name == null ? "—" : c.name);
            cb.setTextSize(15);
            cb.setTextColor(0xFFFFFFFF);
            cb.setChecked(!prefs.hiddenCalendars.contains(String.valueOf(c.id)));
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(c.color);
            dot.setSize(dp(10), dp(10));
            cb.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, dot, null);
            cb.setCompoundDrawablePadding(dp(10));
            cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                    if (on) prefs.hiddenCalendars.remove(String.valueOf(c.id));
                    else prefs.hiddenCalendars.add(String.valueOf(c.id));
                    changed();
                }
            });
            calList.addView(cb);
        }
    }

    private void requestSync() {
        Set<String> done = new LinkedHashSet<String>();
        for (CalendarRepo.Cal c : CalendarRepo.calendars(this)) {
            if (c.account == null || c.accountType == null) continue;
            if (!"com.google".equals(c.accountType)) continue;
            if (!done.add(c.account)) continue;
            Bundle extras = new Bundle();
            extras.putBoolean(ContentResolver.SYNC_EXTRAS_MANUAL, true);
            extras.putBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED, true);
            try {
                ContentResolver.requestSync(new Account(c.account, c.accountType), CalendarContract.AUTHORITY, extras);
            } catch (Exception ignored) {
            }
        }
        Toast.makeText(this, R.string.syncing, Toast.LENGTH_LONG).show();
        MonthWidgetProvider.updateAll(this);
    }

    /** AppWidgetManager.requestPinAppWidget (Android 8+), called by reflection. */
    private void requestPin() {
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(this);
            Method supported = AppWidgetManager.class.getMethod("isRequestPinAppWidgetSupported");
            if ((Boolean) supported.invoke(mgr)) {
                Method req = AppWidgetManager.class.getMethod("requestPinAppWidget",
                        ComponentName.class, Bundle.class, android.app.PendingIntent.class);
                req.invoke(mgr, new ComponentName(this, MonthWidgetProvider.class), null, null);
                return;
            }
        } catch (Exception ignored) {
        }
        Toast.makeText(this, R.string.pin_unsupported, Toast.LENGTH_LONG).show();
    }
}
