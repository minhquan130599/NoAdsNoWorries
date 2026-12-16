package vn.noads.player

import org.junit.Assert.*
import org.junit.Test

class PlanTest {
    private val items = (1..70).map { Clip(it.toString(), "Clip $it") }
    private val sources = listOf(360, 720, 1080, 480).map { Source("https://example.org/$it", it) }

    @Test
    fun recentsStayBounded() {
        assertEquals(60, Plan.recent(items, items.last()).size)
    }

    @Test
    fun recentOnce() {
        assertEquals(listOf(items[1], items[0]), Plan.recent(items.take(2), items[1]))
    }

    @Test
    fun queueEnds() {
        assertNull(Plan.adjacent(items, "70", 1))
        assertNull(Plan.adjacent(items, "1", -1))
    }

    @Test
    fun unknownTrack() {
        assertNull(Plan.adjacent(items, null, 1))
        assertNull(Plan.adjacent(items, "missing", 1))
    }

    @Test
    fun queueMoves() {
        assertEquals("3", Plan.adjacent(items, "2", 1))
        assertEquals("1", Plan.adjacent(items, "2", -1))
    }

    @Test
    fun cappedNetwork() {
        assertEquals(3, Plan.quality(sources, 0, true))
    }

    @Test
    fun wifi() {
        assertEquals(2, Plan.quality(sources, 0, false))
    }

    @Test
    fun preferred() {
        assertEquals(1, Plan.quality(sources, 720, true))
        assertEquals(0, Plan.quality(sources, 144, false))
    }

    @Test
    fun adaptive() {
        assertEquals(
            4,
            Plan.quality(sources + Source("https://example.org/live", hls = true), 0, true),
        )
    }

    @Test
    fun seekBounds() {
        assertEquals(0L, Plan.seek(500, 10000, -10000))
        assertEquals(10000L, Plan.seek(9800, 10000, 10000))
    }

    @Test
    fun fadeBounds() {
        assertEquals(0f, Plan.fade(-100))
        assertEquals(.5f, Plan.fade(15000))
        assertEquals(1f, Plan.fade(35000))
    }

    @Test
    fun numericVersions() {
        assertTrue(Plan.newer("v1.10.0", "1.9.9"))
        assertFalse(Plan.newer("v0.9.9", "1.0.0"))
        assertFalse(Plan.newer("1.0.0", "1.0.0"))
    }

    @Test
    fun malformedVersion() {
        assertFalse(Plan.newer("v1/../1", "1.0.0"))
        assertFalse(Plan.newer("v2.0.0-beta", "1.0.0"))
    }
}
