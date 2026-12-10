package com.trnqlo85.monthcalendar.widget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class WidgetConfigActivity : AppCompatActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var currentConfig: WidgetConfig = WidgetConfig()

    private lateinit var previewPinnedSection: View
    private lateinit var previewPinnedDivider: View
    private lateinit var previewFrameContainer: FrameLayout
    private lateinit var livePreviewContainer: FrameLayout
    private var previewRoot: View? = null
    private var inflatedPreviewLayoutMode: Int = -1
    private var isPreviewVisible: Boolean = true
    private var cachedPreviewEvents: List<CalendarEventItem>? = null
    private val cachedPreviewEventDays = mutableMapOf<String, Map<Int, Int>>()

    private lateinit var btnBack: ImageButton
    private lateinit var btnTogglePreview: TextView
    private lateinit var cardAddWidgetBanner: View
    private lateinit var btnAddWidgetBanner: MaterialButton
    private lateinit var btnResetLayout: TextView
    private lateinit var layoutButtons: Map<Int, TextView>
    private lateinit var txtLayoutDescription: TextView
    private lateinit var btnResetAppearance: TextView
    private lateinit var themeButtons: Map<Int, TextView>
    private lateinit var sliderTransparency: Slider
    private lateinit var txtTransparencyValue: TextView
    private lateinit var btnOpacityMinus: TextView
    private lateinit var btnOpacityPlus: TextView
    private lateinit var sliderCornerRadius: Slider
    private lateinit var txtCornerRadiusValue: TextView
    private lateinit var btnRadiusMinus: TextView
    private lateinit var btnRadiusPlus: TextView
    private lateinit var sliderNumberSize: Slider
    private lateinit var txtNumberSizeValue: TextView
    private lateinit var btnResetNumberSize: TextView
    private lateinit var btnSizeMinus: TextView
    private lateinit var btnSizePlus: TextView
    private lateinit var switchRedSunday: MaterialSwitch
    private lateinit var switchBlueSaturday: MaterialSwitch
    private lateinit var switchWeekMonday: MaterialSwitch
    private lateinit var switchShowEventDots: MaterialSwitch
    private lateinit var rowUpcomingIfEmpty: View
    private lateinit var switchUpcomingIfEmpty: MaterialSwitch
    private lateinit var txtCalendarStatus: TextView
    private lateinit var syncIntervalButtons: Map<Int, TextView>
    private lateinit var txtSyncIntervalDescription: TextView
    private lateinit var btnSyncNow: MaterialButton
    private lateinit var txtAppVersion: TextView
    private lateinit var btnCheckUpdates: MaterialButton

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        invalidatePreviewCache()
        updateCalendarStatusText()
        renderLivePreview()
        livePreviewContainer.post { renderLivePreview() }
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
        livePreviewContainer.post { renderLivePreview() }

        if (!CalendarRepository.hasCalendarPermission(this)) {
            requestPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        }
    }

    override fun onResume() {
        super.onResume()
        invalidatePreviewCache()
        val activeIds = MonthCalendarWidgetProvider.getActiveWidgetIds(this)
        cardAddWidgetBanner.visibility = if (activeIds.isEmpty()) View.VISIBLE else View.GONE
        updateCalendarStatusText()
    }

    private fun invalidatePreviewCache() {
        cachedPreviewEvents = null
        cachedPreviewEventDays.clear()
    }

    private fun bindViews() {
        btnBack = findViewById(R.id.btn_back)
        btnTogglePreview = findViewById(R.id.btn_toggle_preview)
        previewPinnedSection = findViewById(R.id.preview_pinned_section)
        previewPinnedDivider = findViewById(R.id.preview_pinned_divider)
        cardAddWidgetBanner = findViewById(R.id.card_add_widget_banner)
        btnAddWidgetBanner = findViewById(R.id.btn_add_widget_banner)
        previewFrameContainer = findViewById(R.id.preview_frame_container)
        livePreviewContainer = findViewById(R.id.live_preview_container)
        btnResetLayout = findViewById(R.id.btn_reset_layout)
        layoutButtons = mapOf(
            WidgetPrefs.LAYOUT_CALENDAR_LEFT to findViewById(R.id.btn_layout_cal_left),
            WidgetPrefs.LAYOUT_EVENTS_LEFT to findViewById(R.id.btn_layout_events_left),
            WidgetPrefs.LAYOUT_DUAL_MONTH to findViewById(R.id.btn_layout_dual_month)
        )
        txtLayoutDescription = findViewById(R.id.txt_layout_description)
        btnResetAppearance = findViewById(R.id.btn_reset_appearance)
        themeButtons = mapOf(
            WidgetPrefs.THEME_DARK to findViewById(R.id.btn_theme_dark),
            WidgetPrefs.THEME_LIGHT to findViewById(R.id.btn_theme_light),
            WidgetPrefs.THEME_SYSTEM to findViewById(R.id.btn_theme_system)
        )
        sliderTransparency = findViewById(R.id.slider_transparency)
        txtTransparencyValue = findViewById(R.id.txt_transparency_value)
        btnOpacityMinus = findViewById(R.id.btn_opacity_minus)
        btnOpacityPlus = findViewById(R.id.btn_opacity_plus)
        sliderCornerRadius = findViewById(R.id.slider_corner_radius)
        txtCornerRadiusValue = findViewById(R.id.txt_corner_radius_value)
        btnRadiusMinus = findViewById(R.id.btn_radius_minus)
        btnRadiusPlus = findViewById(R.id.btn_radius_plus)
        sliderNumberSize = findViewById(R.id.slider_number_size)
        txtNumberSizeValue = findViewById(R.id.txt_number_size_value)
        btnResetNumberSize = findViewById(R.id.btn_reset_number_size)
        btnSizeMinus = findViewById(R.id.btn_size_minus)
        btnSizePlus = findViewById(R.id.btn_size_plus)
        switchRedSunday = findViewById(R.id.switch_red_sunday)
        switchBlueSaturday = findViewById(R.id.switch_blue_saturday)
        switchWeekMonday = findViewById(R.id.switch_week_monday)
        switchShowEventDots = findViewById(R.id.switch_show_event_dots)
        rowUpcomingIfEmpty = findViewById(R.id.row_upcoming_if_empty)
        switchUpcomingIfEmpty = findViewById(R.id.switch_upcoming_if_empty)
        txtCalendarStatus = findViewById(R.id.txt_calendar_status)
        syncIntervalButtons = mapOf(
            WidgetPrefs.SYNC_INTERVAL_15_MIN to findViewById(R.id.btn_sync_15m),
            WidgetPrefs.SYNC_INTERVAL_30_MIN to findViewById(R.id.btn_sync_30m),
            WidgetPrefs.SYNC_INTERVAL_60_MIN to findViewById(R.id.btn_sync_60m),
            WidgetPrefs.SYNC_INTERVAL_180_MIN to findViewById(R.id.btn_sync_180m),
            WidgetPrefs.SYNC_INTERVAL_24_H to findViewById(R.id.btn_sync_24h),
            WidgetPrefs.SYNC_INTERVAL_OFF to findViewById(R.id.btn_sync_off)
        )
        txtSyncIntervalDescription = findViewById(R.id.txt_sync_interval_description)
        btnSyncNow = findViewById(R.id.btn_sync_now)
        txtAppVersion = findViewById(R.id.txt_app_version)
        btnCheckUpdates = findViewById(R.id.btn_check_updates)
    }

    private fun updateSegmentedSelection(
        buttons: Map<Int, TextView>,
        selectedKey: Int,
        activeBgRes: Int,
        activeTextColorRes: Int
    ) {
        val activeColor = ContextCompat.getColor(this, activeTextColorRes)
        val inactiveColor = ContextCompat.getColor(this, R.color.horizon_on_surface_variant)
        for ((key, button) in buttons) {
            if (key == selectedKey) {
                button.setBackgroundResource(activeBgRes)
                button.setTextColor(activeColor)
            } else {
                button.background = null
                button.setTextColor(inactiveColor)
            }
        }
    }

    private fun populateInitialControls() {
        updateSegmentedSelection(
            layoutButtons,
            currentConfig.layoutMode,
            R.drawable.bg_segmented_active_teal,
            R.color.horizon_primary
        )
        updateLayoutModeUi(currentConfig.layoutMode)

        updateSegmentedSelection(
            themeButtons,
            currentConfig.themeMode,
            R.drawable.bg_segmented_active_teal,
            R.color.horizon_primary
        )

        // Opacity slider: 0% (left) = fully transparent, 100% (right) = fully solid
        val snappedOpacity = ((currentConfig.opacityPercent / 5) * 5).coerceIn(0, 100)
        sliderTransparency.value = snappedOpacity.toFloat()
        txtTransparencyValue.text = "${snappedOpacity}%"

        val snappedRadius = ((currentConfig.cornerRadiusDp / 2) * 2).coerceIn(0, 36)
        sliderCornerRadius.value = snappedRadius.toFloat()
        txtCornerRadiusValue.text = "${snappedRadius} dp"

        val snappedSize = ((currentConfig.dayNumberSizeSp * 2f).toInt() / 2f)
            .coerceIn(WidgetPrefs.MIN_DAY_NUMBER_SIZE_SP, WidgetPrefs.MAX_DAY_NUMBER_SIZE_SP)
        sliderNumberSize.value = snappedSize
        txtNumberSizeValue.text = String.format(Locale.US, "%.1f sp", snappedSize)

        switchRedSunday.isChecked = currentConfig.redSunday
        switchBlueSaturday.isChecked = currentConfig.blueSaturday
        switchWeekMonday.isChecked = currentConfig.weekStartsMonday
        switchShowEventDots.isChecked = currentConfig.showEventDots
        switchUpcomingIfEmpty.isChecked = currentConfig.showUpcomingIfEmpty

        val syncMinutes = WidgetPrefs.getSyncIntervalMinutes(this)
        updateSegmentedSelection(
            syncIntervalButtons,
            syncMinutes,
            R.drawable.bg_segmented_active_coral,
            R.color.horizon_tertiary
        )
        updateSyncIntervalDescription(syncMinutes)

        val versionLabel = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.3"
        } catch (_: Exception) {
            "1.3"
        }
        txtAppVersion.text = "v$versionLabel"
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

    private fun stepSlider(slider: Slider, delta: Float) {
        val step = slider.stepSize
        val rawNext = (slider.value + delta).coerceIn(slider.valueFrom, slider.valueTo)
        val snapped = if (step > 0f) {
            val steps = ((rawNext - slider.valueFrom) / step).roundToInt()
            (slider.valueFrom + steps * step).coerceIn(slider.valueFrom, slider.valueTo)
        } else {
            rawNext
        }
        if (snapped != slider.value) {
            slider.value = snapped
            liveApplyToPlacedWidgets()
        }
    }

    private fun setupListeners() {
        btnBack.setOnClickListener {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_SHOW_SETUP, true)
                }
            )
        }

        btnTogglePreview.setOnClickListener {
            isPreviewVisible = !isPreviewVisible
            val vis = if (isPreviewVisible) View.VISIBLE else View.GONE
            previewPinnedSection.visibility = vis
            previewPinnedDivider.visibility = vis
            btnTogglePreview.text = if (isPreviewVisible) "Hide Preview" else "Show Preview"
        }

        btnAddWidgetBanner.setOnClickListener {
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

        for ((mode, button) in layoutButtons) {
            button.setOnClickListener {
                if (currentConfig.layoutMode == mode) return@setOnClickListener
                currentConfig = currentConfig.copy(layoutMode = mode)
                updateSegmentedSelection(
                    layoutButtons,
                    mode,
                    R.drawable.bg_segmented_active_teal,
                    R.color.horizon_primary
                )
                updateLayoutModeUi(mode)
                renderLivePreview()
                liveApplyToPlacedWidgets()
            }
        }

        btnResetLayout.setOnClickListener {
            val defaultLayout = WidgetPrefs.LAYOUT_CALENDAR_LEFT
            currentConfig = currentConfig.copy(layoutMode = defaultLayout)
            updateSegmentedSelection(
                layoutButtons,
                defaultLayout,
                R.drawable.bg_segmented_active_teal,
                R.color.horizon_primary
            )
            updateLayoutModeUi(defaultLayout)
            renderLivePreview()
            liveApplyToPlacedWidgets()
        }

        for ((mode, button) in themeButtons) {
            button.setOnClickListener {
                if (currentConfig.themeMode == mode) return@setOnClickListener
                currentConfig = currentConfig.copy(themeMode = mode)
                updateSegmentedSelection(
                    themeButtons,
                    mode,
                    R.drawable.bg_segmented_active_teal,
                    R.color.horizon_primary
                )
                renderLivePreview()
                liveApplyToPlacedWidgets()
            }
        }

        btnResetAppearance.setOnClickListener {
            val defaultTheme = WidgetPrefs.THEME_DARK
            val defaultOpacity = 75f
            val defaultRadius = WidgetPrefs.DEFAULT_CORNER_RADIUS_DP.toFloat()
            val defaultSize = WidgetPrefs.DEFAULT_DAY_NUMBER_SIZE_SP
            currentConfig = currentConfig.copy(
                themeMode = defaultTheme,
                transparencyPercent = 25,
                cornerRadiusDp = WidgetPrefs.DEFAULT_CORNER_RADIUS_DP,
                dayNumberSizeSp = defaultSize
            )
            updateSegmentedSelection(
                themeButtons,
                defaultTheme,
                R.drawable.bg_segmented_active_teal,
                R.color.horizon_primary
            )
            sliderTransparency.value = defaultOpacity
            sliderCornerRadius.value = defaultRadius
            sliderNumberSize.value = defaultSize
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
        btnOpacityMinus.setOnClickListener { stepSlider(sliderTransparency, -5f) }
        btnOpacityPlus.setOnClickListener { stepSlider(sliderTransparency, 5f) }

        sliderCornerRadius.addOnChangeListener { _, value, fromUser ->
            val radiusDp = value.toInt()
            txtCornerRadiusValue.text = "${radiusDp} dp"
            currentConfig = currentConfig.copy(cornerRadiusDp = radiusDp)
            renderLivePreview()
            if (fromUser) liveApplyToPlacedWidgets()
        }
        sliderCornerRadius.addOnSliderTouchListener(liveTouchApply)
        btnRadiusMinus.setOnClickListener { stepSlider(sliderCornerRadius, -2f) }
        btnRadiusPlus.setOnClickListener { stepSlider(sliderCornerRadius, 2f) }

        sliderNumberSize.addOnChangeListener { _, value, fromUser ->
            txtNumberSizeValue.text = String.format(Locale.US, "%.1f sp", value)
            currentConfig = currentConfig.copy(dayNumberSizeSp = value)
            renderLivePreview()
            if (fromUser) liveApplyToPlacedWidgets()
        }
        sliderNumberSize.addOnSliderTouchListener(liveTouchApply)
        btnSizeMinus.setOnClickListener { stepSlider(sliderNumberSize, -0.5f) }
        btnSizePlus.setOnClickListener { stepSlider(sliderNumberSize, 0.5f) }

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

        switchShowEventDots.setOnCheckedChangeListener { _, isChecked ->
            currentConfig = currentConfig.copy(showEventDots = isChecked)
            renderLivePreview()
            liveApplyToPlacedWidgets()
        }

        switchUpcomingIfEmpty.setOnCheckedChangeListener { _, isChecked ->
            currentConfig = currentConfig.copy(showUpcomingIfEmpty = isChecked)
            invalidatePreviewCache()
            renderLivePreview()
            liveApplyToPlacedWidgets()
        }

        for ((minutes, button) in syncIntervalButtons) {
            button.setOnClickListener {
                updateSegmentedSelection(
                    syncIntervalButtons,
                    minutes,
                    R.drawable.bg_segmented_active_coral,
                    R.color.horizon_tertiary
                )
                WidgetPrefs.setSyncIntervalMinutes(this, minutes)
                updateSyncIntervalDescription(minutes)
                MonthCalendarWidgetProvider.schedulePeriodicSync(this)
            }
        }

        btnSyncNow.setOnClickListener {
            if (!CalendarRepository.hasCalendarPermission(this)) {
                requestPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                return@setOnClickListener
            }
            WidgetPrefs.setLastSyncMillis(this)
            invalidatePreviewCache()
            MonthCalendarWidgetProvider.updateAllWidgets(this)
            MonthCalendarWidgetProvider.schedulePeriodicSync(this)
            updateCalendarStatusText()
            renderLivePreview()
            Toast.makeText(this, getString(R.string.calendar_synced_toast), Toast.LENGTH_SHORT).show()
        }

        btnCheckUpdates.setOnClickListener {
            val url = "https://github.com/trnqlo85/Month-Calendar-Widget/releases/latest"
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
                Toast.makeText(this, "No browser app found to open GitHub", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<MaterialButton>(R.id.btn_save_bottom).setOnClickListener { saveAndFinish() }
    }

    private fun updateSyncIntervalDescription(minutes: Int) {
        txtSyncIntervalDescription.text = when (minutes) {
            WidgetPrefs.SYNC_INTERVAL_OFF -> "Manual sync only (tap Sync Now below)"
            WidgetPrefs.SYNC_INTERVAL_30_MIN -> "Checks every 30 min & watches Google Calendar for instant changes"
            WidgetPrefs.SYNC_INTERVAL_60_MIN -> "Checks every 1 hour & watches Google Calendar for instant changes"
            WidgetPrefs.SYNC_INTERVAL_180_MIN -> "Checks every 3 hours & watches Google Calendar for instant changes"
            WidgetPrefs.SYNC_INTERVAL_24_H -> "Checks every 24 hours & watches Google Calendar for instant changes"
            else -> "Checks every 15 min & watches Google Calendar for instant changes"
        }
    }

    private fun updateCalendarStatusText() {
        if (!CalendarRepository.hasCalendarPermission(this)) {
            txtCalendarStatus.text = "Calendar permission not granted yet. Tap Sync Now or go back to grant access."
            return
        }

        val baseStatus = CalendarRepository.formatSelectedCalendarsSummary(
            this,
            currentConfig.selectedCalendarIds
        )
        val lastSyncMillis = WidgetPrefs.getLastSyncMillis(this)
        txtCalendarStatus.text = if (lastSyncMillis > 0L) {
            val pattern = if (DateFormat.is24HourFormat(this)) "HH:mm" else "h:mm a"
            val timeStr = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(lastSyncMillis))
            "$baseStatus · Last synced: $timeStr"
        } else {
            baseStatus
        }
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
        previewFrameContainer.setBackgroundResource(
            if (isDark) R.drawable.bg_preview_frame_dark else R.drawable.bg_preview_frame_light
        )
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
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                letterSpacing = 0.03f
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.0f)
            }

            val realEvents = cachedPreviewEvents
                ?: CalendarRepository.getEventsForWidget(this, currentConfig).also {
                    cachedPreviewEvents = it
                }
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
        val previewWidthDp = if (livePreviewContainer.width > 0) {
            (livePreviewContainer.width / resources.displayMetrics.density).toInt()
        } else {
            320
        }
        val safeDaySizeDp = WidgetRenderer.computeSafeDayNumberSizeDp(
            requestedSp = currentConfig.dayNumberSizeSp,
            widgetWidthDp = previewWidthDp,
            layoutMode = currentConfig.layoutMode,
            fontScale = resources.configuration.fontScale
        )
        val monthTitle = root.findViewById<TextView>(monthTitleId)
        monthTitle.text = WidgetRenderer.formatMonthHeader(targetYear, targetMonth, todayYear)
        monthTitle.setTextColor(primaryText)
        monthTitle.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        monthTitle.letterSpacing = 0.06f
        monthTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)

        val dowLabels = if (currentConfig.weekStartsMonday) {
            arrayOf("M", "T", "W", "T", "F", "S", "S")
        } else {
            arrayOf("S", "M", "T", "W", "T", "F", "S")
        }
        val sundayCol = if (currentConfig.weekStartsMonday) 6 else 0
        val saturdayCol = if (currentConfig.weekStartsMonday) 5 else 6
        val dowSizeDp = (safeDaySizeDp * 0.88f).coerceIn(7.5f, 13.5f)

        for (col in 0..6) {
            val tv = root.findViewById<TextView>(dowIds[col])
            tv.text = dowLabels[col]
            tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, dowSizeDp)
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

        val eventDays = if (!currentConfig.showEventDots) {
            emptyMap()
        } else {
            val cacheKey = "${targetYear}_${targetMonth}"
            val realEventDays = cachedPreviewEventDays[cacheKey]
                ?: CalendarRepository.getEventDaysForMonth(this, currentConfig, targetYear, targetMonth)
                    .also { cachedPreviewEventDays[cacheKey] = it }
            if (realEventDays.isNotEmpty()) {
                realEventDays
            } else {
                mapOf(
                    5 to 0xFF4E8DF5.toInt(),
                    12 to 0xFFEF5350.toInt(),
                    15 to 0xFF9CCC65.toInt(),
                    22 to 0xFF4E8DF5.toInt()
                )
            }
        }
        val isCurrentRealMonth = (targetYear == todayYear && targetMonth == todayMonth)

        for (i in 0 until 42) {
            val tv = root.findViewById<TextView>(dayIds[i])
            val dotView = root.findViewById<ImageView>(dayDotIds[i])
            val dayNum = i - startOffset + 1
            val col = i % 7
            val isSunday = col == sundayCol
            val isSaturday = col == saturdayCol

            tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, safeDaySizeDp)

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

                if (!currentConfig.showEventDots) {
                    dotView.visibility = View.GONE
                } else {
                    val dotColor = eventDays[dayNum]
                    if (dotColor != null) {
                        dotView.visibility = View.VISIBLE
                        dotView.setColorFilter(dotColor, PorterDuff.Mode.SRC_IN)
                    } else {
                        dotView.visibility = View.INVISIBLE
                    }
                }
            } else {
                tv.text = ""
                tv.background = null
                dotView.visibility = if (currentConfig.showEventDots) View.INVISIBLE else View.GONE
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
        return currentConfig.copy(
            transparencyPercent = (100 - sliderTransparency.value.toInt()).coerceIn(0, 100),
            cornerRadiusDp = sliderCornerRadius.value.toInt().coerceIn(0, 36),
            dayNumberSizeSp = sliderNumberSize.value.coerceIn(
                WidgetPrefs.MIN_DAY_NUMBER_SIZE_SP,
                WidgetPrefs.MAX_DAY_NUMBER_SIZE_SP
            ),
            redSunday = switchRedSunday.isChecked,
            blueSaturday = switchBlueSaturday.isChecked,
            weekStartsMonday = switchWeekMonday.isChecked,
            showEventDots = switchShowEventDots.isChecked,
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
