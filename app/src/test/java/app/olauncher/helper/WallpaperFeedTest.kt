package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperFeedTest {
    private val feed = """{
        "0_0": {"dark": "https://a/d1", "light": "https://a/l1"},
        "1_1": {"dark": "https://a/d2", "light": "https://a/l1"},
        "1_2": {"dark": "", "light": "https://a/l2"},
        "1_3": {"dark": "https://a/d1", "light": "https://a/l1"}
    }"""

    // Sorted, as the JVM's org.json doesn't keep the feed's order
    @Test
    fun `lists each wallpaper of the type once and skips blanks`() {
        assertEquals(listOf("https://a/d1", "https://a/d2"), parseWallpaperUrls(feed, "dark").sorted())
        assertEquals(listOf("https://a/l1", "https://a/l2"), parseWallpaperUrls(feed, "light").sorted())
    }

    @Test
    fun `only Unsplash previews are resized`() {
        assertEquals(
            "https://images.unsplash.com/photo-1?w=300&q=60",
            wallpaperPreviewUrl("https://images.unsplash.com/photo-1?w=2000&q=99")
        )
        assertEquals("https://i.redd.it/x.jpg", wallpaperPreviewUrl("https://i.redd.it/x.jpg"))
    }
}
