# Tasks

## 1. Wallpaper helpers

- [x] 1.1 In `Utils.kt`, split the feed download out of `getTodaysWallpaper()` (keeping its backup fallback), move `checkWallpaperType()` there from `WallpaperWorker`, and add timeouts to the feed and image downloads; verify `./gradlew assembleDebug` passes and turning "Daily new wallpaper" on still sets today's wallpaper
- [x] 1.2 Add a pure function giving the distinct, non-blank URLs of a type from the feed text, and one giving the preview URL; verify with a unit test covering dark/light, duplicates, a blank entry, and Unsplash and other hosts (compare lists without order: the JVM `org.json` doesn't keep it)
- [x] 1.3 Add a sample size parameter, default 1, to `getBitmapFromURL()`; verify `setWallpaper()` still sets a full-resolution image

## 2. Setting a chosen wallpaper

- [x] 2.1 In `MainViewModel`, add choosing a wallpaper: set it in `viewModelScope`, on success call `cancelWallpaperWorker()` and fire an event, on failure show a toast; cancel a running choice on a new one and in `setWallpaperWorker()`; verify the build passes (behavior is checked in 4.1 and 4.2)

## 3. Wallpaper grid

- [x] 3.1 Add `WallpaperFragment` with its layout, cell layout, strings and navigation destination: 3-column grid, loading and failed texts, previews loaded per cell with cancellation and an `LruCache`, a content description on each cell; verify on the emulator that the grid scrolls smoothly to the end and shows the right images after fast scrolling
- [x] 3.2 On tap, show the confirmation dialog; on confirm, start the choice, show the "will update shortly" toast and return to settings; verify that closing the dialog changes nothing
- [x] 3.3 Add the "Choose wallpaper" row to `fragment_settings.xml` and `SettingsFragment`, and refresh the daily On/Off label on the event from 2.1; verify the row opens the grid with daily on and off, and the label turns Off after a choice

## 4. Integration checks on the emulator

- [x] 4.1 With daily on, choose a wallpaper: it is set on home and lock screens and stays after moving the date forward a day, restarting the phone, and changing the theme with "Keep current"; turning daily on again sets today's wallpaper
- [x] 4.2 In airplane mode, opening the grid shows the failed text; going offline after the grid loads and confirming a choice shows the failure toast, with wallpaper and daily option unchanged; turning daily on while a choice downloads leaves daily on
- [x] 4.3 Check the grid in both dark and light themes, and run `./gradlew testDebugUnitTest`
