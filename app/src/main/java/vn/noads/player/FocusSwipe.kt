package vn.noads.player

import kotlin.math.abs

/** Seek taps use the side panels. Leave the edges, center controls and scrub bar alone. */
internal fun seekTapSide(x: Float, y: Float, width: Float, height: Float, controls: Boolean): Int {
    val bottom = if (controls) 64f else 16f
    if (x < 24f || x >= width - 24f || y < 24f || y >= height - bottom) return 0
    return when {
        x < width * .38f -> -1
        x > width * .62f -> 1
        else -> 0
    }
}

/** Geometry is frozen at DOWN. Distances are in dp, independent of density and layout animation. */
internal class FocusSwipe(private val focused: Boolean, height: Float) {
    private val threshold = (.22f * height).coerceIn(42f, 86f)

    fun accepts(dx: Float, dy: Float): Boolean =
        abs(dy) > abs(dx) * 1.25f && (if (focused) dy < 0f else dy > 0f)

    fun progress(dy: Float): Float =
        ((if (focused) 1f else 0f) + dy / (threshold * 3f)).coerceIn(0f, 1f)

    fun finish(dx: Float, dy: Float, cancelled: Boolean): Boolean =
        if (!cancelled && accepts(dx, dy) && abs(dy) >= threshold) !focused else focused

    companion object {
        fun canStart(
            x: Float, y: Float, width: Float, height: Float,
            enabled: Boolean, controlsVisible: Boolean,
        ): Boolean {
            val bottom = if (controlsVisible) 64f else 16f
            return enabled && width > 0 && x / width in 0.38f..0.62f &&
                y >= 24f && y < height - bottom
        }
    }
}
