package vn.noads.player

import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import androidx.media3.ui.PlayerControlView
import kotlin.math.hypot

/**
 * A single, persistent Media3 view. Observe the stream before its children (including
 * the play button), without stealing taps, long presses, side gestures or the seek bar.
 */
@androidx.annotation.OptIn(UnstableApi::class)
internal class WatchFrame(context: Context) : FrameLayout(context) {
    val video = PlayerView(context).also { addView(it, LayoutParams(-1, -1)) }
    fun bindQueue(service: PlaybackService) {
        val controls = video.findViewById<PlayerControlView>(androidx.media3.ui.R.id.exo_controller)
        if (video.useController) {
            // Observe queue/activeId in AndroidView.update and refresh native button availability.
            val queue = service.watchControls
            queue.updateQueue()
            if (controls.player !== queue) controls.player = queue
        }
    }

    // In Media3 1.6.1 setFullscreenButtonState also invokes the button listener.
    // Record the layout first, so a rotation cannot masquerade as a user click.
    var layoutFullscreen = false
        set(value) {
            field = value
            video.setFullscreenButtonState(value)
        }
    var enabledSwipe = false
    var onDrag: (Float?) -> Unit = {}
    var onMode: (Boolean) -> Unit = {}
    var focusedVideo = false
        set(value) {
            if (value == field) return
            field = value
            video.setControllerAnimationEnabled(!value)
            video.controllerAutoShow = !value
            video.controllerShowTimeoutMs = if (value) 3000 else 5000
            video.hideController()
        }

    private val density = resources.displayMetrics.density
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var originX = 0f
    private var originY = 0f
    private var swipe: FocusSwipe? = null
    private var captured = false

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN) {
            captured = false
            originX = event.rawX
            originY = event.rawY
            swipe =
                if (FocusSwipe.canStart(
                    event.x / density, event.y / density, width / density, height / density,
                    enabledSwipe, video.isControllerFullyVisible,
                )) FocusSwipe(focusedVideo, height / density)
                else null
        }
        val gesture = swipe
        if (gesture == null) return captured || super.dispatchTouchEvent(event)
        // raw coordinates are stable while this view follows the pointer.
        val dx = (event.rawX - originX) / density
        val dy = (event.rawY - originY) / density
        val cancelled = action == MotionEvent.ACTION_CANCEL || event.pointerCount != 1 ||
            !enabledSwipe || (!captured && event.eventTime - event.downTime >= ViewConfiguration.getLongPressTimeout())
        if (cancelled || action == MotionEvent.ACTION_UP) {
            swipe = null
            if (captured) {
                onDrag(null)
                if (!cancelled) onMode(gesture.finish(dx, dy, false))
                return true
            }
        } else if (action == MotionEvent.ACTION_MOVE) {
            if (!captured && hypot(dx, dy) * density > slop) {
                if (!gesture.accepts(dx, dy)) {
                    swipe = null
                    return super.dispatchTouchEvent(event)
                }
                val cancel = MotionEvent.obtain(event)
                cancel.action = MotionEvent.ACTION_CANCEL
                super.dispatchTouchEvent(cancel)
                cancel.recycle()
                captured = true
                video.hideController()
            }
            if (captured) {
                onDrag(gesture.progress(dy))
                return true
            }
        }
        return super.dispatchTouchEvent(event)
    }
}
