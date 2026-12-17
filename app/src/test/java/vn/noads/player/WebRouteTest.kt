package vn.noads.player

import org.junit.Assert.*
import org.junit.Test

class WebRouteTest {
    private val id = "abcdefghijk"
    private val hls = Source("https://example.org/a", hls = true)
    private val direct = Source("https://example.org/b", 360)
    private val split = Source("https://example.org/c", 720, "https://example.org/sound")
    private val choices = listOf(hls, direct, split)

    @Test
    fun watch() {
        assertEquals("https://m.youtube.com/watch?v=abcdefghijk&t=42s", WebRoute.watch(id, 42999))
    }

    @Test
    fun start() {
        assertEquals("https://m.youtube.com/watch?v=abcdefghijk", WebRoute.watch(id, -1))
    }

    @Test
    fun badId() {
        assertNull(WebRoute.watch("1234567890&", 0))
        assertNull(WebRoute.watch(null, 0))
    }

    @Test
    fun hosts() {
        assertTrue(WebRoute.allowed("https://m.youtube.com/watch?v=$id"))
        assertTrue(WebRoute.allowed(Rules.url(id)))
    }

    @Test
    fun rejectOtherTargets() {
        listOf(
                "https://youtube.com.evil.org",
                "http://youtube.com",
                "https://x@youtube.com",
                "file:///data",
                "intent://watch",
                "https://youtube.com:9000",
                "not a url",
            )
            .forEach { assertFalse(WebRoute.allowed(it)) }
    }

    @Test
    fun alternateTransport() {
        assertEquals(1, PlaybackPolicy.alternative(choices, 0, setOf(0), 403))
        assertEquals(0, PlaybackPolicy.alternative(choices, 2, setOf(2), 403))
    }

    @Test
    fun bound() {
        assertNull(PlaybackPolicy.alternative(choices, 1, setOf(0, 1), 403))
    }

    @Test
    fun sameTransport() {
        assertNull(
            PlaybackPolicy.alternative(listOf(direct, direct.copy(height = 720)), 0, setOf(0), 403)
        )
    }

    @Test
    fun splitFallback() {
        assertEquals(1, PlaybackPolicy.alternative(listOf(direct, split), 0, setOf(0), 403))
    }

    @Test
    fun otherFailures() {
        assertEquals(2, PlaybackPolicy.alternative(choices, 1, setOf(0, 1), 500))
    }
}
