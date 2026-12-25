# Design

## Context

`HabitsFragment.render()` filters habits with `HabitStats.isDue(it, today)`; edit and delete are reached only through a row's long-press menu, so a habit that isn't listed can't be edited.

## Goals / Non-Goals

**Goals:**
- Reach every habit for editing or deletion on any day, with one tap.

**Non-Goals:**
- Ticking a habit on a day it isn't due, or a separate "manage habits" screen.

## Decisions

- **Toggle in the header**: an "All" text (TextSmallBold) left of "+", dimmed when off and full color when on, like the editor's option toggles. *Alternative:* tapping the "Habits" label — less clutter, but nothing hints that it can be tapped.
- **State**: a fragment field, not a pref. Leaving Habits pops the fragment, so a new one starts with it off; it survives only a configuration change of the open screen if at all, which is acceptable.
- **Not-due rows**: the `detail` text shows the scheduled weekdays in locale order and short names (e.g. "Sat", "Mon, Wed"); the name is not struck and the tap does nothing. The long-press menu is unchanged.
- **Order**: habits keep the order added, due or not, so turning "All" on only inserts rows.

## Risks / Trade-offs

- [A dimmed or unstruck not-due row might look like an open habit] → the days in the detail text say why it isn't tickable.
