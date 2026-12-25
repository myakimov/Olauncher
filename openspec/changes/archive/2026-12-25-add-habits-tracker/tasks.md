# Tasks

## 1. Model and date logic

- [x] 1.1 Create `app.olauncher.habits` with `Habit`, `Schedule` (Daily / Weekdays / Weekly(target)), `Task` data classes, using epoch-day `Int` dates; verify `./gradlew :app:compileDebugKotlin` passes
- [x] 1.2 Implement `HabitStats` pure functions `isDue`, `weekProgress`, `currentStreak`, `bestStreak`, `rate30` (week start passed in as a parameter); verify `HabitStatsTest` (JUnit) covers every scenario in `specs/habit-tracking` "Habits due today" and "Progress view", including the weekly streak skipping the current unfinished week, and passes with `./gradlew :app:testDebugUnitTest`
- [x] 1.3 Implement `HabitStore` load/save to `filesDir/habits.json` with `org.json` and an atomic temp-file rename; treat a missing file as empty lists; verify with a round-trip unit test (habits, tasks, reminder, done dates) that passes

## 2. Habits screen

- [x] 2.1 Add `HabitsFragment` + `fragment_habits.xml` (root background `?attr/primaryShadeDarkColor`, text in `TextLarge`/`TextSmall`) and the `habitsFragment` destination with `action_mainFragment_to_habitsFragment` in `nav_graph.xml`; verify the app builds, the wallpaper shows through dimmed, and back press from the screen returns home
- [x] 2.2 List today's due habits (with "x/N this week" for weekly ones), then open tasks, then tasks done today; tapping a row ticks or unticks it and saves on `Dispatchers.IO`; "today" is recomputed in `onResume`; verify on a device that a tick survives force-stopping the launcher
- [x] 2.3 Add the add/edit dialog: habit or task, name required, schedule radio buttons with `TextSmallBold` weekday toggles (at least one), in an `OlAlertDialog`, or a 1–7 target, and an optional time picker; delete asks for confirmation; verify the empty-name and no-weekday saves are refused
- [x] 2.4 Add the progress dialog (`OlAlertDialog`, long press on a habit): current and best streak, 30-day rate, an 8-week grid where past days can be tapped and future days are disabled; verify that ticking yesterday updates the streak shown
- [x] 2.5 Add the English strings to `values/strings.xml`; verify there are no hard-coded UI strings (lint `HardcodedText` is clean for the new layouts)
- [x] 2.6 On a device, compare the Habits screen and its dialogs with the home screen and app drawer in light and dark theme, with bold font on and off; verify that background dimming, fonts, colours and text shadow match and that no Material surface or font shows

## 3. Swipe setting

- [x] 3.1 Add `Prefs.habitsSwipeSide` (0 Off, 1 Left, 2 Right; default 0); in `HomeFragment.openSwipeLeftApp`/`openSwipeRightApp`, navigate to Habits when that side is selected, before the enabled check; verify on a device that the selected side opens Habits and the other side is unchanged
- [x] 3.2 Add a "Habits swipe" row to `fragment_settings.xml` / `SettingsFragment` that cycles Off → Left → Right on tap; `populateSwipeApps` shows "Habits" for the side Habits has taken; verify that switching back to Off restores the original app label and its launch

- [x] 3.3 On the Habits screen, a horizontal swipe opposite to `habitsSwipeSide` (either way when Off) pops back home; it takes over the touch once it is clearly horizontal, so rows aren't ticked; verify on the emulator that the back swipe returns home from the header, the empty area and across a row (tick unchanged), and that the same-direction swipe does nothing

## 4. Reminders

- [x] 4.1 Add `ReminderScheduler` (inexact `setAndAllowWhileIdle` per habit, request code = habit id, cancel on remove/delete) and the notification channel; verify with `adb shell dumpsys alarm | grep app.olauncher` that an alarm exists after setting a reminder and is gone after removing it
- [x] 4.2 Add `ReminderReceiver`: load the store, notify only if the habit is due and not ticked today (weekly: also target not met), always reschedule the next day; verify manually by setting a reminder 2 minutes ahead, both while the habit is undone (notification shown) and when it's already done (nothing shown)
- [x] 4.3 Add `BootReceiver` for `BOOT_COMPLETED` and `MY_PACKAGE_REPLACED` that reschedules all reminders; add the `RECEIVE_BOOT_COMPLETED` and `POST_NOTIFICATIONS` permissions and both receivers to the manifest; verify that `adb shell am broadcast -a android.intent.action.BOOT_COMPLETED -p app.olauncher.debug` recreates the alarms
- [x] 4.4 Ask for `POST_NOTIFICATIONS` (API 33+) the first time a reminder is saved; when it is denied, still save the reminder and show a toast; verify on an API 33+ emulator
- [x] 4.5 Make tapping a notification open `MainActivity` with the extra `open=habits`, handled in `onCreate` and `onNewIntent` by navigating to Habits; verify that tapping the notification from a cold start and while on the home screen both land on Habits

## 6. Sections, accent color and icons

- [x] 6.1 Split the list into a "Habits" label and a "Tasks" header row (only when tasks exist), drop the per-row "task" label, and color both labels with the shared `accentColor()` (dimmed before Android 12); verify on the emulator that the labels show in the icons' accent color
- [x] 6.2 Color the weekly count ("x/N this week") with `accentColor()`, dimmed before Android 12; verify on the emulator in light and dark theme
- [x] 6.3 Add the Material Symbols outlined vector drawables (`habit_icon_<key>.xml`, defaults `repeat` and `task_alt` plus the agreed list) and `HabitIcons` (key → drawable, picker order, defaults); verify the app builds and every key resolves to a drawable
- [x] 6.4 Add an optional `icon` key to `Habit` and `Task`, saved and loaded by `HabitStore`, an unknown key falling back to the default; verify with the round-trip unit test extended for icons and an unknown key
- [x] 6.5 Show the icon before each row's name like `HomeFragment.setHomeAppIcon` (text-size icon, half-size padding, accent tint), none before Android 12; verify on the emulator that habits and tasks without a picked icon show the two defaults
- [x] 6.6 Add the icon picker row to the editor (horizontal scroll, picked icon in accent, the rest dimmed, hidden before Android 12); verify picking an icon, saving and editing again keeps it
- [x] 6.7 Keep tasks in added order whatever their state (habits already are), and show done habits and tasks with the hand-drawn accent strike over the dimmed name, drawn on when ticked and erased when unticked; verify on the emulator that ticking the first task keeps it first and that the strike shows in light and dark theme
- [x] 6.8 Add `HabitStats.leftToday` (open tasks, habits due and not ticked today, weekly ones only until the target is met) with unit tests; wrap the home screen's screen time text and a new summary line in one column positioned like screen time was (also when screen time is hidden), filled on resume with accent-tinted default icons, hidden when nothing is due today and before Android 12; verify on the emulator with and without screen time and after ticking a habit
- [x] 6.9 Audit fixes: fsync `habits.json` before the rename and keep the home summary and reminder rescheduling from crashing on a damaged file; one `HabitStats.isLeftToday` rule for the summary and reminders (a weekly habit ticked today doesn't remind) with a unit test; reschedule all reminders at every launcher start; verify on the emulator that an empty `habits.json` leaves the home screen working and that alarms are back after a force-stop

## 5. Integration check

- [x] 5.1 Run `./gradlew :app:testDebugUnitTest :app:assembleRelease` (minified) and check by installing the release build that habits load and save (`org.json` / R8 do no harm); confirm `openspec validate add-habits-tracker --strict` passes

## Workflow follow-up

- Archive the change after review and a device test pass.
