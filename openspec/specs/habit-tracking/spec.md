# habit-tracking Specification

## Purpose
Lets the user define recurring habits with a schedule, tick them off each day, and see how consistently they keep them.

## Requirements

### Requirement: Manage habits
The Habits screen SHALL let the user add, rename, change the schedule of, and delete habits. Each habit SHALL have a non-empty name and exactly one schedule. Deleting a habit SHALL ask for confirmation and then remove its history and reminder.

#### Scenario: Add a habit
- **WHEN** the user adds a habit named "Read" with schedule "every day"
- **THEN** "Read" appears in today's list

#### Scenario: Empty name rejected
- **WHEN** the user tries to save a habit with a blank name
- **THEN** the habit is not saved and the user is told a name is required

#### Scenario: Delete a habit
- **WHEN** the user deletes a habit and confirms
- **THEN** the habit, its tick history and its reminder are removed

### Requirement: Habit schedules
A habit's schedule SHALL be one of: every day; a set of one or more specific weekdays; or a target of N times per week, where N is from 1 to 7. Weeks SHALL start on the device locale's first day of the week.

#### Scenario: Weekday schedule needs a day
- **WHEN** the user picks "specific weekdays" and selects no day
- **THEN** the habit cannot be saved

#### Scenario: Weekly target range
- **WHEN** the user picks "times per week"
- **THEN** only values 1 to 7 can be chosen

### Requirement: Habits due today
The Habits screen SHALL list, for today, every daily habit, every weekday habit scheduled for today's weekday, and every N-per-week habit. Each item SHALL show whether it is ticked today. An N-per-week habit SHALL also show its progress this week (e.g. "2/3 this week").

#### Scenario: Weekday habit not due
- **WHEN** a habit is scheduled for Monday and Wednesday and today is Tuesday
- **THEN** the habit is not in today's list

#### Scenario: Weekly habit progress
- **WHEN** a 3-per-week habit was ticked on two earlier days this week
- **THEN** today's list shows it with "2/3 this week"

### Requirement: Tick a habit for a day
The user SHALL be able to tick a habit as done for today, and untick it again. A habit SHALL be tickable at most once per day. From the habit's progress view the user SHALL also be able to tick or untick any past day, but not future days.

#### Scenario: Tick and untick today
- **WHEN** the user ticks "Read" and then taps it again
- **THEN** "Read" ends up not done for today

#### Scenario: Fix a missed day
- **WHEN** the user forgot to tick yesterday and ticks yesterday in the progress view
- **THEN** yesterday counts as done in the statistics

#### Scenario: Future day
- **WHEN** the user opens the history for a habit
- **THEN** days after today cannot be ticked

### Requirement: Ticks persist
Habits and their tick history SHALL be stored on the device and survive app restarts, device reboots and launcher updates. Data SHALL NOT leave the device.

#### Scenario: Survives restart
- **WHEN** the user ticks a habit and the launcher process is killed and restarted
- **THEN** the habit is still ticked for that day

### Requirement: Progress view
For each habit the app SHALL show: the current streak, the best streak, the completion rate over the last 30 days, and a calendar of the last 8 weeks marking done days. For daily and weekday habits a streak counts consecutive due days that were done; for N-per-week habits it counts consecutive weeks where the target was met. The rate is done ÷ due over the window, counting only days since the habit was created.

#### Scenario: Weekday streak skips days off
- **WHEN** a Mon/Wed/Fri habit was done on the last three Mon, Wed and Fri
- **THEN** its current streak is 3

#### Scenario: Weekly streak
- **WHEN** a 3-per-week habit met its target in each of the last 2 full weeks and the current week is still in progress
- **THEN** its current streak is 2 weeks

#### Scenario: New habit rate
- **WHEN** a daily habit was created 5 days ago and done on 4 of those days, today included
- **THEN** its 30-day rate is 80%

#### Scenario: Today not yet done
- **WHEN** a daily habit was done every day up to yesterday and is not yet ticked today
- **THEN** the current streak still counts up to yesterday

### Requirement: Habits screen matches the launcher look
The Habits screen, its dialogs and its progress view SHALL look like the launcher's home screen and app drawer: the wallpaper SHALL show through, dimmed the same way as in the app drawer, and all text SHALL use the launcher's fonts, text colours and text shadow. They SHALL follow the launcher's light/dark theme and its bold-font setting.

#### Scenario: Wallpaper dimmed
- **WHEN** the user opens the Habits screen
- **THEN** the wallpaper is visible behind the list, dimmed the same way as in the app drawer

#### Scenario: Theme and font settings apply
- **WHEN** the user switches the launcher between light and dark theme, or turns bold font on or off
- **THEN** the Habits screen changes its colours and font the same way the home screen does

#### Scenario: Dialogs match
- **WHEN** the user opens the habit editor, a delete confirmation or the progress view
- **THEN** it looks like the launcher's other dialogs (same dimmed, blurred backdrop and fonts), not a stock Material component

### Requirement: Habits and tasks in separate sections
The Habits screen SHALL show today's habits under a "Habits" title and the tasks under a "Tasks" title. The "Tasks" title SHALL appear only when there is at least one task to show. Each title SHALL be smaller than the rows and in the accent color, so it reads apart from the items.

#### Scenario: Both sections
- **WHEN** there are habits due today and open tasks
- **THEN** the habits are listed under "Habits" and the tasks under "Tasks", with no per-row "task" label

#### Scenario: No tasks
- **WHEN** there are no tasks to show
- **THEN** no "Tasks" title is shown

### Requirement: Accent color
On Android 12 and newer, the section titles, the weekly count of N-per-week habits and the habit and task icons SHALL use the same Android accent color as the app icons on the home screen, in the shade the home screen uses for the current light or dark theme. Before Android 12 the titles and the weekly count SHALL use the launcher's dimmed text color.

#### Scenario: Weekly count in accent
- **WHEN** a 3-per-week habit is listed on Android 12 or newer
- **THEN** its "x/3 this week" text is in the accent color

#### Scenario: Theme switch
- **WHEN** the user switches between light and dark theme
- **THEN** the accent shade changes the same way it does for the home screen icons

### Requirement: Icons for habits and tasks
On Android 12 and newer, the user SHALL be able to pick an icon for each habit and task from a fixed list when adding or editing it. The icon SHALL show before the name, sized and spaced like app icons on the home screen. A habit without a picked icon SHALL show the default habit icon and a task the default task icon. Before Android 12 no icons and no icon picker SHALL be shown.

#### Scenario: Pick an icon
- **WHEN** the user picks the book icon for "Read" and saves
- **THEN** "Read" is listed with the book icon before its name

#### Scenario: Defaults
- **WHEN** a habit and a task are saved without picking an icon
- **THEN** the habit shows the default habit icon and the task the default task icon

#### Scenario: Unknown icon
- **WHEN** a stored icon name is not in the list (for example after it was removed in an update)
- **THEN** the default icon for that kind is shown and nothing else breaks

#### Scenario: Older Android
- **WHEN** the launcher runs on Android 11 or older
- **THEN** rows have no icons and the editor has no icon picker

### Requirement: Stable order when completing
Ticking or unticking a habit or a task SHALL NOT change the order of the list. Habits and tasks SHALL each stay in the order they were added.

#### Scenario: Tick the first task
- **WHEN** the user ticks the first of three open tasks
- **THEN** it stays first in the Tasks section

### Requirement: Done items crossed off
A habit done today and a task done today SHALL be shown with a hand-drawn-style line across the name in the accent color (the launcher's text color before Android 12). The name SHALL be shown in the launcher's dimmed text color and the icon SHALL keep its normal color. Ticking SHALL draw the line on across the name, and unticking SHALL erase it.

#### Scenario: Tick a habit
- **WHEN** the user ticks "Gym"
- **THEN** a line is drawn across "Gym" in the accent color and the text turns to the dimmed color

#### Scenario: Untick
- **WHEN** the user taps a done task again
- **THEN** the line is erased and the task looks open

### Requirement: Today's summary on the home screen
On Android 12 and newer, the home screen SHALL show a small line under the screen time text, or in its place when screen time is not shown: the default habit icon with the number of habits left today, then the default task icon with the number of open tasks (the Habits screen's order), icons in the accent color. The line SHALL be hidden when there are no tasks and no habits due today, and on Android 11 and older.

#### Scenario: Under screen time
- **WHEN** screen time is shown and there are 2 open tasks and 3 habits left today
- **THEN** a line reading habit icon 3 / task icon 2 is shown under the screen time

#### Scenario: Without screen time
- **WHEN** screen time is not shown
- **THEN** the line takes the place where screen time would be

#### Scenario: Counts update
- **WHEN** the user ticks a habit in Habits and returns home
- **THEN** the habit count is one lower

#### Scenario: Nothing today
- **WHEN** there are no tasks and no habits due today
- **THEN** the line is not shown

### Requirement: Habits left today
A habit SHALL count as left today while it is due today and not ticked today. An N-per-week habit SHALL also stop counting once its weekly target is met.

#### Scenario: Ticked today
- **WHEN** a daily habit is ticked today
- **THEN** it is not counted

#### Scenario: Weekly target met
- **WHEN** a 2-per-week habit was ticked twice earlier this week and not today
- **THEN** it is not counted
