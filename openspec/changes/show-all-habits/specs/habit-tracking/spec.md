# Spec Delta

## MODIFIED Requirements

### Requirement: Habits due today
The Habits screen SHALL list, for today, every daily habit, every weekday habit scheduled for today's weekday, and every N-per-week habit, unless all habits are shown. Each item SHALL show whether it is ticked today. An N-per-week habit SHALL also show its progress this week (e.g. "2/3 this week").

#### Scenario: Weekday habit not due
- **WHEN** a habit is scheduled for Monday and Wednesday and today is Tuesday
- **THEN** the habit is not in today's list

#### Scenario: Weekly habit progress
- **WHEN** a 3-per-week habit was ticked on two earlier days this week
- **THEN** today's list shows it with "2/3 this week"

## ADDED Requirements

### Requirement: Show all habits
The Habits screen header SHALL have an "All" toggle. While it is on, the list SHALL show every habit in the order added, including habits not due today. A habit not due today SHALL show its scheduled weekdays instead of a tick, SHALL NOT be tickable, and SHALL offer the usual Progress, Edit and Delete actions. The toggle SHALL be off each time the Habits screen is opened.

#### Scenario: Edit a habit due another day
- **WHEN** today is Friday, the user turns on "All", and long-presses "Swim" (Saturday only)
- **THEN** the menu offers Progress, Edit and Delete for "Swim"

#### Scenario: Not-due habit shows its days
- **WHEN** "All" is on and "Swim" is scheduled for Saturday only, on a Friday
- **THEN** its row shows "Sat" and tapping it doesn't tick it

#### Scenario: Off again on return
- **WHEN** the user leaves the Habits screen with "All" on and opens it again
- **THEN** only today's habits are listed
