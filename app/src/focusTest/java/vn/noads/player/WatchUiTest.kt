package vn.noads.player

import android.content.ComponentName
import android.content.Intent
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.media3.common.MediaItem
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
    @Test fun enterTapExitAndBackKeepPlayer() {
        val app = RuntimeEnvironment.getApplication()
        val service = Robolectric.buildService(PlaybackService::class.java).create()
        val playback = service.get()
        val clip = Clip("abcdefghijk", "Fixture")
        for ((name, value) in listOf("setActiveId" to clip.id, "setPlayback" to Playback(clip, emptyList()))) {
            PlaybackService::class.java.getDeclaredMethod(name, value.javaClass)
                .apply { isAccessible = true }.invoke(playback, value)
        }
        playback.pending = false
        val player = playback.player
        player.setMediaItem(MediaItem.fromUri("file:///test.mp4"), 23456L)
        val binder = playback.onBind(Intent(app, PlaybackService::class.java).setAction(PlaybackService.LOCAL))
        shadowOf(app).setComponentNameAndServiceForBindService(ComponentName(app, PlaybackService::class.java), binder)
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val bitmap = android.graphics.Bitmap.createBitmap(400, 800, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        fun waitForUi(ms: Long = 700) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
            // AndroidView placement runs on the Compose draw pass, not just on the looper.
            activity.window.decorView.draw(canvas)
        }
        fun find(v: View): WatchFrame? {
            if (v is WatchFrame) return v
            if (v is ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i))?.let { return it }
            return null
        }
        waitForUi()
        val frame = requireNotNull(find(activity.window.decorView))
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
            waitForUi()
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
        waitForUi(4000)
        assertFalse(original.isControllerFullyVisible)
        // A programmatic update to the fullscreen icon must not act as a user click.
        fun rotate(landscape: Boolean) {
            val config = android.content.res.Configuration(activity.resources.configuration)
            config.orientation = if (landscape) android.content.res.Configuration.ORIENTATION_LANDSCAPE
                                 else android.content.res.Configuration.ORIENTATION_PORTRAIT
            config.screenWidthDp = if (landscape) 800 else 400
            config.screenHeightDp = if (landscape) 400 else 800
            controller.configurationChange(config)
            waitForUi()
            assertSame(activity, controller.get())
            assertSame(frame, find(activity.window.decorView))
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
        waitForUi()
        assertFalse(frame.focusedVideo)
        assertSame(frame, find(activity.window.decorView))
        assertSame(original, frame.video)
        assertSame(player, original.player)
        assertEquals(23456L, player.currentPosition)
        activity.onBackPressedDispatcher.onBackPressed()
        waitForUi()
        assertNull(find(activity.window.decorView))
        assertEquals(clip.id, playback.activeId)
        controller.pause().stop().destroy()
        service.destroy()
    }
}
