package vn.noads.player

import android.content.ComponentName
import android.content.Intent
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.source.SilenceMediaSource
import androidx.media3.ui.R as MediaUi
import androidx.media3.common.util.UnstableApi
import java.time.Duration
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Activity + Compose + real Media3 view, with a queued fixture instead of live playback. */
@androidx.annotation.OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class WatchUiTest {
    private class Fixture(title: String = "Fixture", prepared: Boolean = false) : AutoCloseable {
        private val app = RuntimeEnvironment.getApplication()
        private val service = Robolectric.buildService(PlaybackService::class.java).create()
        val playback = service.get()
        val clip = Clip("abcdefghijk", title)
        val player = playback.player
        private val binder = playback.onBind(Intent(app, PlaybackService::class.java).setAction(PlaybackService.LOCAL))
        val controller: org.robolectric.android.controller.ActivityController<MainActivity>
        val activity: MainActivity
        private val bitmap = android.graphics.Bitmap.createBitmap(400, 800, android.graphics.Bitmap.Config.ARGB_8888)
        private val canvas = android.graphics.Canvas(bitmap)

        init {
            for ((name, value) in listOf("setActiveId" to clip.id, "setPlayback" to Playback(clip, emptyList()))) {
                PlaybackService::class.java.getDeclaredMethod(name, value.javaClass)
                    .apply { isAccessible = true }.invoke(playback, value)
            }
            playback.pending = false
            if (prepared) {
                player.setMediaSource(SilenceMediaSource.Factory().setDurationUs(60_000_000L).createMediaSource(), 23456L)
                player.prepare()
            } else player.setMediaItem(MediaItem.fromUri("file:///test.mp4"), 23456L)
            shadowOf(app).setComponentNameAndServiceForBindService(ComponentName(app, PlaybackService::class.java), binder)
            controller = Robolectric.buildActivity(MainActivity::class.java).setup()
            activity = controller.get()
            waitForUi()
        }

        fun waitForUi(ms: Long = 700) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
            activity.window.decorView.draw(canvas)
        }
        fun find(v: View = activity.window.decorView): WatchFrame? {
            if (v is WatchFrame) return v
            if (v is ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i))?.let { return it }
            return null
        }
        fun touch(points: List<Pair<Float, Float>>, finish: Int = MotionEvent.ACTION_UP) {
            val down = SystemClock.uptimeMillis()
            points.forEachIndexed { i, (x, y) ->
                val action = when (i) {
                    0 -> MotionEvent.ACTION_DOWN
                    points.lastIndex -> finish
                    else -> MotionEvent.ACTION_MOVE
                }
                MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0).apply {
                    activity.dispatchTouchEvent(this)
                    recycle()
                }
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(22))
            }
        }

        override fun close() {
            controller.pause().stop().destroy()
            service.destroy()
        }
    }

    @Test fun enterTapExitAndBackKeepPlayer() = Fixture().use { fixture ->
        val controller = fixture.controller
        val activity = fixture.activity
        val playback = fixture.playback
        val clip = fixture.clip
        val player = fixture.player
        val frame = requireNotNull(fixture.find())
        val original = frame.video
        val height = frame.height
        fun touch(dy: Float, cancel: Boolean = false) {
            val t = SystemClock.uptimeMillis()
            val x = frame.width * .5f
            val y = frame.height * .36f
            fun event(action: Int, delta: Float, ms: Long) {
                val e = MotionEvent.obtain(t, t + ms, action, x, y + delta, 0)
                frame.dispatchTouchEvent(e)
                e.recycle()
            }
            event(MotionEvent.ACTION_DOWN, 0f, 0)
            if (dy != 0f) event(MotionEvent.ACTION_MOVE, dy, 60)
            event(if (cancel) MotionEvent.ACTION_CANCEL else MotionEvent.ACTION_UP, dy, 100)
            fixture.waitForUi()
        }
        touch(18f)
        assertFalse(frame.focusedVideo)
        touch(100f, cancel = true)
        assertFalse(frame.focusedVideo)
        touch(100f)
        assertTrue(frame.focusedVideo)
        assertTrue(activity.videoEdgeToEdge)
        assertEquals(activity.window.decorView.height, frame.height)
        assertEquals(activity.window.decorView.width, frame.width)
        assertFalse(original.isControllerFullyVisible)
        touch(0f)
        assertTrue(original.isControllerFullyVisible)
        fixture.waitForUi(4000)
        assertFalse(original.isControllerFullyVisible)
        // A programmatic update to the fullscreen icon must not act as a user click.
        fun rotate(landscape: Boolean) {
            val config = android.content.res.Configuration(activity.resources.configuration)
            config.orientation = if (landscape) android.content.res.Configuration.ORIENTATION_LANDSCAPE
                                 else android.content.res.Configuration.ORIENTATION_PORTRAIT
            config.screenWidthDp = if (landscape) 800 else 400
            config.screenHeightDp = if (landscape) 400 else 800
            controller.configurationChange(config)
            fixture.waitForUi()
            assertSame(activity, controller.get())
            assertSame(frame, fixture.find())
            assertEquals(landscape, frame.layoutFullscreen)
            assertTrue(frame.focusedVideo)
            assertSame(player, frame.video.player)
            assertEquals(23456L, player.currentPosition)
        }
        rotate(true)
        rotate(false)
        touch(-120f)
        assertFalse(frame.focusedVideo)
        assertEquals(height, frame.height)
        touch(100f)
        activity.onBackPressedDispatcher.onBackPressed()
        fixture.waitForUi()
        assertFalse(frame.focusedVideo)
        assertSame(frame, fixture.find())
        assertSame(original, frame.video)
        assertSame(player, original.player)
        assertEquals(23456L, player.currentPosition)
        activity.onBackPressedDispatcher.onBackPressed()
        fixture.waitForUi()
        assertNull(fixture.find())
        assertEquals(clip.id, playback.activeId)
    }

    @Test fun detailPullAfterScrollingMovesSamePlayerOnlyWhenOverscrollPassesThreshold() =
        Fixture(title = (1..26).joinToString("\n") { "Video title line $it" }).use { f ->
            val frame = requireNotNull(f.find())
            fun pull(vararg y: Float, x: Float = 80f, cancel: Boolean = false) {
                f.touch(y.map { x to it }, if (cancel) MotionEvent.ACTION_CANCEL else MotionEvent.ACTION_UP)
                f.waitForUi()
            }
            pull(440f, 454f, 466f, 466f)
            assertFalse(frame.focusedVideo)
            pull(440f, 478f, 560f, 560f, cancel = true)
            assertFalse(frame.focusedVideo)
            pull(440f, 478f, 560f, 560f, x = 8f)
            assertFalse(frame.focusedVideo)
            pull(580f, 541f, 450f, 450f)
            assertFalse(frame.focusedVideo)
            pull(360f, 389f, 425f, 425f)
            assertFalse(frame.focusedVideo)
            pull(360f, 410f, 485f, 560f, 650f, 650f)
            assertTrue(frame.focusedVideo)
            assertSame(f.player, frame.video.player)
            assertEquals(23456L, f.player.currentPosition)
        }

    @Test fun doubleTapSideSeeksWithControlsHiddenAndShownWithoutPressingPlay() =
        Fixture(prepared = true).use { f ->
            val frame = requireNotNull(f.find())
            val player = f.player
            repeat(15) {
                if (!player.isCurrentMediaItemSeekable) {
                    Thread.sleep(30)
                    f.waitForUi(50)
                }
            }
            assertTrue(player.isCurrentMediaItemSeekable)
            assertEquals(60_000L, player.duration)
            fun pair(x: Float, secondX: Float = x, cancel: Boolean = false) {
                val pos = IntArray(2).also(frame::getLocationInWindow)
                val y = pos[1] + frame.height * .28f
                f.touch(listOf((pos[0] + x) to y, (pos[0] + x) to y))
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(55))
                f.touch(listOf((pos[0] + secondX) to y, (pos[0] + secondX) to y),
                    if (cancel) MotionEvent.ACTION_CANCEL else MotionEvent.ACTION_UP)
                f.waitForUi()
            }
            frame.video.hideController()
            f.waitForUi(400)
            pair(340f)
            assertEquals(33456L, player.currentPosition)
            frame.video.showController()
            f.waitForUi()
            pair(64f)
            assertEquals(23456L, player.currentPosition)
            assertTrue(frame.video.isControllerFullyVisible)
            pair(340f, cancel = true)
            assertEquals(23456L, player.currentPosition)
            pair(200f)
            assertEquals(23456L, player.currentPosition)
            assertFalse(player.playWhenReady)
            frame.video.showController()
            f.waitForUi()
            assertTrue(frame.video.findViewById<View>(MediaUi.id.exo_play_pause).performClick())
            assertTrue(player.playWhenReady)
        }

    @Test fun nativeNextDispatchesAppQueueAndDisablesPreviousAtStart() = Fixture().use { f ->
        val next = Clip("fixture-next!", "Next (offline)")
        f.playback.queue = listOf(f.clip, next)
        val video = requireNotNull(f.find()).video
        video.showController()
        f.waitForUi()
        assertFalse(video.findViewById<View>(MediaUi.id.exo_prev).isEnabled)
        val button = video.findViewById<View>(MediaUi.id.exo_next)
        assertTrue(button.isEnabled)
        button.performClick()
        assertEquals(next.id, f.playback.activeId)
        assertEquals(listOf(f.clip, next), f.playback.queue)
    }

    @Test fun nativePreviousDispatchesAppQueueAndDisablesNextAtEnd() = Fixture().use { f ->
        val previous = Clip("fixture-prev!", "Previous (offline)")
        f.playback.queue = listOf(previous, f.clip)
        val video = requireNotNull(f.find()).video
        video.showController()
        f.waitForUi()
        assertFalse(video.findViewById<View>(MediaUi.id.exo_next).isEnabled)
        val button = video.findViewById<View>(MediaUi.id.exo_prev)
        assertTrue(button.isEnabled)
        button.performClick()
        assertEquals(previous.id, f.playback.activeId)
        assertEquals(listOf(previous, f.clip), f.playback.queue)
    }
}
