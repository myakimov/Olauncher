# Tasks

## 1. Show all habits

- [x] 1.1 Add the "All" toggle to the Habits header (portrait layout; Habits has no landscape layout) with its string, and a `showAll` field in `HabitsFragment`, off on each new view
- [x] 1.2 In `render()`, list every habit while `showAll` is on; for a not-due habit show its scheduled weekdays as the detail, no strike, and ignore taps, keeping the long-press menu
- [x] 1.3 Verify on the emulator: a habit for another weekday appears only with "All" on, shows its days, can't be ticked, can be edited and deleted from its menu, and "All" is off after going home and back
