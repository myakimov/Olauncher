package app.olauncher.helper

import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.UserHandle
import android.util.LruCache
import androidx.annotation.RequiresApi
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.drawable.toDrawable
import app.olauncher.R
import app.olauncher.data.AppModel

/** Finished icons, shared by the home screen and the app list. Limited to 8 MB. */
private val iconCache = object : LruCache<List<Any?>, Bitmap>(8 * 1024 * 1024) {
    override fun sizeOf(key: List<Any?>, value: Bitmap) = value.byteCount
}

/** Loads and tints the icon of an app or pinned shortcut. Slow, call it off the main thread. */
@RequiresApi(Build.VERSION_CODES.S)
fun Context.loadTintedIcon(appModel: AppModel, size: Int): Drawable? {
    val launcherApps = getSystemService(LauncherApps::class.java)
    return try {
        when (appModel) {
            is AppModel.App -> {
                val activities = launcherApps.getActivityList(appModel.appPackage, appModel.user)
                (activities.find { it.componentName.className == appModel.activityClassName }
                    ?: activities.firstOrNull())?.let { getTintedIcon(it, size) }
            }

            is AppModel.PinnedShortcut -> {
                val query = LauncherApps.ShortcutQuery().apply {
                    setPackage(appModel.appPackage)
                    setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
                }
                launcherApps.getShortcuts(query, appModel.user)
                    ?.find { it.id == appModel.shortcutId }
                    ?.let { getTintedIcon(it, size) }
            }

            is AppModel.PrivateSpaceHeader -> null
        }
    } catch (e: Exception) {
        // E.g. the profile got locked or the app was just uninstalled
        e.printStackTrace()
        null
    }
}

fun Context.getTintedIcon(activity: LauncherActivityInfo, size: Int): Drawable? =
    // Every app update installs to a new path, so an updated icon is never served from the cache
    getCachedIcon(listOf(activity.componentName, activity.applicationInfo.sourceDir), activity.user, size) {
        activity.getIcon(0)
    }

@RequiresApi(Build.VERSION_CODES.N_MR1)
fun Context.getTintedIcon(shortcut: ShortcutInfo, size: Int): Drawable? =
    getCachedIcon(
        listOf(shortcut.`package`, shortcut.id, shortcut.lastChangedTimestamp), shortcut.userHandle, size
    ) {
        getSystemService(LauncherApps::class.java).getShortcutIconDrawable(shortcut, 0)
    }

/** The accent color icons are tinted with, light or dark to suit the UI. Null before Android 12, which has none. */
fun Context.accentColor(): Int? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    // The theme the views were drawn with, not the configuration: with configChanges="uiMode" the activity
    // isn't recreated, so the configuration can say dark (e.g. battery saver, bedtime) while the UI stays light
    val darkUi = getColorFromAttr(R.attr.primaryColor) == getColor(R.color.white)
    return getColor(
        if (darkUi) android.R.color.system_accent1_200
        else android.R.color.system_accent1_600
    )
}

/** Null before Android 12, which has no accent color. */
private fun Context.getCachedIcon(source: List<Any?>, user: UserHandle, size: Int, load: () -> Drawable?): Drawable? {
    val accent = accentColor() ?: return null
    val key = source + listOf(user, size, accent)
    val bitmap = iconCache.get(key)
        ?: tintIcon(load() ?: return null, user, size, accent).also { iconCache.put(key, it) }
    return bitmap.toDrawable(resources).apply { setBounds(0, 0, size, size) }
}

/** Draws the icon's main symbol in shades of the accent color. */
@RequiresApi(Build.VERSION_CODES.O)
private fun Context.tintIcon(icon: Drawable, userHandle: UserHandle, size: Int, accent: Int): Bitmap {
    val symbol = if (icon is AdaptiveIconDrawable) extractSymbol(icon, resources) ?: icon else icon
    // Every icon averages to the accent color, its own lighter and darker parts vary around that
    val contrast = .8f
    val average = averageLuminance(symbol)
    val red = .213f * contrast
    val green = .715f * contrast
    val blue = .072f * contrast
    val matrix = ColorMatrix(floatArrayOf(
        red, green, blue, 0f, Color.red(accent) - contrast * average,
        red, green, blue, 0f, Color.green(accent) - contrast * average,
        red, green, blue, 0f, Color.blue(accent) - contrast * average,
        // Fades out near-transparent overlays and shadows, they would show as a faint box
        0f, 0f, 0f, 1.34f, -86f,
    ))

    // Adds the work profile badge where needed
    val tintedIcon = packageManager.getUserBadgedIcon(symbol, userHandle).mutate()
    tintedIcon.colorFilter = ColorMatrixColorFilter(matrix)
    tintedIcon.setBounds(0, 0, size, size)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    tintedIcon.draw(Canvas(bitmap))
    return bitmap
}

/** Average brightness (0-255) of the solid parts of the icon, weighted like the tint in [tintIcon]. */
private fun averageLuminance(icon: Drawable): Float {
    val size = 48
    val pixels = IntArray(size * size)
    icon.toBitmap(size, size, Bitmap.Config.ARGB_8888).getPixels(pixels, 0, size, 0, 0, size, size)
    val solid = pixels.filter { Color.alpha(it) > 128 }
    if (solid.isEmpty()) return 255f
    return solid.map { .213f * Color.red(it) + .715f * Color.green(it) + .072f * Color.blue(it) }.average().toFloat()
}

/** Draws the icon without its background layer, cropped to the symbol. Null if there is nothing to draw. */
@RequiresApi(Build.VERSION_CODES.O)
private fun extractSymbol(icon: AdaptiveIconDrawable, resources: Resources): Drawable? {
    val monochrome = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) icon.monochrome else null
    val layer = monochrome?.mutate()?.apply { setTint(Color.WHITE) } ?: icon.foreground ?: return null

    val size = 192
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    // The mask keeps the usual icon shape when an app paints its whole icon in the foreground
    icon.setBounds(0, 0, size, size)
    canvas.clipPath(icon.iconMask)
    // Layers extend past the visible area on every side
    val extra = (size * AdaptiveIconDrawable.getExtraInsetFraction()).toInt()
    layer.setBounds(-extra, -extra, size + extra, size + extra)
    layer.draw(canvas)

    val pixels = IntArray(size * size)
    bitmap.getPixels(pixels, 0, size, 0, 0, size, size)
    val crop = Rect(size, size, -1, -1)
    pixels.forEachIndexed { i, pixel ->
        // Ignores faint shadows
        if (Color.alpha(pixel) > 64) {
            crop.left = minOf(crop.left, i % size)
            crop.top = minOf(crop.top, i / size)
            crop.right = maxOf(crop.right, i % size)
            crop.bottom = maxOf(crop.bottom, i / size)
        }
    }
    if (crop.right < 0) return null

    // Centered in a square so wide or tall symbols are not stretched
    val side = maxOf(crop.width(), crop.height()) + 1
    val square = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    Canvas(square).drawBitmap(
        bitmap,
        (side - 1 - crop.left - crop.right) / 2f,
        (side - 1 - crop.top - crop.bottom) / 2f,
        null
    )
    return square.toDrawable(resources)
}
