# home-swipe-gestures Specification

## Purpose
Defines what horizontal swipes on the home screen do: launch a chosen app, open the built-in Habits screen, or nothing.

## Requirements

### Requirement: Swipe side can open Habits
The settings SHALL offer one "Habits swipe" option with the values Off, Left and Right. When it is Left or Right, swiping that way on the home screen SHALL open the built-in Habits screen instead of launching the app configured for that side, even if that side's app swipe is disabled.

#### Scenario: Right swipe set to Habits
- **WHEN** "Habits swipe" is Right and the user swipes right on the home screen
- **THEN** the Habits screen opens and no app is launched

#### Scenario: Other side unchanged
- **WHEN** "Habits swipe" is Right and the user swipes left
- **THEN** the left swipe behaves as it did before (launches its app, or nothing if disabled)

### Requirement: Habits setting defaults off and keeps app choice
"Habits swipe" SHALL default to Off. Setting it to Off, or moving it to the other side, SHALL restore launching the app previously configured for that side, without asking the user to pick it again.

#### Scenario: Fresh install
- **WHEN** the launcher is installed or updated and the user has not changed the setting
- **THEN** left and right swipes behave exactly as before this change

#### Scenario: Turn Habits off again
- **WHEN** the user changes "Habits swipe" from Right to Off
- **THEN** swiping right launches the app that was configured for the right swipe before Habits was turned on

### Requirement: Settings show the current swipe target
The settings screen SHALL show, for each swipe side, whether it opens Habits or which app it launches.

#### Scenario: Label reflects Habits
- **WHEN** "Habits swipe" is Left and the user opens settings
- **THEN** the left swipe entry reads "Habits" instead of an app name

### Requirement: Swipe back from Habits to home
On the Habits screen, a horizontal swipe in the opposite direction of the swipe that opens Habits SHALL return to the home screen. A swipe in the same direction SHALL do nothing. When "Habits swipe" is Off (Habits was opened from a reminder), a horizontal swipe in either direction SHALL return home. A swipe that starts on a habit or task row SHALL NOT tick that row.

#### Scenario: Opened by left swipe
- **WHEN** "Habits swipe" is Left and the user swipes right on the Habits screen
- **THEN** the home screen is shown again

#### Scenario: Same direction
- **WHEN** "Habits swipe" is Left and the user swipes left on the Habits screen
- **THEN** the Habits screen stays open

#### Scenario: Swipe across a row
- **WHEN** the user swipes back starting on a habit row
- **THEN** the home screen is shown and the habit's tick is unchanged

#### Scenario: Opened from a reminder
- **WHEN** "Habits swipe" is Off and the user swipes left or right on the Habits screen
- **THEN** the home screen is shown again
