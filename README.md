# Month & Today Calendar Widget

![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-1.9-7F52FF?logo=kotlin&logoColor=white)
[![Download APK](https://img.shields.io/badge/Release-v1.3%20%7C%20Download%20APK-blue.svg)](https://github.com/trnqlo85/Month-Calendar-Widget/releases/latest)
![License](https://img.shields.io/badge/License-MIT-blue.svg)

A clean, lightweight, resizable Android home screen **Month and Today (5x2)** calendar and agenda widget built in Kotlin for **any Android 8.0+ phone** (Pixel, Xiaomi / HyperOS, Oppo / ColorOS, OnePlus / OxygenOS, Vivo / OriginOS, Realme, Nothing, Motorola, Sony, Samsung) and custom launchers (Nova, Lawnchair, Smart Launcher, and more).

## Live Customization Demo

<p align="center">
  <img src="screenshots/v13-demo.gif" width="320" alt="Live customization demo showing layout switching, opacity, themes, corner roundness, number size, and event dots" />
</p>

## Screenshots

| Calendar Left + Events Right | Events Left + Calendar Right |
| :---: | :---: |
| <img src="screenshots/v13-calendar-left.png" width="400" alt="Calendar Left and Events Right" /> | <img src="screenshots/v13-events-left.png" width="400" alt="Events Left and Calendar Right" /> |

| 2 Months Side-by-Side | Horizon Customization Settings |
| :---: | :---: |
| <img src="screenshots/v13-dual-month.png" width="400" alt="Current and Next Month Side-by-Side" /> | <img src="screenshots/v13-settings.png" width="280" alt="Horizon Customization Settings Screen" /> |

## Features

- **3 Switchable Widget Layouts:**
  - **Cal | Events:** Monthly calendar on the left, selected day's events timeline on the right.
  - **Events | Cal:** Selected day's events timeline on the left, monthly calendar on the right.
  - **2 Months:** Current and next month side-by-side (with optional event dots and month arrows, no events list).
- **Minimal Widget Header & Integrated App Settings:** No gear or sync clutter on your home screen widget. Opening the app goes straight into Customization Settings after initial setup, with a subtle **Hide Preview / Show Preview** toggle and a pinned live preview on top so your changes stay visible while scrolling.
- **Streamlined First-Run Setup:** Grant read-only calendar access, choose your Google account and calendars, and tap **Add Widget to Home Screen** once, then manage everything from Settings anytime (tap the top-left Back arrow to revisit Setup & Account selection).
- **Resizable Grid:** Defaults to `5x2` and resizes horizontally and vertically (`resizeMode="horizontal|vertical"`) from ~`4x2` (`220dp x 110dp`) up to larger home screen grids.
- **Persistent In-Widget Date Selection & Quick Event Creation:** Tap any date on the calendar to highlight it with an outlined ring and view that day's events under an ordinal date header (for example, `10th December`). Selected dates stay displayed until you tap another date or tap Today. Tap an event to open it in your calendar app, tap an empty day's area to create a new event, or tap **`+ Add event`** below your events list.
- **Optional Event Indicator Dots:** Colored dots appear below dates with scheduled events, matching your calendar colors, and can be toggled on or off with **Show Event Dots**.
- **Instant Calendar Watcher & Configurable Auto-Sync:** Uses Android's `JobScheduler` content observer to refresh the widget within seconds when Google Calendar changes, backed by a configurable periodic sync interval (**15m / 30m / 1h / 3h / 24h / Off**) and full-width **Sync Now** in Settings (with last-synced timestamp and active account summary).
- **Month Navigation Arrows (`<` / `>`) & Quick Reset:** Browse backward and forward across months directly on the widget. Tap the month title while viewing another month to jump straight back to Today.
- **Full Appearance Customization (with `-` / `+` Precision Steppers):**
  - **Dark** (pure `#000000` at 100% opacity), **Light**, or **System** theme
  - **Background Opacity** slider (`0%` transparent to `100%` solid) with crisp anti-aliased rounded corners
  - **Corner Roundness** slider (`0 dp` to `36 dp`)
  - **Month Number Size** slider (`8.0 sp` to `14.5 sp`) with width-aware auto-fit so 2-digit dates never clip or wrap, plus a **Default (10)** reset
  - Independent toggles to **Color Sunday in Red** and **Color Saturday in Blue**
  - Start week on **Sunday** or **Monday**
  - Optional **Show Upcoming if Today is Empty** (next 7 days)
  - Manual **Check for Updates** button in **App & Updates** (opens GitHub Releases in your browser)
  - **Launcher App Shortcuts:** Long-press the app icon for quick access to **Widget Settings** and **Sync Calendar**
- **Works with Any Synced Calendar:** Reads directly from Android's standard `CalendarContract` provider, so it works with **Google Calendar, Outlook, DAVx5 / Nextcloud, Exchange, and local calendars** synced on your device.

## Download & Install

1. Download **`MonthCalendar-v1.3.apk`** from the [latest release](https://github.com/trnqlo85/Month-Calendar-Widget/releases/latest) on your phone.
2. Tap the APK to install (allow **Install unknown apps** if prompted).
3. Open **Month & Today Calendar**, grant **Calendar permission**, choose your **Google account and calendars**, and tap **Add Widget to Home Screen** (or long-press your home screen, open **Widgets**, and drag **Month and today** onto your home screen).
4. Swipe left or tap **Customize Widget** to adjust layout, opacity, and colors, then tap **Save & Apply**.

> **Upgrading from v1.0 to v1.2:** `v1.3` switches to the permanent package ID (`com.trnqlo85.monthcalendar.widget`) and a permanent release signing key. If you have an older release (`v1.0` to `v1.2`) installed, `v1.3` installs cleanly alongside it so you can place the new widget and remove the old app. All future releases from `v1.3` onward update in-place.

### Keeping Midnight Updates Reliable (Battery Optimization)

Android OEM skins aggressively pause background alarms at midnight. If the highlighted "Today" date doesn't roll over automatically overnight, exempt **Month & Today Calendar** from battery restrictions in Android Settings:

- **General Android:** *App Info -> Battery / App battery usage -> Unrestricted* (allow background activity)
- **Xiaomi / Redmi / POCO (HyperOS / MIUI):** *App Info -> Battery saver -> No restrictions* (and enable *Autostart* if available)
- **Oppo / OnePlus / Realme (ColorOS / OxygenOS / Realme UI):** *App Info -> Battery usage -> Allow background activity*
- **Vivo / iQOO (OriginOS / FuntouchOS):** *Settings -> Battery -> Background power consumption -> Unrestricted / High background power usage*

## Permissions & Privacy

The app requests only two permissions:

- `READ_CALENDAR`: Read-only access to your locally synced calendar events and calendar colors.
- `RECEIVE_BOOT_COMPLETED`: Reschedules the midnight date-rollover update after a phone reboot.

**What it does NOT request:** **no `INTERNET` permission**, **no `WRITE_CALENDAR`** (it cannot modify or delete your events), no location, and no analytics or trackers (100% offline and on-device). Tapping **Check for Updates** simply opens the GitHub Releases page in your phone's browser.

## Building from Source

### Android Studio
1. Clone this repository.
2. Open the project folder in **Android Studio** (JDK 17, Android SDK 34).
3. Run **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.

### Command Line
```bash
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/MonthCalendar-Beta-v1.3.apk
```

## License

This project is licensed under the [MIT License](LICENSE).
