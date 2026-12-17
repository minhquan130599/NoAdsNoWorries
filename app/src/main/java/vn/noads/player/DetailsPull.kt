package vn.noads.player

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * The details scroll always gets first use of a downwards drag. At its top,
 * use only the user's unconsumed movement, never an overscroll rebound or fling.
 */
@Composable
internal fun Modifier.detailsPull(
    enabled: Boolean,
    height: Float,
    onDrag: (Float?) -> Unit,
    enter: () -> Unit,
): Modifier {
    if (!enabled) return this
    val density = LocalDensity.current
    val system = WindowInsets.systemGestures
    val left = maxOf(with(density) { 24.dp.toPx() }, system.getLeft(density, LayoutDirection.Ltr).toFloat())
    val right = maxOf(with(density) { 24.dp.toPx() }, system.getRight(density, LayoutDirection.Ltr).toFloat())
    val dragCallback by rememberUpdatedState(onDrag)
    val enterCallback by rememberUpdatedState(enter)
    val heightDp by rememberUpdatedState(height)
    val connection = remember(density) { DetailsPull(density.density) { dragCallback(it) } }
    return nestedScroll(connection).pointerInput(connection, left, right) {
        try {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (down.position.x < left || down.position.x >= size.width - right) return@awaitEachGesture
                connection.start(heightDp)
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (event.changes.any { it.id != down.id && it.pressed }) break
                        if (!pointer.pressed) {
                            if (!pointer.isConsumed && connection.shouldEnter()) enterCallback()
                            break
                        }
                        connection.displacement = pointer.position - down.position
                    }
                } finally {
                    connection.end()
                }
            }
        } finally {
            connection.end()
        }
    }
}

internal class DetailsPull(
    private val density: Float,
    private val display: (Float?) -> Unit,
) : NestedScrollConnection {
    private var swipe: FocusSwipe? = null
    private var pull = 0f
    var displacement = Offset.Zero

    fun start(height: Float) {
        swipe = FocusSwipe(false, height)
        displacement = Offset.Zero
    }

    fun shouldEnter() = swipe?.finish(0f, pull / density, false) == true

    fun end() {
        if (pull > 0f) display(null)
        pull = 0f
        swipe = null
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y >= 0 || pull <= 0) return Offset.Zero
        // Retract the in-flight transition before returning control to the normal scroll.
        val retract = maxOf(available.y, -pull)
        pull += retract
        display(if (pull > 0f) swipe?.progress(pull / density) else null)
        return Offset(0f, retract)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        val gesture = swipe ?: return Offset.Zero
        if (source != NestedScrollSource.UserInput || available.y <= 0 ||
            !gesture.accepts(displacement.x, displacement.y)
        ) return Offset.Zero
        pull += available.y
        display(gesture.progress(pull / density))
        return Offset(0f, available.y)
    }
}
