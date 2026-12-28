# Spec Delta

## Purpose

Lets users browse the launcher's daily wallpapers and keep one they like, and defines when the wallpaper changes by itself and when it does not.

## ADDED Requirements

### Requirement: Browse the daily wallpapers
Settings SHALL offer a "Choose wallpaper" entry, whether daily wallpapers are on or off, that opens a grid of previews of all daily wallpapers for the theme in use, each shown once.

#### Scenario: Dark theme
- **WHEN** the app uses the dark theme and the user opens "Choose wallpaper"
- **THEN** the grid shows the dark daily wallpapers, including those of days still to come

#### Scenario: Light theme
- **WHEN** the app uses the light theme and the user opens "Choose wallpaper"
- **THEN** the grid shows the light daily wallpapers

#### Scenario: Same wallpaper on several days
- **WHEN** a wallpaper is scheduled for more than one day
- **THEN** it appears once in the grid

#### Scenario: List cannot be loaded
- **WHEN** the user opens "Choose wallpaper" without a working connection
- **THEN** a message says the wallpapers couldn't be loaded, and the current wallpaper and the daily option are unchanged

### Requirement: Choose a wallpaper
Tapping a preview SHALL ask for confirmation, stating that daily wallpapers will be turned off. On confirmation the launcher SHALL set that wallpaper on the home and lock screens.

#### Scenario: Confirmed
- **WHEN** the user taps a preview and confirms
- **THEN** that wallpaper is set on the home and lock screens

#### Scenario: Dismissed
- **WHEN** the user taps a preview and closes the confirmation
- **THEN** the grid stays open and nothing changes

### Requirement: A chosen wallpaper stays
Once a chosen wallpaper is set, "Daily new wallpaper" SHALL be off and the launcher SHALL NOT replace the wallpaper by itself.

#### Scenario: Next day
- **WHEN** the user chose a wallpaper while daily wallpapers were on, and a new day starts
- **THEN** the chosen wallpaper is still set and settings show "Daily new wallpaper" as Off

#### Scenario: Restart
- **WHEN** the user chose a wallpaper and the phone or the launcher restarts
- **THEN** the chosen wallpaper is still set

#### Scenario: Theme change
- **WHEN** a chosen wallpaper is set and the user changes the app theme, choosing to keep the current wallpaper
- **THEN** the chosen wallpaper is still set

### Requirement: Daily wallpapers resume on request
Turning "Daily new wallpaper" on after choosing a wallpaper SHALL replace the chosen wallpaper with today's and resume daily changes.

#### Scenario: Turned on again
- **WHEN** a chosen wallpaper is set and the user turns "Daily new wallpaper" on, with a connection available
- **THEN** today's wallpaper replaces it shortly after, and it changes daily from then on

#### Scenario: Turned on while a choice is still downloading
- **WHEN** the user confirms a wallpaper and turns "Daily new wallpaper" on before it has been set
- **THEN** the choice is dropped and daily wallpapers stay on

### Requirement: A failed choice changes nothing
If the chosen wallpaper can't be downloaded or set, the launcher SHALL tell the user and leave both the current wallpaper and the "Daily new wallpaper" option as they were.

#### Scenario: Connection lost
- **WHEN** daily wallpapers are on and the download of a confirmed wallpaper fails
- **THEN** a message says the wallpaper couldn't be set, the current wallpaper stays, and daily wallpapers are still on
