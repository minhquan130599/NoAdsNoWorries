package vn.noads.player

import org.junit.Assert.*
import org.junit.Test

class VideoModeTest {
    @Test
    fun portraitBackKeepsVideoDocked() = assertEquals(VideoMode.DOCKED, VideoMode.AUTO.back(false))

    @Test fun enterFullscreenWhileUpright() = assertTrue(VideoMode.FULL.isWide(false))

    @Test fun rotatingExpandsVideo() = assertTrue(VideoMode.AUTO.isWide(true))

    @Test
    fun backFromLandscapeThenDock() {
        val normal = VideoMode.FULL.back(true)
        assertFalse(normal.isWide(true))
        assertEquals(VideoMode.DOCKED, normal.back(false))
    }

    @Test fun rotatingSearchDoesNotExpand() = assertFalse(VideoMode.DOCKED.isWide(true))

    @Test fun rotationInAutoReturnsToPortrait() = assertFalse(VideoMode.AUTO.isWide(false))
}
