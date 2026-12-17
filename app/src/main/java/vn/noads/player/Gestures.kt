package vn.noads.player

import android.annotation.SuppressLint
import android.provider.Settings
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.Toast
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import kotlin.math.abs

@SuppressLint("ClickableViewAccessibility")
@androidx.annotation.OptIn(UnstableApi::class)
fun PlayerView.gestures(activity: MainActivity, s: PlaybackService) {
    var boosting = false
    var startLevel = 1f
    var startVolume = 1f
    var hint: Toast? = null
    fun notice(text: String) {
        hint?.cancel()
        hint = Toast.makeText(activity, text, Toast.LENGTH_SHORT).also { it.show() }
    }
    val config = ViewConfiguration.get(context)
    val density = resources.displayMetrics.density
    var doubleTapSide = 0
    var secondX = 0f
    var secondY = 0f
    fun side(e: MotionEvent) = seekTapSide(
        e.x / density, e.y / density, width / density, height / density, isControllerFullyVisible,
    )
    val detector =
        GestureDetector(
            activity,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onDown(e: MotionEvent): Boolean {
                    val brightness = activity.window.attributes.screenBrightness
                    startLevel =
                        if (brightness >= 0) brightness
                        else
                            Settings.System.getInt(
                                activity.contentResolver,
                                Settings.System.SCREEN_BRIGHTNESS,
                                150,
                            ) / 255f
                    startVolume = s.player.volume
                    return true
                }

                override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                    if (isControllerFullyVisible) hideController() else showController()
                    return true
                }

                override fun onDoubleTap(e: MotionEvent): Boolean {
                    doubleTapSide = side(e)
                    return true
                }

                override fun onDoubleTapEvent(e: MotionEvent): Boolean {
                    when (e.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            if (side(e) != doubleTapSide) doubleTapSide = 0
                            secondX = e.x
                            secondY = e.y
                        }
                        MotionEvent.ACTION_MOVE -> if (
                            kotlin.math.hypot(e.x - secondX, e.y - secondY) > config.scaledTouchSlop
                        ) doubleTapSide = 0
                        MotionEvent.ACTION_UP -> {
                            val direction = doubleTapSide
                            doubleTapSide = 0
                            if (direction != 0 && direction == side(e) &&
                                e.eventTime - e.downTime < ViewConfiguration.getLongPressTimeout() &&
                                kotlin.math.hypot(e.x - secondX, e.y - secondY) <= config.scaledTouchSlop &&
                                s.seekBy(direction * 10_000L)
                            ) notice(if (direction > 0) "+10 giây" else "−10 giây")
                        }
                        else -> doubleTapSide = 0
                    }
                    return true
                }

                override fun onLongPress(e: MotionEvent) {
                    if (doubleTapSide == 0 && isAttachedToWindow && s.player.isPlaying) {
                        boosting = true
                        s.player.setPlaybackSpeed(2f)
                        notice("2×")
                    }
                }

                override fun onScroll(
                    first: MotionEvent?,
                    e: MotionEvent,
                    distanceX: Float,
                    distanceY: Float,
                ): Boolean {
                    if (first == null || height == 0 || width == 0) return false
                    val diff = (first.y - e.y) / height
                    val ratio = first.x / width
                    if (abs(first.y - e.y) < abs(first.x - e.x)) return false
                    if (ratio < .38f) {
                        activity.window.attributes =
                            activity.window.attributes.apply {
                                screenBrightness = (startLevel + diff).coerceIn(.03f, 1f)
                            }
                    } else if (ratio > .62f && (s.timer == 0 || s.timer > 30)) {
                        s.player.volume = (startVolume + diff).coerceIn(0f, 1f)
                    }
                    return true
                }
            },
        )
    setOnTouchListener { _, event ->
        if (activity.mini) return@setOnTouchListener false
        detector.onTouchEvent(event)
        if (
            boosting &&
                (event.actionMasked == MotionEvent.ACTION_UP ||
                    event.actionMasked == MotionEvent.ACTION_CANCEL)
        ) {
            s.player.setPlaybackSpeed(s.speed)
            boosting = false
        }
        true
    }
}
