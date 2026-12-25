# Proposal

## Why

The Habits screen lists only the habits due today. A habit scheduled for another weekday (e.g. Saturday, seen on a Friday) can't be reached, so a mistake in its name, days or reminder can't be fixed and it can't be deleted until its day comes.

## What Changes

- A small "All" toggle in the Habits screen header shows every habit, not only those due today.
- Habits not due today are shown with their scheduled days instead of a tick and can't be ticked; their long-press menu (Progress, Edit, Delete) works as usual.
- The toggle is temporary: it is off whenever the Habits screen is opened again.

## Capabilities

### New Capabilities

### Modified Capabilities
- `habit-tracking`: the list of habits due today can be widened on demand to all habits.

## Impact

- `HabitsFragment` (list filter, row binding), `fragment_habits.xml` (header toggle), `strings.xml`. No data or storage change.
