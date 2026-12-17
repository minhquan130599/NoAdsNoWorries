package vn.noads.player

import androidx.media3.common.ForwardingSimpleBasePlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * The video uses a one-item Media3 timeline. Only the on-video controller is
 * bridged to the app queue; rendering and every other command still use ExoPlayer.
 */
@androidx.annotation.OptIn(UnstableApi::class)
internal class QueueControls(private val service: PlaybackService) :
    ForwardingSimpleBasePlayer(service.player) {
    override fun getState(): State {
        val state = super.getState()
        val commands = state.availableCommands.buildUpon()
            .remove(Player.COMMAND_SEEK_TO_PREVIOUS)
            .remove(Player.COMMAND_SEEK_TO_NEXT)
            .addIf(Player.COMMAND_SEEK_TO_PREVIOUS, service.adjacent(-1) != null)
            .addIf(Player.COMMAND_SEEK_TO_NEXT, service.adjacent(1) != null)
        return state.buildUpon().setAvailableCommands(commands.build()).build()
    }

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        val step = when (seekCommand) {
            Player.COMMAND_SEEK_TO_PREVIOUS -> -1
            Player.COMMAND_SEEK_TO_NEXT -> 1
            else -> return super.handleSeek(mediaItemIndex, positionMs, seekCommand)
        }
        service.advance(step)
        return Futures.immediateVoidFuture()
    }

    fun updateQueue() = invalidateState()
}
