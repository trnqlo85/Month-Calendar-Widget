package com.trnqlo.samsungcalendarwidget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class MainActivity : AppCompatActivity() {

    private lateinit var txtPermissionStatus: TextView
    private lateinit var btnGrantPermission: MaterialButton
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

        setContentView(R.layout.activity_main)

        txtPermissionStatus = findViewById(R.id.txt_permission_status)
        btnGrantPermission = findViewById(R.id.btn_grant_permission)
        txtActiveWidgets = findViewById(R.id.txt_active_widgets)

        btnGrantPermission.setOnClickListener {
            permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        }

        findViewById<MaterialButton>(R.id.btn_add_widget).setOnClickListener {
            requestPinWidget()
        }

        findViewById<MaterialButton>(R.id.btn_customize_widget).setOnClickListener {
            openCustomization()
        }

        findViewById<MaterialButton>(R.id.btn_refresh_now).setOnClickListener {
            MonthCalendarWidgetProvider.updateAllWidgets(this)
            MonthCalendarWidgetProvider.schedulePeriodicSync(this)
            Toast.makeText(this, "Widgets refreshed with Google Calendar", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshUi()
    }

    private fun refreshUi() {
        val hasPerm = CalendarRepository.hasCalendarPermission(this)
        if (hasPerm) {
            val calCount = CalendarRepository.getCalendars(this).size
            txtPermissionStatus.text = "Connected • $calCount synced calendar(s) found on this device."
            btnGrantPermission.text = "Permission Granted ✓"
            btnGrantPermission.isEnabled = false
        } else {
            txtPermissionStatus.text = "Required to read your synced Google Calendar events and colors."
            btnGrantPermission.text = "Grant Calendar Permission"
            btnGrantPermission.isEnabled = true
        }

        val activeIds = MonthCalendarWidgetProvider.getActiveWidgetIds(this)
        txtActiveWidgets.text = when (activeIds.size) {
            0 -> "No widgets placed on home screen yet."
            1 -> "1 active widget on your home screen."
            else -> "${activeIds.size} active widgets on your home screen."
        }
    }

    private fun requestPinWidget() {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, MonthCalendarWidgetProvider::class.java)
        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            appWidgetManager.requestPinAppWidget(provider, null, null)
        } else {
            Toast.makeText(
                this,
                "Long-press your home screen → Widgets → Month and today",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun openCustomization() {
        val activeIds = MonthCalendarWidgetProvider.getActiveWidgetIds(this)
        when {
            activeIds.isEmpty() -> {
                startActivity(Intent(this, WidgetConfigActivity::class.java))
            }
            activeIds.size == 1 -> {
                val intent = Intent(this, WidgetConfigActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, activeIds[0])
                }
                startActivity(intent)
            }
            else -> {
                val labels = Array(activeIds.size + 1) { index ->
                    if (index == 0) "All Widgets (Apply to all)"
                    else "Widget #$index (ID ${activeIds[index - 1]})"
                }
                MaterialAlertDialogBuilder(this)
                    .setTitle("Choose Widget to Customize")
                    .setItems(labels) { _, which ->
                        val intent = Intent(this, WidgetConfigActivity::class.java)
                        if (which > 0) {
                            intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, activeIds[which - 1])
                        }
                        startActivity(intent)
                    }
                    .show()
            }
        }
    }
}
