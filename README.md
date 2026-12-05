# Month & Today Calendar Widget

![Android](https://img.shields.io/badge/Android-8.0%E2%80%9317%20(API%2026%2B)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-1.9-7F52FF?logo=kotlin&logoColor=white)
[![Download APK](https://img.shields.io/badge/Release-v1.2%20%7C%20Download%20APK-blue.svg)](https://github.com/trnqlo85/Month-Calendar-Widget/releases/latest)
![License](https://img.shields.io/badge/License-MIT-blue.svg)

A clean, lightweight, resizable Android home screen widget recreating Samsung One UI's **Month and today (5×2)** calendar widget — built in Kotlin for **any Android 8.0+ phone** (Pixel, Xiaomi / HyperOS, Oppo / ColorOS, OnePlus / OxygenOS, Vivo / OriginOS, Realme, Nothing, Motorola, Sony, Samsung) and custom launchers (Nova, Lawnchair, Smart Launcher, and more).

## Screenshots

| Calendar Left + Events Right | Events Left + Calendar Right |
| :---: | :---: |
| <img src="screenshots/preview-calendar-left.png" width="400" alt="Calendar Left and Events Right" /> | <img src="screenshots/preview-events-left.png" width="400" alt="Events Left and Calendar Right" /> |

| 2 Months Side-by-Side | Customization Settings |
| :---: | :---: |
| <img src="screenshots/preview-dual-month.png" width="400" alt="Current and Next Month Side-by-Side" /> | <img src="screenshots/preview-settings.png" width="280" alt="Customization Settings Screen" /> |

## Features

- **3 Switchable Widget Layouts:**
  - **Cal | Events** — Monthly calendar on the left, selected day's events timeline on the right.
  - **Events | Cal** — Selected day's events timeline on the left, monthly calendar on the right.
  - **2 Months** — Current and next month side-by-side (with event dots and month arrows, no events list).
- **Resizable & Multi-Widget Support:** Defaults to `5×2`, and resizes horizontally and vertically (`resizeMode="horizontal|vertical"`) from ~`4×2` (`220dp × 110dp`) up to larger home screen grids. Add multiple independent widgets — each remembers its own layout, theme, opacity, and filtered calendars.
- **Persistent In-Widget Date Selection & Quick Event Creation:** Tap any date on the calendar to highlight it with an outlined ring and view that day's events under an ordinal date header (e.g., `11th December`). Selected dates stay displayed until you tap another date or tap **Today**. Tap an event to open it in your calendar app, tap an empty day's area to create a new event, or tap the **`+ Add event`** shortcut below your events list to add another event on that selected date.
- **Event Indicator Dots:** Colored dots appear below every date that has scheduled events, automatically matching your calendar colors.
- **Instant Calendar Watcher & Configurable Auto-Sync:** Uses Android's `JobScheduler` content observer to refresh the widget within seconds when Google Calendar changes, backed by a configurable periodic sync interval (**15m / 30m / 1h / 3h / Off**) and one-tap **Sync Now** (`↻`) right on the widget header and in Settings (with a last-synced timestamp).
- **Month Navigation Arrows (`<` / `>`) & Quick Reset:** Browse backward and forward across months directly on the widget. Tap the month title while viewing another month to jump straight back to Today.
- **Discreet Settings Gear:** A subtle gear icon in the top-right corner opens widget settings with live preview and instant apply, returning directly to your home screen when done.
- **Full Appearance Customization:**
  - **Dark**, **Light**, or **System** theme
  - **Background Opacity** slider (`0%` transparent to `100%` solid)
  - **Corner Roundness** slider (`0 dp` to `36 dp`)
  - **Month Number Size** slider (`8.0 sp` – `18.0 sp`) with a **Default (10)** reset button
  - Independent toggles to **Color Sunday in Red** and **Color Saturday in Blue**
  - Start week on **Sunday** or **Monday**
  - Optional **Show Upcoming if Today is Empty** (next 7 days)
  - **Multi-calendar picker** to filter which calendars appear
  - **Launcher App Shortcuts:** Long-press the app icon for quick access to **Widget Settings** and **Sync Calendar**
- **Works with Any Synced Calendar:** Reads directly from Android's standard `CalendarContract` provider, so it works with **Google Calendar, Outlook, DAVx⁵ / Nextcloud, Exchange, and local calendars** synced on your device.

## Download & Install

1. Download **`MonthCalendar-v1.2.apk`** from the [latest release](https://github.com/trnqlo85/Month-Calendar-Widget/releases/latest) on your phone.
2. Tap the APK to install (allow **Install unknown apps** if prompted).
3. Open **Month & Today Calendar**, tap **Grant Calendar Permission**, and tap **Add Widget to Home Screen** (or long-press your home screen → **Widgets** → **Month & Today Calendar** → **Month and today**).
4. Customize your layout and theme in the settings screen and tap **Apply**.

> **Upgrading from v1.0:** `v1.1` is a complete Kotlin & Gradle rewrite using a new package ID (`com.trnqlo.samsungcalendarwidget`). It installs cleanly alongside `v1.0`, so you can place the new widget and then remove the old `v1.0` widget/app.

### Keeping Midnight Updates Reliable (Battery Optimization)

Android OEM skins aggressively pause background alarms at midnight. If the highlighted "Today" date doesn't roll over automatically overnight, exempt **Month & Today Calendar** from battery restrictions:

- **Xiaomi / Redmi / POCO (HyperOS / MIUI):** *App Info → Battery saver → No restrictions* (and enable *Autostart* if available)
- **Oppo / OnePlus / Realme (ColorOS / OxygenOS / Realme UI):** *App Info → Battery usage → Allow background activity* / *Allow auto-launch*
- **Vivo / iQOO (OriginOS / FuntouchOS):** *Settings → Battery → Background power consumption → Unrestricted / High background power usage*
- **Pixel / Motorola / Nothing / Sony / Samsung (Stock Android / One UI):** *App Info → App battery usage → Unrestricted*

## Permissions & Privacy

The app requests only two permissions:

- `READ_CALENDAR` — Read-only access to your locally synced calendar events and calendar colors.
- `RECEIVE_BOOT_COMPLETED` — Reschedules the midnight date-rollover update after a phone reboot.

**What it does NOT request:** **no `INTERNET` permission**, **no `WRITE_CALENDAR`** (it cannot modify or delete your events), no location, and no analytics or trackers — 100% offline and on-device.

## Building from Source

### Android Studio
1. Clone this repository.
2. Open the project folder in **Android Studio** (JDK 17, Android SDK 34).
3. Run **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

### Command Line
```bash
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

## License

This project is licensed under the [MIT License](LICENSE).
