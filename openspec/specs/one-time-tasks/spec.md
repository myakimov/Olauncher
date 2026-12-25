# one-time-tasks Specification

## Purpose
Lets the user jot down one-off tasks and check them off on the same screen as their daily habits.

## Requirements

### Requirement: Add and delete tasks
The Habits screen SHALL let the user add a one-time task with a non-empty title, and delete a task.

#### Scenario: Add a task
- **WHEN** the user adds the task "Call the bank"
- **THEN** it appears in the Habits screen's list

#### Scenario: Blank title
- **WHEN** the user tries to add a task with a blank title
- **THEN** no task is added

### Requirement: Tasks listed with habits
Open tasks SHALL appear on the Habits screen in the same list as today's habits, visually marked as tasks. They stay listed every day until completed.

#### Scenario: Open task carries over
- **WHEN** a task was added yesterday and not completed
- **THEN** it is still shown today

### Requirement: Complete a task
Ticking a task SHALL mark it done. A done task SHALL stay visible, shown as done, until the end of the day it was completed, and can be unticked during that time. After that day it SHALL no longer be shown.

#### Scenario: Complete and undo
- **WHEN** the user ticks "Call the bank" and taps it again the same day
- **THEN** the task is open again

#### Scenario: Gone next day
- **WHEN** a task was completed yesterday
- **THEN** it is not shown today

### Requirement: Tasks persist on device
Tasks SHALL be stored on the device and survive restarts, reboots and launcher updates, like habits.

#### Scenario: Survives restart
- **WHEN** the user adds a task and the launcher is restarted
- **THEN** the task is still listed
