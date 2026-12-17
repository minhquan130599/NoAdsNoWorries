package vn.noads.player

import org.junit.Assert.*
import org.junit.Test

class PreviewTest {
    private val quality = AdaptiveQuality()
    private val choices = listOf(360, 720, 1080).map { Source("https://example.org/$it", it) }

    @Test
    fun upgradeNeedsTwoSamples() {
        assertNull(quality.sample(choices, 0, emptySet(), 7000000, 21000))
        assertEquals(2, quality.sample(choices, 0, emptySet(), 7000000, 24000))
        assertNull(quality.sample(choices, 2, emptySet(), 500000, 25000, true))
    }

    @Test
    fun unstable() {
        assertNull(quality.sample(choices, 1, emptySet(), 7000000, 21000))
        assertNull(quality.sample(choices, 1, emptySet(), 500000, 24000))
        assertEquals(0, quality.sample(choices, 1, emptySet(), 500000, 25000))
    }

    @Test
    fun stallSkipsFailures() {
        assertEquals(0, quality.sample(choices, 2, setOf(1), 0, 10000, true))
    }

    @Test
    fun noLowerQuality() {
        assertNull(quality.sample(choices, 0, emptySet(), 0, 10000, true))
    }

    @Test
    fun nativeHls() {
        assertNull(
            quality.sample(
                choices + Source("https://example.org/live", 720, hls = true),
                3,
                emptySet(),
                0,
                10000,
                true,
            )
        )
    }

    private val first = Clip("a", "Đêm guitar", "Phòng thu")
    private val second = Clip("b", "Piano", "Phòng thu")
    private val similar = Clip("c", "GUITAR acoustic")

    @Test
    fun rank() {
        assertEquals(
            listOf(second, similar),
            Suggestions.rank(
                listOf(first),
                listOf(similar, first, second, second, Clip("d", "Thể thao")),
            ),
        )
    }

    @Test
    fun noData() {
        assertTrue(Suggestions.rank(emptyList(), listOf(first)).isEmpty())
    }

    @Test
    fun noEmptyChannelMatch() {
        assertTrue(Suggestions.rank(listOf(similar), listOf(Clip("d", "Official video"))).isEmpty())
    }

    @Test
    fun upperBound() {
        assertEquals(
            10,
            Suggestions.rank(listOf(first), (1..22).map { second.copy(id = it.toString()) }).size,
        )
    }

    private val release =
        Release(
            "v1.5.0",
            "$repo/download/v1.5.0/NoAdsNoWorries-1.5.0.apk",
            "sha256:" + "a".repeat(64),
            1000,
        )

    @Test
    fun expectedAsset() {
        assertTrue(release.valid())
    }

    @Test
    fun foreignHost() {
        assertFalse(
            release.copy(url = release.url.replace("github.com", "github.com.example.org")).valid()
        )
    }

    @Test
    fun noHash() {
        assertFalse(release.copy(hash = "").valid())
    }

    @Test
    fun oversized() {
        assertFalse(release.copy(size = 104857601).valid())
    }

    private val current = Identity("app", "1.4.0", 140, setOf("a"))
    private val newer = current.copy(version = "1.5.0", code = 150)

    @Test
    fun valid() {
        assertTrue(current.accepts(newer, release.tag))
    }

    @Test
    fun unsigned() {
        assertFalse(current.accepts(newer.copy(signatures = emptySet()), release.tag))
    }

    @Test
    fun foreignSignature() {
        assertFalse(current.accepts(newer.copy(signatures = setOf("b")), release.tag))
    }

    @Test
    fun foreignPackage() {
        assertFalse(current.accepts(newer.copy(name = "other"), release.tag))
    }

    @Test
    fun downgrade() {
        assertFalse(current.accepts(newer.copy(code = 130), release.tag))
    }

    @Test
    fun wrongTag() {
        assertFalse(current.accepts(newer, "v1.6.0"))
    }
}
