package com.trnqlo85.monthcalendar.widget

import android.Manifest
import android.annotation.SuppressLint
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SHOW_SETUP = "extra_show_setup"
    }

    private lateinit var txtPermissionStatus: TextView
    private lateinit var btnGrantPermission: MaterialButton
    private lateinit var btnChooseCalendarsSetup: MaterialButton
    private lateinit var txtActiveWidgets: TextView

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshUi()
        if (granted) {
            MonthCalendarWidgetProvider.updateAllWidgets(this)
            Toast.makeText(this, "Google Calendar synced!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                this,
                "Please allow Calendar permission to show your Google Calendar events",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ShortcutHelper.registerShortcuts(this)

        if (intent?.action == MonthCalendarWidgetProvider.ACTION_REFRESH) {
            MonthCalendarWidgetProvider.updateAllWidgets(this)
            MonthCalendarWidgetProvider.schedulePeriodicSync(this)
            Toast.makeText(this, "Calendar synced!", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val forceSetup = intent?.getBooleanExtra(EXTRA_SHOW_SETUP, false) == true
        val hasExistingSetup = WidgetPrefs.isOnboardingComplete(this) ||
            (CalendarRepository.hasCalendarPermission(this) &&
                MonthCalendarWidgetProvider.getActiveWidgetIds(this).isNotEmpty())

        if (!forceSetup && hasExistingSetup) {
            WidgetPrefs.setOnboardingComplete(this, true)
            launchWidgetSettings(animateSlide = false)
            return
        }

        setContentView(R.layout.activity_main)

        txtPermissionStatus = findViewById(R.id.txt_permission_status)
        btnGrantPermission = findViewById(R.id.btn_grant_permission)
        btnChooseCalendarsSetup = findViewById(R.id.btn_choose_calendars_setup)
        txtActiveWidgets = findViewById(R.id.txt_active_widgets)

        btnGrantPermission.setOnClickListener {
            permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        }

        btnChooseCalendarsSetup.setOnClickListener {
            showSetupCalendarPickerDialog()
        }

        findViewById<MaterialButton>(R.id.btn_add_widget).setOnClickListener {
            requestPinWidget()
        }

        findViewById<MaterialButton>(R.id.btn_customize_widget).setOnClickListener {
            WidgetPrefs.setOnboardingComplete(this, true)
            launchWidgetSettings(animateSlide = true)
        }

        val gestureDetector = GestureDetector(
            this,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onFling(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    velocityX: Float,
                    velocityY: Float
                ): Boolean {
                    val startX = e1?.x ?: return false
                    val startY = e1.y
                    val dx = e2.x - startX
                    val dy = e2.y - startY
                    if (dx < -120 && abs(dx) > abs(dy) * 1.4f && abs(velocityX) > 200) {
                        WidgetPrefs.setOnboardingComplete(this@MainActivity, true)
                        launchWidgetSettings(animateSlide = true)
                        return true
                    }
                    return false
                }
            }
        )

        findViewById<ScrollView>(R.id.setup_scroll_view).setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            false
        }
    }

    override fun onResume() {
        super.onResume()
        if (!isFinishing) {
            refreshUi()
        }
    }

    private fun refreshUi() {
        val hasPerm = CalendarRepository.hasCalendarPermission(this)
        if (hasPerm) {
            val activeIds = MonthCalendarWidgetProvider.getActiveWidgetIds(this)
            val targetId = if (activeIds.size == 1) activeIds[0] else WidgetPrefs.DEFAULT_WIDGET_ID
            val currentConfig = WidgetPrefs.load(this, targetId)
            val summary = CalendarRepository.formatSelectedCalendarsSummary(
                this,
                currentConfig.selectedCalendarIds
            )
            txtPermissionStatus.text = "Connected: $summary"
            btnGrantPermission.text = "Permission Granted ✓"
            btnGrantPermission.isEnabled = false
            btnChooseCalendarsSetup.visibility = View.VISIBLE
        } else {
            txtPermissionStatus.text = "Not granted yet. Tap below to connect Google Calendar."
            btnGrantPermission.text = "Grant Calendar Permission"
            btnGrantPermission.isEnabled = true
            btnChooseCalendarsSetup.visibility = View.GONE
        }

        val activeIds = MonthCalendarWidgetProvider.getActiveWidgetIds(this)
        txtActiveWidgets.text = when (activeIds.size) {
            0 -> "No widgets placed on home screen yet."
            1 -> "1 active widget on your home screen."
            else -> "${activeIds.size} active widgets on your home screen."
        }
    }

    private fun showSetupCalendarPickerDialog() {
        val calendars = CalendarRepository.getCalendars(this)
        if (calendars.isEmpty()) {
            Toast.makeText(
                this,
                "No calendars found. Open Google Calendar and make sure sync is enabled.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val activeIds = MonthCalendarWidgetProvider.getActiveWidgetIds(this)
        val targetId = if (activeIds.size == 1) activeIds[0] else WidgetPrefs.DEFAULT_WIDGET_ID
        val currentConfig = WidgetPrefs.load(this, targetId)

        val labels = calendars.map { cal ->
            if (cal.accountName.isNotBlank() && cal.accountName != cal.displayName) {
                "${cal.displayName}\n(${cal.accountName})"
            } else {
                cal.displayName
            }
        }.toTypedArray()

        val selectedSet = currentConfig.selectedCalendarIds
        val checked = BooleanArray(calendars.size) { index ->
            if (selectedSet == null) calendars[index].isVisible
            else selectedSet.contains(calendars[index].id)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.select_calendars)
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                checked[which] = isChecked
            }
            .setNeutralButton("All Visible") { _, _ ->
                applySelectedCalendars(currentConfig.copy(selectedCalendarIds = null))
            }
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Done") { _, _ ->
                val chosenIds = mutableSetOf<Long>()
                for (i in calendars.indices) {
                    if (checked[i]) chosenIds.add(calendars[i].id)
                }
                applySelectedCalendars(currentConfig.copy(selectedCalendarIds = chosenIds))
            }
            .show()
    }

    private fun applySelectedCalendars(updated: WidgetConfig) {
        WidgetPrefs.save(this, WidgetPrefs.DEFAULT_WIDGET_ID, updated)
        for (id in MonthCalendarWidgetProvider.getActiveWidgetIds(this)) {
            WidgetPrefs.save(this, id, updated)
        }
        MonthCalendarWidgetProvider.updateAllWidgets(this)
        refreshUi()
    }

    private fun requestPinWidget() {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, MonthCalendarWidgetProvider::class.java)
        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            appWidgetManager.requestPinAppWidget(provider, null, null)
        } else {
            Toast.makeText(
                this,
                "Long-press your home screen -> Widgets -> Month and today",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun launchWidgetSettings(animateSlide: Boolean) {
        val activeIds = MonthCalendarWidgetProvider.getActiveWidgetIds(this)
        val intent = Intent(this, WidgetConfigActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (activeIds.size == 1) {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, activeIds[0])
            }
        }
        startActivity(intent)
        if (!animateSlide) {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
        finish()
    }
}
