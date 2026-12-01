# Month Calendar widget for Android

A clean month-and-events home screen widget in the style of Samsung's "Month and today" widget, for
phones that don't have one (vivo, Xiaomi, Oppo, Pixel and others). It shows a month grid with Sundays
in red, today's events in a timeline next to it, and it stays in sync with Google Calendar.

<p align="center">
  <img src="screenshots/home-screen.jpg" width="300" alt="Widget on a home screen">
  &nbsp;&nbsp;
  <img src="screenshots/settings.jpg" width="300" alt="Settings screen">
</p>

<p align="center">
  <img src="screenshots/themes.jpg" width="820" alt="Dark, transparent and light themes">
</p>

## Features

- Month view with the current day highlighted. Sundays are in red, and you can also show Saturdays in blue.
- The selected day's events sit next to the grid: coloured dots on a timeline, with "All day" or start and end times.
- Background transparency from 0 to 100%.
- Dark, Light or System theme (System follows your phone's dark mode).
- Weeks can start on Sunday or Monday.
- Optional: dots under days that have events, and arrows to change month.
- Choose which calendars appear.
- Resizable. 4×2 by default, and it hides the event list when the widget is made very narrow.
- English and Spanish.

## Download and install

1. Download `MonthCalendar.apk` from the [latest release](../../releases/latest) on your phone.
2. Open it. If asked, allow your browser or file manager to install unknown apps.
   Android may warn about an unknown developer, because the app isn't from the Play Store. Choose **Install anyway**.
3. Long-press an empty spot on your home screen, then go to **Widgets** → **Month Calendar** → **Month and today**.
4. The settings screen opens. Allow calendar access, choose your look, and tap **Done**.

Requires Android 6.0 or newer.

## Using it

- Tap a date to see that day's events.
- Tap an event to open it in your calendar app.
- Tap the month name to jump back to today, or, if you're already on today, to open your calendar app.
- Open the **Month Calendar** app at any time to change settings.

## Google Calendar sync

The widget reads the calendar stored on your phone, and Google keeps that calendar in sync with your
Google account in the background. Changes made anywhere (phone, computer, shared calendars) usually
show up within a minute, with nothing to press. The widget redraws when the phone's calendar changes.
It also refreshes every 30 minutes, just after midnight, and when you tap it.

If no events appear:
- Go to **Settings → Accounts → Google** and make sure **Calendar** sync is on.
- If there's no Calendar switch, install the Google Calendar app and open it once.
- Make sure **Auto-sync data** is on.

If the date doesn't move on after midnight, your phone may be stopping the app in the background.
On vivo, go to **Settings → Battery → Background power consumption management → Month Calendar → Allow**.

## Privacy

The app has no internet permission. It only reads the calendar data already on your phone,
and nothing leaves the device.

## Build from source

No Android Studio or Gradle needed. You need a JDK (17 or newer) and, on Debian or Ubuntu:

```sh
sudo apt install android-sdk-platform-23 aapt zipalign apksigner dalvik-exchange
./build.sh
```

The APK is written to `build/MonthCalendar.apk`. On the first run, `build.sh` creates a signing key
(`release.keystore`). Keep that file private, and keep it, because updates must be signed with the same key.

| File | What it does |
|---|---|
| `tools/gen_layout.py` | Generates the widget layout (42 day cells, 6 event slots) and `Ids.java` |
| `WidgetRenderer.java` | Builds the widget: sizing, colours, month grid, events |
| `MonthWidgetProvider.java` | Refresh triggers: calendar changes, midnight, taps |
| `CalendarRepo.java` | Reads events and calendars from the phone's calendar |
| `SettingsActivity.java` | Settings screen with live preview and calendar picker |
| `OpenActivity.java` | Opens a day or event in your calendar app |

## Notes

The screenshots are rendered previews of the app's layouts and use sample events.
This project isn't affiliated with Samsung or Google.

## License

MIT. See [LICENSE](LICENSE).
