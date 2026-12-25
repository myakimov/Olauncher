# Proposal

## Why

Olauncher's home screen is meant to keep people off distracting apps, and a habit tracker one swipe away fits that goal. Today the left and right swipes can only launch an app, so tracking habits means installing and opening yet another app.

## What Changes

- New setting: "Habits swipe" (Off / Left / Right) makes that home-screen swipe open the built-in **Habits** screen instead of an app. It is Off by default, and the app set for each side is kept.
- New in-launcher Habits screen (a fragment inside Olauncher, not a separate app). On it you can:
  - add, edit and delete habits, each with one schedule: **every day**, **specific weekdays** (e.g. Mon/Wed/Fri) or **N times per week** (e.g. 3×/week)
  - tick or untick a habit for today; a habit shows only on days it is due, and an N-per-week habit shows every day with its progress for the week
  - add **one-time tasks**, listed with today's habits; ticking a task completes it
- The Habits screen looks like the home screen: the wallpaper dimmed behind it, the same fonts and text colours, and it follows the light/dark theme and bold-font settings.
- Each habit and task can have an icon picked from a fixed list of about 30, shown before its name the way app icons are shown on the home screen, tinted with the Android accent color. There is a default icon for habits and one for tasks. Icons need Android 12 or newer, like the home screen icons.
- The list is split into a Habits section and a Tasks section with small titles in the accent color; the weekly count ("2/3 this week") is also in the accent color.
- New progress view for each habit: current streak, best streak, completion rate over the last 30 days, and a calendar-style history of the last weeks.
- Optional daily reminder for each habit at a chosen time of day, shown as a notification. A reminder is skipped on days the habit isn't due or is already done.
- New permissions: `POST_NOTIFICATIONS` (Android 13+, asked for only when the first reminder is set) and `RECEIVE_BOOT_COMPLETED`, so reminders are scheduled again after a reboot.

## Capabilities

### New Capabilities
- `home-swipe-gestures`: what the home screen's left and right swipes do, including opening the Habits screen
- `habit-tracking`: habit definitions and schedules, ticking a habit daily, and progress statistics
- `habit-reminders`: notifications at a chosen time of day for each habit
- `one-time-tasks`: one-off tasks shown and completed next to habits

### Modified Capabilities
- (none: no specs exist yet)

## Impact

- Code: `HomeFragment` (swipe dispatch), `SettingsFragment` and `fragment_settings.xml` (new option), `Prefs`, `nav_graph.xml`, `MainActivity` (opening the screen from a notification), plus a new `app.olauncher.habits` package (model, storage, fragment and adapters, alarm and boot receivers).
- Manifest: two new permissions and two receivers.
- Dependencies: none added; storage uses a JSON file through the platform `org.json`, and reminders use `AlarmManager`.
- Strings: new English strings; other locales fall back to English.
