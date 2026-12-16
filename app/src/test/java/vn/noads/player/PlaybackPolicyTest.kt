package vn.noads.player

import org.junit.Assert.*
import org.junit.Test

class PlaybackPolicyTest {
    @Test fun portraitRatio() = assertEquals(562, PlaybackPolicy.ratio(1080, 1920))

    @Test fun wideRatio() = assertEquals(2380, PlaybackPolicy.ratio(4000, 500))

    @Test fun narrowRatio() = assertEquals(420, PlaybackPolicy.ratio(50, 800))

    @Test fun missingRatio() = assertEquals(1778, PlaybackPolicy.ratio(0, 0))

    val low = Source("https://host/360", 360)
    val mid = Source("https://host/720", 720)
    val split = Source("https://host/hd", 720, "https://host/audio")

    @Test
    fun alternatives() =
        assertEquals(listOf(mid, split, low), PlaybackPolicy.sources(listOf(low, split, mid, mid)))

    @Test
    fun cleartext() =
        assertTrue(
            PlaybackPolicy.sources(listOf(Source("http://host"), mid.copy(audio = "http://host")))
                .isEmpty()
        )

    @Test
    fun live() {
        val hls = Source("https://host/list", hls = true)
        assertEquals(hls, PlaybackPolicy.sources(listOf(mid, hls)).first())
    }

    @Test fun wraps() = assertEquals(0, PlaybackPolicy.next(3, 2, setOf(2)))

    @Test fun exhausted() = assertNull(PlaybackPolicy.next(2, 1, setOf(0, 1)))

    @Test fun invalid() = assertNull(PlaybackPolicy.next(0, 0, emptySet()))

    @Test fun nearEnd() = assertEquals(0L, PlaybackPolicy.bookmark(9000, 10000))

    @Test fun normal() = assertEquals(2300L, PlaybackPolicy.bookmark(2300, 10000))
}
