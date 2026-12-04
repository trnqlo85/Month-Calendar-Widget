# Month & Today Calendar Widget

![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-1.9-7F52FF?logo=kotlin&logoColor=white)
![Release](https://img.shields.io/badge/Release-v1.1-blue.svg)
![License](https://img.shields.io/badge/License-MIT-blue.svg)

A clean, lightweight Android home screen widget recreating Samsung One UI's **Month and today (5×2)** calendar widget — built in Kotlin for **Vivo (OriginOS / FuntouchOS)**, Pixel, Xiaomi, Oppo, and any Android 8.0+ phone that lacks it.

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
- **Persistent In-Widget Date Selection:** Tap any date on the calendar to highlight it with an outlined ring and view that day's Google Calendar events (with an ordinal date header like `11th December`). Selected dates stay displayed until you tap another date or tap **Today**. Tap an event to open it in your calendar app, or tap an empty day's area to create a new event for that date.
- **Event Indicator Dots:** Colored dots appear below every date that has scheduled events, automatically matching your Google Calendar colors.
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
  - **Multi-calendar picker** to filter which Google Calendars appear
  - **Launcher App Shortcuts:** Long-press the app icon for quick access to **Widget Settings** and **Sync Calendar**
- **Google Calendar Sync & Privacy:** Reads directly from Android's synced `CalendarContract` provider with zero internet permission — all data stays 100% on-device.

## Download & Install

1. Download **`MonthCalendar-v1.1.apk`** from the [latest release](../../releases/latest) on your phone.
2. Tap the APK to install (allow **Install unknown apps** if prompted).
3. Open **Month & Today Calendar**, tap **Grant Calendar Permission**, and tap **Add Widget to Home Screen** (or long-press your home screen → **Widgets** → **Month & Today Calendar** → **Month and today**).
4. Customize your layout and theme in the settings screen and tap **Apply**.

> **Upgrading from v1.0:** `v1.1` is a complete Kotlin & Gradle rewrite using a new package ID (`com.trnqlo.samsungcalendarwidget`). It installs cleanly alongside `v1.0`, so you can place the new widget and then remove the old `v1.0` widget/app.

> **Vivo (OriginOS / FuntouchOS) Tip:** If midnight date updates are delayed by aggressive battery management, allow **Background power consumption** for *Month & Today Calendar* under **Settings → Battery**.

## Permissions

- `READ_CALENDAR` — Reads your locally synced Google Calendar events and calendar colors. No network requests or analytics.
- `RECEIVE_BOOT_COMPLETED` — Reschedules the midnight date-rollover update after a reboot.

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
