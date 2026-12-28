# Proposal

## Why

With "Daily new wallpaper" on, the user gets whichever wallpaper the day brings: a better one can't be picked, and one they like is replaced the next day. They want to browse the daily wallpapers, pick one, and keep it.

## What Changes

- A new "Choose wallpaper" entry in settings, below "Daily new wallpaper", opens a grid of the daily wallpapers for the current theme (dark or light).
- Tapping a wallpaper asks for confirmation, then sets it on the home and lock screens.
- Choosing a wallpaper turns "Daily new wallpaper" off, so the choice stays until the user turns that option on again.
- "Daily new wallpaper" itself works as before.

## Capabilities

### New Capabilities
- `daily-wallpaper`: browsing the daily wallpapers, choosing one, and how a chosen wallpaper and the daily update option affect each other.

### Modified Capabilities

## Impact

- Settings screen (new entry), a new wallpaper grid screen in the navigation graph, `MainViewModel`, the wallpaper helpers in `Utils.kt`, `WallpaperWorker`, `strings.xml`.
- Network: previews are downloaded from the image hosts the app already uses for daily wallpapers, only while the grid is open.
- No new permission, dependency or stored setting.
