package vn.noads.player

import org.junit.Assert.*
import org.junit.Test

class FocusSwipeTest {
    private fun start(x: Float, y: Float, enabled: Boolean = true, controls: Boolean = true) =
        FocusSwipe.canStart(x, y, 400f, 225f, enabled, controls)

    @Test fun onlyMiddleColumn() {
        assertTrue(start(200f, 72f))
        assertFalse(start(151f, 72f))
        assertFalse(start(249f, 72f))
    }

    @Test fun excludesSystemEdgeAndVisibleSeekBar() {
        assertFalse(start(200f, 12f))
        assertFalse(start(200f, 180f))
        assertTrue(start(200f, 180f, controls = false))
        assertFalse(start(200f, 218f, controls = false))
    }

    @Test fun lockedOrUnavailable() = assertFalse(start(200f, 90f, enabled = false))

    @Test fun intentionalDownDrag() {
        val entry = FocusSwipe(false, 225f)
        assertTrue(entry.finish(5f, 50f, false))
        assertFalse(entry.finish(5f, 48f, false))
        assertFalse(entry.finish(50f, 55f, false))
        assertFalse(entry.finish(0f, -150f, false))
    }

    @Test fun cancellationNeverChangesMode() {
        assertFalse(FocusSwipe(false, 225f).finish(0f, 100f, true))
        assertTrue(FocusSwipe(true, 800f).finish(0f, -120f, true))
    }

    @Test fun onlyUpExitsFocused() {
        val exit = FocusSwipe(true, 800f)
        assertFalse(exit.finish(2f, -90f, false))
        assertTrue(exit.finish(2f, -70f, false))
        assertTrue(exit.finish(2f, 100f, false))
    }

    @Test fun interactiveProgressIsBoundedAndReversible() {
        val enter = FocusSwipe(false, 225f)
        val exit = FocusSwipe(true, 225f)
        assertEquals(1f, enter.progress(900f), 0f)
        assertEquals(0f, exit.progress(-900f), 0f)
        assertTrue(enter.progress(32f) in 0.1f..0.5f)
        assertEquals(1f, enter.progress(32f) + exit.progress(-32f), .001f)
    }
    @Test fun doubleTapSeekKeepsControlsAndSystemEdgesSeparate() {
        fun side(x: Float, y: Float = 85f, controls: Boolean = true) =
            seekTapSide(x, y, 400f, 225f, controls)
        assertEquals(-1, side(80f))
        assertEquals(1, side(320f))
        assertEquals(0, side(200f))
        assertEquals(0, side(12f))
        assertEquals(0, side(389f))
        assertEquals(0, side(80f, 12f))
        assertEquals(0, side(80f, 180f))
        assertEquals(-1, side(80f, 180f, controls = false))
    }
}
