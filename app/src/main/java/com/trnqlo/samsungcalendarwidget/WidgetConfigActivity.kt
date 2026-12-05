package com.trnqlo.samsungcalendarwidget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class WidgetConfigActivity : AppCompatActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var currentConfig: WidgetConfig = WidgetConfig()

    private lateinit var livePreviewContainer: FrameLayout
    private var previewRoot: View? = null
    private var inflatedPreviewLayoutMode: Int = -1

    private lateinit var layoutToggleGroup: MaterialButtonToggleGroup
    private lateinit var txtLayoutDescription: TextView
    private lateinit var themeToggleGroup: MaterialButtonToggleGroup
    private lateinit var sliderTransparency: Slider
    private lateinit var txtTransparencyValue: TextView
    private lateinit var sliderCornerRadius: Slider
    private lateinit var txtCornerRadiusValue: TextView
    private lateinit var sliderNumberSize: Slider
    private lateinit var txtNumberSizeValue: TextView
    private lateinit var btnResetNumberSize: MaterialButton
    private lateinit var switchRedSunday: MaterialSwitch
    private lateinit var switchBlueSaturday: MaterialSwitch
    private lateinit var switchWeekMonday: MaterialSwitch
    private lateinit var rowUpcomingIfEmpty: View
    private lateinit var switchUpcomingIfEmpty: MaterialSwitch
    private lateinit var txtCalendarStatus: TextView
    private lateinit var syncIntervalToggleGroup: MaterialButtonToggleGroup
    private lateinit var txtSyncIntervalDescription: TextView
    private lateinit var btnSelectCalendars: MaterialButton
    private lateinit var btnSyncNow: MaterialButton

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        updateCalendarStatusText()
        renderLivePreview()
        if (granted) {
            Toast.makeText(this, "Calendar permission granted", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                this,
                "Calendar permission is needed to sync Google Calendar events",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_widget_config)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val loadId = if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            val activeIds = MonthCalendarWidgetProvider.getActiveWidgetIds(this)
            if (activeIds.size == 1) activeIds[0] else WidgetPrefs.DEFAULT_WIDGET_ID
        } else {
            appWidgetId
        }
        currentConfig = WidgetPrefs.load(this, loadId)

        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            if (!WidgetPrefs.hasWidgetConfig(this, appWidgetId)) {
                WidgetPrefs.save(this, appWidgetId, currentConfig)
                MonthCalendarWidgetProvider.updateWidget(
                    this,
                    AppWidgetManager.getInstance(this),
                    appWidgetId
                )
            }
            // Never leave the launcher in a pending-config state if the user exits via Back/Home
            setResult(
                RESULT_OK,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            )
        } else {
            setResult(RESULT_CANCELED)
        }

        bindViews()
        populateInitialControls()
        setupListeners()
        updateCalendarStatusText()
        renderLivePreview()

        if (!CalendarRepository.hasCalendarPermission(this)) {
            requestPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        }
    }

    private fun bindViews() {
        livePreviewContainer = findViewById(R.id.live_preview_container)
        layoutToggleGroup = findViewById(R.id.layout_toggle_group)
        txtLayoutDescription = findViewById(R.id.txt_layout_description)
        themeToggleGroup = findViewById(R.id.theme_toggle_group)
        sliderTransparency = findViewById(R.id.slider_transparency)
        txtTransparencyValue = findViewById(R.id.txt_transparency_value)
        sliderCornerRadius = findViewById(R.id.slider_corner_radius)
        txtCornerRadiusValue = findViewById(R.id.txt_corner_radius_value)
        sliderNumberSize = findViewById(R.id.slider_number_size)
        txtNumberSizeValue = findViewById(R.id.txt_number_size_value)
        btnResetNumberSize = findViewById(R.id.btn_reset_number_size)
        switchRedSunday = findViewById(R.id.switch_red_sunday)
        switchBlueSaturday = findViewById(R.id.switch_blue_saturday)
        switchWeekMonday = findViewById(R.id.switch_week_monday)
        rowUpcomingIfEmpty = findViewById(R.id.row_upcoming_if_empty)
        switchUpcomingIfEmpty = findViewById(R.id.switch_upcoming_if_empty)
        txtCalendarStatus = findViewById(R.id.txt_calendar_status)
        syncIntervalToggleGroup = findViewById(R.id.sync_interval_toggle_group)
        txtSyncIntervalDescription = findViewById(R.id.txt_sync_interval_description)
        btnSelectCalendars = findViewById(R.id.btn_select_calendars)
        btnSyncNow = findViewById(R.id.btn_sync_now)
    }

    private fun populateInitialControls() {
        val checkedLayoutId = when (currentConfig.layoutMode) {
            WidgetPrefs.LAYOUT_EVENTS_LEFT -> R.id.btn_layout_events_left
            WidgetPrefs.LAYOUT_DUAL_MONTH -> R.id.btn_layout_dual_month
            else -> R.id.btn_layout_cal_left
        }
        layoutToggleGroup.check(checkedLayoutId)
        updateLayoutModeUi(currentConfig.layoutMode)

        val checkedThemeId = when (currentConfig.themeMode) {
            WidgetPrefs.THEME_LIGHT -> R.id.btn_theme_light
            WidgetPrefs.THEME_SYSTEM -> R.id.btn_theme_system
            else -> R.id.btn_theme_dark
        }
        themeToggleGroup.check(checkedThemeId)

        // Opacity slider: 0% (left) = fully transparent, 100% (right) = fully solid
        val snappedOpacity = ((currentConfig.opacityPercent / 5) * 5).coerceIn(0, 100)
        sliderTransparency.value = snappedOpacity.toFloat()
        txtTransparencyValue.text = "${snappedOpacity}%"

        val snappedRadius = ((currentConfig.cornerRadiusDp / 2) * 2).coerceIn(0, 36)
        sliderCornerRadius.value = snappedRadius.toFloat()
        txtCornerRadiusValue.text = "${snappedRadius} dp"

        val snappedSize = ((currentConfig.dayNumberSizeSp * 2f).toInt() / 2f).coerceIn(8f, 18f)
        sliderNumberSize.value = snappedSize
        txtNumberSizeValue.text = String.format(Locale.US, "%.1f sp", snappedSize)

        switchRedSunday.isChecked = currentConfig.redSunday
        switchBlueSaturday.isChecked = currentConfig.blueSaturday
        switchWeekMonday.isChecked = currentConfig.weekStartsMonday
        switchUpcomingIfEmpty.isChecked = currentConfig.showUpcomingIfEmpty

        val syncMinutes = WidgetPrefs.getSyncIntervalMinutes(this)
        val checkedSyncId = when (syncMinutes) {
            WidgetPrefs.SYNC_INTERVAL_OFF -> R.id.btn_sync_off
            WidgetPrefs.SYNC_INTERVAL_30_MIN -> R.id.btn_sync_30m
            WidgetPrefs.SYNC_INTERVAL_60_MIN -> R.id.btn_sync_60m
            WidgetPrefs.SYNC_INTERVAL_180_MIN -> R.id.btn_sync_180m
            else -> R.id.btn_sync_15m
        }
        syncIntervalToggleGroup.check(checkedSyncId)
        updateSyncIntervalDescription(syncMinutes)
    }

    private fun updateLayoutModeUi(layoutMode: Int) {
        txtLayoutDescription.text = when (layoutMode) {
            WidgetPrefs.LAYOUT_EVENTS_LEFT -> "Left: Events • Right: Monthly calendar"
            WidgetPrefs.LAYOUT_DUAL_MONTH -> "Current & next month side-by-side (no events)"
            else -> "Left: Monthly calendar • Right: Events"
        }
        rowUpcomingIfEmpty.visibility =
            if (layoutMode == WidgetPrefs.LAYOUT_DUAL_MONTH) View.GONE else View.VISIBLE
    }

    private fun setupListeners() {
        layoutToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val mode = when (checkedId) {
                R.id.btn_layout_events_left -> WidgetPrefs.LAYOUT_EVENTS_LEFT
                R.id.btn_layout_dual_month -> WidgetPrefs.LAYOUT_DUAL_MONTH
                else -> WidgetPrefs.LAYOUT_CALENDAR_LEFT
            }
            currentConfig = currentConfig.copy(layoutMode = mode)
            updateLayoutModeUi(mode)
            renderLivePreview()
            liveApplyToPlacedWidgets()
        }

        themeToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val mode = when (checkedId) {
                R.id.btn_theme_light -> WidgetPrefs.THEME_LIGHT
                R.id.btn_theme_system -> WidgetPrefs.THEME_SYSTEM
                else -> WidgetPrefs.THEME_DARK
            }
            currentConfig = currentConfig.copy(themeMode = mode)
            renderLivePreview()
            liveApplyToPlacedWidgets()
        }

        val liveTouchApply = object : Slider.OnSliderTouchListener {
            override fun onStartTrackingTouch(slider: Slider) {}
            override fun onStopTrackingTouch(slider: Slider) {
                liveApplyToPlacedWidgets()
            }
        }

        // Left (0%) = fully transparent, Right (100%) = solid
        sliderTransparency.addOnChangeListener { _, value, fromUser ->
            val opacityPct = value.toInt()
            txtTransparencyValue.text = "${opacityPct}%"
            currentConfig = currentConfig.copy(transparencyPercent = (100 - opacityPct).coerceIn(0, 100))
            renderLivePreview()
            if (fromUser) liveApplyToPlacedWidgets()
        }
        sliderTransparency.addOnSliderTouchListener(liveTouchApply)

        sliderCornerRadius.addOnChangeListener { _, value, fromUser ->
            val radiusDp = value.toInt()
            txtCornerRadiusValue.text = "${radiusDp} dp"
            currentConfig = currentConfig.copy(cornerRadiusDp = radiusDp)
            renderLivePreview()
            if (fromUser) liveApplyToPlacedWidgets()
        }
        sliderCornerRadius.addOnSliderTouchListener(liveTouchApply)

        sliderNumberSize.addOnChangeListener { _, value, fromUser ->
            txtNumberSizeValue.text = String.format(Locale.US, "%.1f sp", value)
            currentConfig = currentConfig.copy(dayNumberSizeSp = value)
            renderLivePreview()
            if (fromUser) liveApplyToPlacedWidgets()
        }
        sliderNumberSize.addOnSliderTouchListener(liveTouchApply)

        btnResetNumberSize.setOnClickListener {
            val defaultSize = WidgetPrefs.DEFAULT_DAY_NUMBER_SIZE_SP
            sliderNumberSize.value = defaultSize
            txtNumberSizeValue.text = String.format(Locale.US, "%.1f sp", defaultSize)
            currentConfig = currentConfig.copy(dayNumberSizeSp = defaultSize)
            renderLivePreview()
            liveApplyToPlacedWidgets()
        }

        switchRedSunday.setOnCheckedChangeListener { _, isChecked ->
            currentConfig = currentConfig.copy(redSunday = isChecked)
            renderLivePreview()
            liveApplyToPlacedWidgets()
        }

        switchBlueSaturday.setOnCheckedChangeListener { _, isChecked ->
            currentConfig = currentConfig.copy(blueSaturday = isChecked)
            renderLivePreview()
            liveApplyToPlacedWidgets()
        }

        switchWeekMonday.setOnCheckedChangeListener { _, isChecked ->
            currentConfig = currentConfig.copy(weekStartsMonday = isChecked)
            renderLivePreview()
            liveApplyToPlacedWidgets()
        }

        switchUpcomingIfEmpty.setOnCheckedChangeListener { _, isChecked ->
            currentConfig = currentConfig.copy(showUpcomingIfEmpty = isChecked)
            renderLivePreview()
            liveApplyToPlacedWidgets()
        }

        btnSelectCalendars.setOnClickListener {
            if (!CalendarRepository.hasCalendarPermission(this)) {
                requestPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
            } else {
                showCalendarPickerDialog()
            }
        }

        syncIntervalToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val minutes = when (checkedId) {
                R.id.btn_sync_off -> WidgetPrefs.SYNC_INTERVAL_OFF
                R.id.btn_sync_30m -> WidgetPrefs.SYNC_INTERVAL_30_MIN
                R.id.btn_sync_60m -> WidgetPrefs.SYNC_INTERVAL_60_MIN
                R.id.btn_sync_180m -> WidgetPrefs.SYNC_INTERVAL_180_MIN
                else -> WidgetPrefs.SYNC_INTERVAL_15_MIN
            }
            WidgetPrefs.setSyncIntervalMinutes(this, minutes)
            updateSyncIntervalDescription(minutes)
            MonthCalendarWidgetProvider.schedulePeriodicSync(this)
        }

        btnSyncNow.setOnClickListener {
            if (!CalendarRepository.hasCalendarPermission(this)) {
                requestPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                return@setOnClickListener
            }
            WidgetPrefs.setLastSyncMillis(this)
            MonthCalendarWidgetProvider.updateAllWidgets(this)
            MonthCalendarWidgetProvider.schedulePeriodicSync(this)
            updateCalendarStatusText()
            renderLivePreview()
            Toast.makeText(this, getString(R.string.calendar_synced_toast), Toast.LENGTH_SHORT).show()
        }

        val saveClick = View.OnClickListener { saveAndFinish() }
        findViewById<MaterialButton>(R.id.btn_save_top).setOnClickListener(saveClick)
        findViewById<MaterialButton>(R.id.btn_save_bottom).setOnClickListener(saveClick)
    }

    private fun updateSyncIntervalDescription(minutes: Int) {
        txtSyncIntervalDescription.text = when (minutes) {
            WidgetPrefs.SYNC_INTERVAL_OFF -> "Manual sync only (tap Sync Now or ↻ on widget)"
            WidgetPrefs.SYNC_INTERVAL_30_MIN -> "Checks every 30 min & watches Google Calendar for instant changes"
            WidgetPrefs.SYNC_INTERVAL_60_MIN -> "Checks every 1 hour & watches Google Calendar for instant changes"
            WidgetPrefs.SYNC_INTERVAL_180_MIN -> "Checks every 3 hours & watches Google Calendar for instant changes"
            else -> "Checks every 15 min & watches Google Calendar for instant changes"
        }
    }

    private fun updateCalendarStatusText() {
        if (!CalendarRepository.hasCalendarPermission(this)) {
            txtCalendarStatus.text = "Calendar permission not granted yet. Tap below to allow Google Calendar sync."
            btnSelectCalendars.text = "Grant Permission"
            return
        }

        btnSelectCalendars.text = getString(R.string.select_calendars_short)
        val selected = currentConfig.selectedCalendarIds
        val calendars = CalendarRepository.getCalendars(this)
        val baseStatus = when {
            calendars.isEmpty() -> "No synced calendars found. Ensure Google Calendar is signed in."
            selected == null -> "All synced calendars (${calendars.count { it.isVisible }} visible)"
            selected.isEmpty() -> "No calendars selected"
            else -> "${selected.size} of ${calendars.size} calendars selected"
        }
        val lastSyncMillis = WidgetPrefs.getLastSyncMillis(this)
        txtCalendarStatus.text = if (lastSyncMillis > 0L) {
            val pattern = if (DateFormat.is24HourFormat(this)) "HH:mm" else "h:mm a"
            val timeStr = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(lastSyncMillis))
            "$baseStatus · Last synced: $timeStr"
        } else {
            baseStatus
        }
    }

    private fun showCalendarPickerDialog() {
        val calendars = CalendarRepository.getCalendars(this)
        if (calendars.isEmpty()) {
            Toast.makeText(
                this,
                "No calendars found. Open Google Calendar and make sure sync is enabled.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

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
                currentConfig = currentConfig.copy(selectedCalendarIds = null)
                updateCalendarStatusText()
                renderLivePreview()
                liveApplyToPlacedWidgets()
            }
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Done") { _, _ ->
                val chosenIds = mutableSetOf<Long>()
                for (i in calendars.indices) {
                    if (checked[i]) chosenIds.add(calendars[i].id)
                }
                currentConfig = currentConfig.copy(selectedCalendarIds = chosenIds)
                updateCalendarStatusText()
                renderLivePreview()
                liveApplyToPlacedWidgets()
            }
            .show()
    }

    private fun renderLivePreview() {
        if (previewRoot == null || inflatedPreviewLayoutMode != currentConfig.layoutMode) {
            val layoutRes = when (currentConfig.layoutMode) {
                WidgetPrefs.LAYOUT_EVENTS_LEFT -> R.layout.widget_month_calendar_events_left
                WidgetPrefs.LAYOUT_DUAL_MONTH -> R.layout.widget_month_calendar_dual
                else -> R.layout.widget_month_calendar
            }
            livePreviewContainer.removeAllViews()
            previewRoot = LayoutInflater.from(this).inflate(layoutRes, livePreviewContainer, false)
            livePreviewContainer.addView(previewRoot)
            inflatedPreviewLayoutMode = currentConfig.layoutMode
        }

        val root = previewRoot ?: return
        val isDark = currentConfig.isDarkTheme(this)
        val bgColor = ContextCompat.getColor(
            this,
            if (isDark) R.color.widget_bg_dark else R.color.widget_bg_light
        )
        val primaryText = ContextCompat.getColor(
            this,
            if (isDark) R.color.text_primary_dark else R.color.text_primary_light
        )
        val secondaryText = ContextCompat.getColor(
            this,
            if (isDark) R.color.text_secondary_dark else R.color.text_secondary_light
        )
        val sundayRed = ContextCompat.getColor(
            this,
            if (isDark) R.color.sunday_red_dark else R.color.sunday_red_light
        )
        val saturdayBlue = ContextCompat.getColor(
            this,
            if (isDark) R.color.saturday_blue_dark else R.color.saturday_blue_light
        )
        val todayTextColor = ContextCompat.getColor(
            this,
            if (isDark) R.color.text_primary_light else R.color.text_primary_dark
        )
        val timelineColor = ContextCompat.getColor(
            this,
            if (isDark) R.color.timeline_dark else R.color.timeline_light
        )

        val density = resources.displayMetrics.density
        val bgDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = currentConfig.cornerRadiusDp * density
            setColor(
                Color.argb(
                    currentConfig.backgroundAlpha255(),
                    Color.red(bgColor),
                    Color.green(bgColor),
                    Color.blue(bgColor)
                )
            )
        }
        root.findViewById<ImageView>(R.id.widget_bg).apply {
            clearColorFilter()
            imageAlpha = 255
            setImageDrawable(bgDrawable)
        }

        root.findViewById<ImageView>(R.id.btn_prev_month).setColorFilter(secondaryText, PorterDuff.Mode.SRC_IN)
        root.findViewById<ImageView>(R.id.btn_next_month).setColorFilter(secondaryText, PorterDuff.Mode.SRC_IN)
        root.findViewById<ImageView>(R.id.btn_refresh).apply {
            setColorFilter(secondaryText, PorterDuff.Mode.SRC_IN)
            alpha = 0.55f
        }
        root.findViewById<ImageView>(R.id.btn_settings).apply {
            setColorFilter(secondaryText, PorterDuff.Mode.SRC_IN)
            alpha = 0.55f
        }

        val now = Calendar.getInstance()
        val todayYear = now.get(Calendar.YEAR)
        val todayMonth = now.get(Calendar.MONTH)
        val todayDay = now.get(Calendar.DAY_OF_MONTH)

        renderPreviewMonthGrid(
            root = root,
            targetYear = todayYear,
            targetMonth = todayMonth,
            todayYear = todayYear,
            todayMonth = todayMonth,
            todayDay = todayDay,
            isDark = isDark,
            primaryText = primaryText,
            sundayRed = sundayRed,
            saturdayBlue = saturdayBlue,
            todayTextColor = todayTextColor,
            monthTitleId = R.id.month_title,
            dowIds = WidgetRenderer.DOW_IDS,
            weekRow5Id = R.id.week_row_5,
            dayIds = WidgetRenderer.DAY_IDS,
            dayDotIds = WidgetRenderer.DAY_DOT_IDS
        )

        root.findViewById<ImageView>(R.id.timeline_line).setBackgroundColor(timelineColor)

        if (currentConfig.layoutMode == WidgetPrefs.LAYOUT_DUAL_MONTH) {
            val nextCal = Calendar.getInstance().apply {
                set(todayYear, todayMonth, 1, 12, 0, 0)
                add(Calendar.MONTH, 1)
            }
            renderPreviewMonthGrid(
                root = root,
                targetYear = nextCal.get(Calendar.YEAR),
                targetMonth = nextCal.get(Calendar.MONTH),
                todayYear = todayYear,
                todayMonth = todayMonth,
                todayDay = todayDay,
                isDark = isDark,
                primaryText = primaryText,
                sundayRed = sundayRed,
                saturdayBlue = saturdayBlue,
                todayTextColor = todayTextColor,
                monthTitleId = R.id.month_title_2,
                dowIds = WidgetRenderer.DOW2_IDS,
                weekRow5Id = R.id.week2_row_5,
                dayIds = WidgetRenderer.DAY2_IDS,
                dayDotIds = WidgetRenderer.DAY2_DOT_IDS
            )
        } else {
            root.findViewById<TextView>(R.id.selected_date_header).apply {
                visibility = View.VISIBLE
                text = WidgetRenderer.formatOrdinalDayMonth(todayYear, todayMonth, todayDay, todayYear)
                setTextColor(primaryText)
            }

            val realEvents = CalendarRepository.getEventsForWidget(this, currentConfig)
            val previewEvents = if (realEvents.isNotEmpty()) {
                realEvents
            } else {
                listOf(
                    CalendarEventItem(1, "My birthday", "All day", 0xFF4E8DF5.toInt(), true, 0),
                    CalendarEventItem(2, "Exercise", "1:00 PM - 2:00 PM", 0xFFEF5350.toInt(), false, 1),
                    CalendarEventItem(3, "Meeting", "5:00 PM - 6:00 PM", 0xFF9CCC65.toInt(), false, 2)
                )
            }

            val listView = root.findViewById<ListView>(R.id.events_list)
            val emptyView = root.findViewById<TextView>(R.id.empty_events_view)
            emptyView.visibility = View.GONE
            listView.adapter = PreviewEventsAdapter(previewEvents, primaryText, secondaryText)
        }
    }

    private fun renderPreviewMonthGrid(
        root: View,
        targetYear: Int,
        targetMonth: Int,
        todayYear: Int,
        todayMonth: Int,
        todayDay: Int,
        isDark: Boolean,
        primaryText: Int,
        sundayRed: Int,
        saturdayBlue: Int,
        todayTextColor: Int,
        monthTitleId: Int,
        dowIds: IntArray,
        weekRow5Id: Int,
        dayIds: IntArray,
        dayDotIds: IntArray
    ) {
        val monthTitle = root.findViewById<TextView>(monthTitleId)
        monthTitle.text = WidgetRenderer.formatMonthHeader(targetYear, targetMonth, todayYear)
        monthTitle.setTextColor(primaryText)
        monthTitle.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            (currentConfig.dayNumberSizeSp + 3.5f).coerceIn(11.5f, 19f)
        )

        val dowLabels = if (currentConfig.weekStartsMonday) {
            arrayOf("M", "T", "W", "T", "F", "S", "S")
        } else {
            arrayOf("S", "M", "T", "W", "T", "F", "S")
        }
        val sundayCol = if (currentConfig.weekStartsMonday) 6 else 0
        val saturdayCol = if (currentConfig.weekStartsMonday) 5 else 6
        val dowSizeSp = (currentConfig.dayNumberSizeSp * 0.88f).coerceIn(7.5f, 15f)

        for (col in 0..6) {
            val tv = root.findViewById<TextView>(dowIds[col])
            tv.text = dowLabels[col]
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, dowSizeSp)
            val color = when {
                col == sundayCol && currentConfig.redSunday -> sundayRed
                col == saturdayCol && currentConfig.blueSaturday -> saturdayBlue
                else -> primaryText
            }
            tv.setTextColor(color)
        }

        val monthCal = Calendar.getInstance().apply { set(targetYear, targetMonth, 1, 12, 0, 0) }
        val firstDow = monthCal.get(Calendar.DAY_OF_WEEK)
        val startOffset = if (currentConfig.weekStartsMonday) (firstDow + 5) % 7 else firstDow - 1
        val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalCellsNeeded = startOffset + daysInMonth

        root.findViewById<View>(weekRow5Id).visibility =
            if (totalCellsNeeded > 35) View.VISIBLE else View.GONE

        val realEventDays = CalendarRepository.getEventDaysForMonth(this, currentConfig, targetYear, targetMonth)
        val eventDays = if (realEventDays.isNotEmpty()) {
            realEventDays
        } else {
            mapOf(
                5 to 0xFF4E8DF5.toInt(),
                12 to 0xFFEF5350.toInt(),
                15 to 0xFF9CCC65.toInt(),
                22 to 0xFF4E8DF5.toInt()
            )
        }
        val isCurrentRealMonth = (targetYear == todayYear && targetMonth == todayMonth)

        for (i in 0 until 42) {
            val tv = root.findViewById<TextView>(dayIds[i])
            val dotView = root.findViewById<ImageView>(dayDotIds[i])
            val dayNum = i - startOffset + 1
            val col = i % 7
            val isSunday = col == sundayCol
            val isSaturday = col == saturdayCol

            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, currentConfig.dayNumberSizeSp)

            if (dayNum in 1..daysInMonth) {
                tv.text = dayNum.toString()
                tv.setTypeface(null, Typeface.BOLD)
                if (isCurrentRealMonth && dayNum == todayDay) {
                    when {
                        isSunday && currentConfig.redSunday -> {
                            tv.setBackgroundResource(R.drawable.bg_today_red)
                            tv.setTextColor(0xFFFFFFFF.toInt())
                        }
                        isSaturday && currentConfig.blueSaturday -> {
                            tv.setBackgroundResource(R.drawable.bg_today_blue)
                            tv.setTextColor(0xFFFFFFFF.toInt())
                        }
                        else -> {
                            tv.setBackgroundResource(
                                if (isDark) R.drawable.bg_today_dark else R.drawable.bg_today_light
                            )
                            tv.setTextColor(todayTextColor)
                        }
                    }
                } else {
                    tv.background = null
                    val color = when {
                        isSunday && currentConfig.redSunday -> sundayRed
                        isSaturday && currentConfig.blueSaturday -> saturdayBlue
                        else -> primaryText
                    }
                    tv.setTextColor(color)
                }

                val dotColor = eventDays[dayNum]
                if (dotColor != null) {
                    dotView.visibility = View.VISIBLE
                    dotView.setColorFilter(dotColor, PorterDuff.Mode.SRC_IN)
                } else {
                    dotView.visibility = View.INVISIBLE
                }
            } else {
                tv.text = ""
                tv.background = null
                dotView.visibility = View.INVISIBLE
            }
        }
    }

    private fun liveApplyToPlacedWidgets() {
        val activeIds = MonthCalendarWidgetProvider.getActiveWidgetIds(this)
        if (activeIds.isEmpty()) return
        val liveConfig = buildCurrentConfigFromControls()
        currentConfig = liveConfig
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID && activeIds.contains(appWidgetId)) {
            WidgetPrefs.save(this, appWidgetId, liveConfig)
            WidgetPrefs.save(this, WidgetPrefs.DEFAULT_WIDGET_ID, liveConfig)
            MonthCalendarWidgetProvider.updateWidget(this, AppWidgetManager.getInstance(this), appWidgetId)
        } else {
            WidgetPrefs.save(this, WidgetPrefs.DEFAULT_WIDGET_ID, liveConfig)
            for (id in activeIds) {
                WidgetPrefs.save(this, id, liveConfig)
            }
            MonthCalendarWidgetProvider.updateAllWidgets(this)
        }
    }

    private fun buildCurrentConfigFromControls(): WidgetConfig {
        val selectedLayout = when (layoutToggleGroup.checkedButtonId) {
            R.id.btn_layout_events_left -> WidgetPrefs.LAYOUT_EVENTS_LEFT
            R.id.btn_layout_dual_month -> WidgetPrefs.LAYOUT_DUAL_MONTH
            else -> WidgetPrefs.LAYOUT_CALENDAR_LEFT
        }
        val selectedTheme = when (themeToggleGroup.checkedButtonId) {
            R.id.btn_theme_light -> WidgetPrefs.THEME_LIGHT
            R.id.btn_theme_system -> WidgetPrefs.THEME_SYSTEM
            else -> WidgetPrefs.THEME_DARK
        }
        return currentConfig.copy(
            layoutMode = selectedLayout,
            themeMode = selectedTheme,
            transparencyPercent = (100 - sliderTransparency.value.toInt()).coerceIn(0, 100),
            cornerRadiusDp = sliderCornerRadius.value.toInt().coerceIn(0, 36),
            dayNumberSizeSp = sliderNumberSize.value.coerceIn(8f, 18f),
            redSunday = switchRedSunday.isChecked,
            blueSaturday = switchBlueSaturday.isChecked,
            weekStartsMonday = switchWeekMonday.isChecked,
            showUpcomingIfEmpty = switchUpcomingIfEmpty.isChecked
        )
    }

    private fun saveAndFinish() {
        val finalConfig = buildCurrentConfigFromControls()
        currentConfig = finalConfig

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetPrefs.save(this, WidgetPrefs.DEFAULT_WIDGET_ID, finalConfig)
            val activeIds = MonthCalendarWidgetProvider.getActiveWidgetIds(this)
            for (id in activeIds) {
                WidgetPrefs.save(this, id, finalConfig)
            }
            MonthCalendarWidgetProvider.updateAllWidgets(this)
            MonthCalendarWidgetProvider.scheduleMidnightUpdate(this)
            MonthCalendarWidgetProvider.schedulePeriodicSync(this)
            Toast.makeText(this, "Settings saved & applied", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        WidgetPrefs.save(this, appWidgetId, finalConfig)
        WidgetPrefs.save(this, WidgetPrefs.DEFAULT_WIDGET_ID, finalConfig)

        val appWidgetManager = AppWidgetManager.getInstance(this)
        MonthCalendarWidgetProvider.updateWidget(this, appWidgetManager, appWidgetId)
        MonthCalendarWidgetProvider.scheduleMidnightUpdate(this)
        MonthCalendarWidgetProvider.schedulePeriodicSync(this)

        val resultIntent = Intent().apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        setResult(RESULT_OK, resultIntent)
        finish()
    }

    private inner class PreviewEventsAdapter(
        private val items: List<CalendarEventItem>,
        private val primaryText: Int,
        private val secondaryText: Int
    ) : BaseAdapter() {
        private val typeEvent = 0
        private val typeAddEvent = 1

        override fun getViewTypeCount(): Int = 2
        override fun getItemViewType(position: Int): Int {
            return if (position == items.size) typeAddEvent else typeEvent
        }

        override fun getCount(): Int = if (items.isEmpty()) 0 else items.size + 1
        override fun getItem(position: Int): Any = if (position == items.size) Unit else items[position]
        override fun getItemId(position: Int): Long =
            if (position == items.size) -100L else items[position].eventId

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            if (getItemViewType(position) == typeAddEvent) {
                val view = convertView ?: LayoutInflater.from(this@WidgetConfigActivity)
                    .inflate(R.layout.item_add_event, parent, false)
                view.findViewById<TextView>(R.id.add_event_label).apply {
                    text = getString(R.string.add_event)
                    setTextColor(secondaryText)
                }
                view.findViewById<ImageView>(R.id.add_event_icon).apply {
                    setColorFilter(secondaryText, PorterDuff.Mode.SRC_IN)
                    alpha = 0.78f
                }
                return view
            }

            val view = convertView ?: LayoutInflater.from(this@WidgetConfigActivity)
                .inflate(R.layout.item_event, parent, false)
            val item = items[position]
            view.findViewById<TextView>(R.id.event_title).apply {
                text = item.title
                setTextColor(primaryText)
            }
            view.findViewById<TextView>(R.id.event_time).apply {
                text = item.timeLabel
                setTextColor(secondaryText)
            }
            view.findViewById<ImageView>(R.id.event_dot).setColorFilter(item.color, PorterDuff.Mode.SRC_IN)
            return view
        }
    }
}
