# Design

## Context

- `getTodaysWallpaper()` (`Utils.kt`) downloads one JSON feed (about 73 KB) with 383 entries: `0_0`..`0_10` for the first days after install, then `month_day`. Each has a `dark` and a `light` URL. Checked on 2026-12-26: 300 distinct dark and 53 distinct light values, one of them blank (`1_30` dark). Nearly all are on `images.unsplash.com`; about 20 are on other hosts.
- `setWallpaper()` downloads a URL, scales it to the screen and sets it on home and lock screens, returning whether it worked.
- Everything that replaces the wallpaper unasked (`WallpaperWorker`, `MainActivity.onConfigurationChanged`, `HomeFragment.changeAppTheme`, `SettingsFragment.setAppTheme`) already checks `prefs.dailyWallpaper`. With it off, a theme change asks first.
- `cancelWallpaperWorker()` stops the worker, sets `dailyWallpaper` to false and clears `dailyWallpaperUrl`, so turning the option on later always sets today's wallpaper.
- The app has no image loading library.

## Goals / Non-Goals

**Goals:**
- Reuse the existing off state as "keep my wallpaper"; no second mode.
- Smooth scrolling through about 300 previews without a new dependency.

**Non-Goals:**
- Favorites, categories, full-screen preview, marking the current wallpaper, or choosing for only the home or lock screen.
- Offline browsing or a disk cache of previews.

## Decisions

- **A choice is "daily off"**: after `setWallpaper()` succeeds, call `cancelWallpaperWorker()`. No new pref. *Alternative:* a stored "pinned URL"; it would add a third state that every daily check has to know about.
- **Show the whole feed for the current theme**, in feed order, without blanks or duplicates. *Alternative:* only past days; that hides most wallpapers and leaves a new user with almost none.
- **Shared helpers**: split the feed download out of `getTodaysWallpaper()`, which keeps its fallback to the backup wallpaper. Move the worker's `checkWallpaperType()` to `Utils.kt` so the grid and worker agree on dark or light. A pure function turns feed text and type into the URL list, so it can be unit tested.
- **New `WallpaperFragment`** reached from settings: a `RecyclerView` with a 3-column `GridLayoutManager`, the same backdrop as Habits, and a text for the loading and failed states. *Alternative:* a dialog; too cramped for this many images.
- **Previews**: for Unsplash, replace the query with `?w=300&q=60` (measured on one image: 17 KB instead of 691 KB). Other hosts serve the original, decoded with `inSampleSize` 4 through a new default parameter of `getBitmapFromURL()`. Each load is a coroutine cancelled when its cell is recycled; an in-memory `LruCache` limited by bytes keeps recent ones. *Alternative:* Coil or Glide; a dependency for one screen.
- **Timeouts**: add connect and read timeouts to both downloads. They have none today, which would leave the grid loading forever on a bad connection.
- **Confirmation** through the existing `createDialog()`. A stray tap while scrolling would otherwise overwrite the user's wallpaper, which the app can't restore.
- **Setting runs in `viewModelScope`**: on confirm, show the existing "Your wallpaper will update shortly" toast and return to settings; leaving the screen doesn't cancel it. The view model shows the failure toast and, on success, fires an event that makes settings refresh its On/Off label.
- **The last action wins**: the view model keeps the running job; a new choice or `setWallpaperWorker()` cancels it.
- **Works when Olauncher isn't the default launcher**: that check exists to stop unasked dark wallpapers; here the user asked.

## Risks / Trade-offs

- [The feed or an image disappears] → a failed list shows a message; a failed preview leaves an empty cell; a failed choice changes nothing.
- [Previews use mobile data, about 5 MB for the full dark list] → they load only as cells scroll into view.
- [If the system kills the app during the download, the choice is lost] → accepted: nothing has changed and the user can choose again.
- [`setWallpaperWorker()` also runs on a theme change with daily on, so that drops a choice still downloading] → accepted: a window of a few seconds.
- [Unsplash changes its sizing parameters] → previews become larger or fail; setting a wallpaper uses the original URL and is unaffected.
