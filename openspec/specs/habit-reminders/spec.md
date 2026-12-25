# habit-reminders Specification

## Purpose
Notifies the user at a chosen time of day to complete a habit, so habits are not forgotten.

## Requirements

### Requirement: Set a reminder time
Each habit SHALL optionally have one reminder time of day (hour and minute). The user SHALL be able to set, change, or remove it when editing the habit.

#### Scenario: Add a reminder
- **WHEN** the user sets the reminder for "Read" to 21:00
- **THEN** the habit shows a reminder at 21:00

### Requirement: Reminder notification
At the reminder time, the app SHALL show a notification naming the habit, but only if the habit is due that day and not yet ticked. For an N-per-week habit, it SHALL also stay silent once this week's target is met. Tapping the notification SHALL open the Habits screen.

#### Scenario: Due and not done
- **WHEN** it is 21:00 and "Read" (daily) is not ticked today
- **THEN** a notification "Read" is shown

#### Scenario: Already done
- **WHEN** it is 21:00 and "Read" is already ticked today
- **THEN** no notification is shown

#### Scenario: Weekly habit ticked today
- **WHEN** it is 20:00 and "Run" (3 per week, 1 done this week) was ticked today
- **THEN** no notification is shown

#### Scenario: Not due today
- **WHEN** a Mon-only habit has a reminder and today is Tuesday
- **THEN** no notification is shown

#### Scenario: Tap opens Habits
- **WHEN** the user taps a reminder notification
- **THEN** the launcher opens on the Habits screen

### Requirement: Reminders survive reboot and edits
Reminders SHALL keep firing after a device reboot, after the launcher is updated or force-stopped, and after its data is restored on a new device. Changing or removing a reminder, or deleting its habit, SHALL take effect immediately.

#### Scenario: After reboot
- **WHEN** the device reboots
- **THEN** the next reminder still fires at its set time

#### Scenario: After force-stop
- **WHEN** the user force-stops the launcher and it starts again
- **THEN** the next reminder still fires at its set time

#### Scenario: Removed reminder
- **WHEN** the user removes the reminder from a habit
- **THEN** no further notifications for that habit are shown

### Requirement: Notification permission
On Android versions that require runtime permission for notifications, the app SHALL ask for it when the user first sets a reminder, and not before. If the permission is denied, the reminder SHALL still be saved, and the user SHALL be told that notifications are blocked.

#### Scenario: Permission denied
- **WHEN** the user sets a reminder and denies the notification permission
- **THEN** the reminder is saved and a message says notifications are blocked

### Requirement: Reminder timing tolerance
A reminder SHALL fire within 15 minutes after its set time. Exact-to-the-minute delivery is not required.

#### Scenario: Battery saving
- **WHEN** the device is idle at the reminder time
- **THEN** the notification appears no later than 15 minutes after the set time
