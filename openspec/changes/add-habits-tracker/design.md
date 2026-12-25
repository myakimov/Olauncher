# Design

## Context

- Navigation uses one activity with fragments (`nav_graph.xml`: `HomeFragment`, `AppDrawerFragment`, `SettingsFragment`). Back press in `MainActivity` pops to `mainFragment`.
- Swipes go through `HomeFragment.openSwipeLeftApp()` / `openSwipeRightApp()`, which are called from both `OnSwipeTouchListener` and `ViewSwipeTouchListener`.
- Settings are stored in `Prefs` (SharedPreferences). Each swipe row in settings opens the app picker on tap and toggles on/off on long press.
- Dependencies are kept small: there is no database library, but WorkManager is already used (`WallpaperWorker`). minSdk is 24 and targetSdk is 36.

## Goals / Non-Goals

**Goals:**
- Add no new libraries and no new build plugins (no kapt or KSP).
- Keep the date logic (streaks, rates, which habits are due) in pure Kotlin with no Android types, so it can be tested with plain JUnit.

**Non-Goals:**
- Backup, export, sync, widgets, habit categories or colours.
- Reminders accurate to the minute.
- Translations beyond English for now.

## Decisions

**1. Storage: one JSON file through `org.json`, not Room.**
`filesDir/habits.json` holds `{habits:[...], tasks:[...]}`. A habit stores `id`, `name`, `schedule` (`{type:"daily"}`, `{type:"weekdays", days:[1..7]}` or `{type:"weekly", target:N}`), `createdOn` (ISO date), an optional `reminder` ("HH:mm") and `done` (a sorted list of ISO dates). Data stays small (a few habits × a few hundred dates), so reading and rewriting the whole file is cheap. Writes go through a temp file and an atomic rename, so a crash can't leave the file half-written. *Alternative:* Room is the standard choice, but it adds a plugin and an annotation processor and needs schema migrations, which is too much for this amount of data. *Alternative:* storing it in SharedPreferences works, but a JSON blob in prefs is the same thing with worse atomicity.

**2. Model and logic in `app.olauncher.habits`, using `java.time`.**
`HabitStore` (load/save), `Habit` / `Task` data classes, and `HabitStats` with pure functions: `isDue(habit, date)`, `weekProgress`, `currentStreak`, `bestStreak`, `rate30`. It uses `java.time.LocalDate`, which requires API 26, while minSdk is 24. → Turn on core library desugaring (`coreLibraryDesugaring`, a Gradle dependency and not a runtime library), or store dates as epoch-day `Int`s and do the arithmetic by hand with `Calendar`. **Chosen:** epoch-day integers plus `java.util.Calendar` for weekday and week-start lookup. This avoids desugaring, and dates stored as integers sort and compare trivially. The week start comes from `Calendar.getInstance().firstDayOfWeek`.

**3. UI: one `HabitsFragment` in the nav graph.**
A RecyclerView lists today's habits, then today's tasks (open and done today), each group in the order it was added; ticking never reorders. Tapping a row ticks it; long-pressing a habit opens its progress view (a dialog with stats and an 8-week grid where past days can be tapped); a menu on the row offers Edit and Delete. An "add" button offers Habit or Task. The habit editor is a dialog with a name, a schedule type (radio buttons), weekday toggles or a target spinner, and an optional time picker.

*Styling (to match the home screen):* the window already shows the wallpaper (`windowShowWallpaper` in `AppTheme`). The fragment root uses `android:background="?attr/primaryShadeDarkColor"`, the same dimming as `fragment_app_drawer.xml`, and has no opaque background of its own. All text uses `TextLarge` (habit and task rows), `TextSmall` / `TextSmallBold` (progress, labels, toggles), which carry `?attr/mainFontFamily`, the theme's text colour and the text shadow, so the light/dark theme and the bold-font setting apply with no extra code. Hard-coded fonts or colours are not allowed. Dialogs use `OlAlertDialog` (dimmed backdrop, plus `WindowBlur` on Android 12+), and the row menu uses `OlPopupMenu`. A done row's name turns `?attr/primaryColorTrans50` and gets a hand-drawn strike (`StrikeTextView`): a slightly curved, rising, round-capped line in the accent color across each text line, overshooting the ends a little, its curve varied per item from the text's hash. It draws on over about 280 ms when the user ticks and erases when unticked; rebinds show it without animation. *Alternative:* `Paint.STRIKE_THRU_TEXT_FLAG` is a thin flat rule in the text color, which reads as a typo fix rather than a completed item. Weekday toggles are `TextSmallBold` views that switch between `?attr/primaryColor` and `?attr/primaryColorTrans50`, like the swipe rows in settings. *Alternative:* Material `BottomSheetDialog` and `Chip` were dropped because they bring their own surface colour, shape and font, which clash with the launcher. *Alternative:* a separate Activity would be simpler to deep-link to, but it would break the launcher's single-activity feel and back handling.

**3b. Sections, accent color and icons.**
The list puts a `TextSmallBold` section label ("Habits" in the fragment header, "Tasks" as a header row type) above each group. Labels, the weekly count and icons take `Context.accentColor()` from `helper/AppIcons.kt`, the same function the home screen icon tint uses (`system_accent1_200` on a dark UI, `system_accent1_600` on a light one), so they always match. It returns null before Android 12; labels and the count then keep `?attr/primaryColorTrans50`, and icons are skipped.
Icons are Material Symbols (outlined, Apache-2.0) copied as vector drawables `res/drawable/habit_icon_<key>.xml`, so no library is added. `HabitIcons` maps a stable string key to its drawable and holds the order shown in the picker; `Habit.icon` / `Task.icon` store the key (null = default), never a resource id, which changes between builds. Defaults: `repeat` for habits, `task_alt` for tasks. A row shows its icon as the start compound drawable, sized to the text size with padding of half that, as `HomeFragment.setHomeAppIcon` does, tinted with the accent. The editor gets a horizontally scrolling row of icons; the picked one is in the accent color and the rest are dimmed.
*Alternative:* a font icon set needs a font asset and a mapping; vector drawables tint and size like the app icons with no extra code.

Home screen summary: `fragment_home.xml` (both orientations) wraps `tvScreenTime` and a new `tvHabitsSummary` in a vertical `statusColumn`; the margin and side logic that positioned `tvScreenTime` now positions the column and runs whether or not screen time is shown, so the summary sits under screen time or in its place. `HomeFragment.onResume` reads `HabitStore` on IO, takes `HabitStats.leftToday` and builds the line with `ImageSpan`s of the two default icons tinted by `accentColor()`.

**4. Swipe setting: `Prefs.habitsSwipeSide: Int` (0 = Off, 1 = Left, 2 = Right).**
`openSwipeLeftApp()` / `openSwipeRightApp()` check it first and navigate to `habitsFragment`. Settings gets one new row that cycles Off → Left → Right on tap. When Habits takes a side, that side's app row shows "Habits". The existing app prefs are not touched, so going back to Off restores the app.

Swiping back: the Habits screen feeds touches from its root (`OnTouchListener`) and from the list (`RecyclerView.OnItemTouchListener`) into one small handler. The list listener intercepts only after the finger has moved past touch slop, mostly sideways and in the back direction, so the row under the finger gets a cancel instead of a click; a 100 px swipe, the home screen's threshold, then pops back. The home screen's `OnSwipeTouchListener` isn't reused because it claims every touch, which would block row taps.

**5. Reminders: `AlarmManager.setAndAllowWhileIdle` (inexact), one alarm per habit.**
`ReminderScheduler.schedule(habit)` sets a one-shot alarm for the next occurrence of the reminder time, with the habit id as the PendingIntent request code. `ReminderReceiver` loads the store and posts a notification if the habit is due and not done, then schedules the next day. `BootReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`) reschedules every reminder, and so does every launcher start (force-stop and a restored backup drop alarms without a boot); setting an alarm again replaces it. Whether to notify uses the same rule as the home summary, `HabitStats.isLeftToday`. A damaged `habits.json` never crashes the home screen or these paths: the file is fsynced before its rename, and readers outside the Habits screen skip it when it fails to load. A notification channel is created when the first reminder is set (API 26+). *Alternative:* exact alarms need `SCHEDULE_EXACT_ALARM` and Play policy justification, which isn't worth it under the spec's 15-minute tolerance. *Alternative:* WorkManager periodic work can't target a time of day; it would drift and could be up to an hour late.

**6. Notification tap → Habits screen.**
The notification's PendingIntent opens `MainActivity` with the extra `open=habits`. `MainActivity` handles it in `onCreate` and `onNewIntent` by navigating to `habitsFragment`.

**7. Notification permission (API 33+).**
`HabitsFragment` asks for it through `registerForActivityResult(RequestPermission)` when a reminder is saved for the first time. If it is denied, a toast says so.

## Risks / Trade-offs

- [Some OEM battery savers drop inexact alarms] → Accepted; the spec allows a 15-minute window, and the same alarm is rescheduled every time it fires and after each boot.
- [The whole file is rewritten on every tick] → The file stays a few KB, the writes are atomic, and they run off the main thread with `lifecycleScope` + `Dispatchers.IO`.
- [The day changes while the screen is open] → The list recomputes "today" in `onResume`, which is good enough because the launcher resumes often.
- [Clock or timezone changes] → Dates are stored as local epoch days, so travelling may shift one day. Accepted.
- [`HomeFragment` gains another branch] → It is two `if` checks in existing functions; no refactor.

## Migration Plan

This is additive. A missing `habits.json` means empty lists. Rolling back the APK leaves an unused file and a pref behind, which does no harm.
