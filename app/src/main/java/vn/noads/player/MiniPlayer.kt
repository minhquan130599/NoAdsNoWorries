package vn.noads.player

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun MiniPlayer(service: PlaybackService, expand: () -> Unit, onClose: () -> Unit) {
    val player = service.player
    val clip = service.playback?.clip
    var drag by remember { mutableFloatStateOf(0f) }
    var vertical by remember { mutableFloatStateOf(0f) }
    var scrub by remember { mutableStateOf<Float?>(null) }
    val tint = lerp(ink, artworkColor(clip), .38f).copy(alpha = .94f)
    val failed = service.failure.isNotBlank()
    var pause by remember(player) { mutableStateOf(false) }
    var progress by remember(player, clip?.id) { mutableFloatStateOf(0f) }
    DisposableEffect(player) {
        fun sync() {
            pause = player.playWhenReady && player.playbackState != Player.STATE_ENDED
        }
        val listener =
            object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) = sync()
            }
        sync()
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player, clip?.id, pause) {
        do {
            val total = player.duration
            progress =
                if (total > 0 && !player.isCurrentMediaItemLive)
                    (player.currentPosition.toFloat() / total).coerceIn(0f, 1f)
                else 0f
            delay(750)
        } while (pause)
    }
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).glass(25, tint)) {
        Column {
            if (
                player.duration > 0 &&
                    player.isCurrentMediaItemSeekable &&
                    !player.isCurrentMediaItemLive
            )
                Slider(
                    value = scrub ?: progress,
                    onValueChange = { scrub = it },
                    onValueChangeFinished = {
                        scrub?.let { player.seekTo((it * player.duration).toLong()) }
                        scrub = null
                    },
                    modifier = Modifier.fillMaxWidth().height(26.dp).padding(horizontal = 12.dp),
                )
            else
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = mint,
                )
            Row(
                Modifier.fillMaxWidth().height(72.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.weight(1f)
                        .fillMaxHeight()
                        .pointerInput(clip?.id) {
                            detectDragGestures(
                                onDragStart = {
                                    drag = 0f
                                    vertical = 0f
                                },
                                onDragEnd = {
                                    val limit = 36.dp.toPx()
                                    if (vertical < -limit && -vertical > kotlin.math.abs(drag))
                                        expand()
                                    else if (kotlin.math.abs(drag) > limit)
                                        service.advance(if (drag < 0) 1 else -1)
                                },
                            ) { change, delta ->
                                change.consume()
                                drag += delta.x
                                vertical += delta.y
                            }
                        }
                        .clickable(onClickLabel = "Mở trình phát", onClick = expand)
                        .padding(start = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(85.dp).aspectRatio(16f / 9).background(Color.Black)) {
                        if (service.soundOnly && clip != null)
                            AsyncImage(clip.image, null, Modifier.matchParentSize())
                        else
                            AndroidView(
                                factory = { context ->
                                    PlayerView(context).also {
                                        it.useController = false
                                        it.isClickable = false
                                        it.isFocusable = false
                                        it.player = player
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                                onReset = null,
                                onRelease = { it.player = null },
                            )
                        Box(
                            Modifier.fillMaxSize()
                                .clickable(onClickLabel = "Phóng to video", onClick = expand)
                        )
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(
                            clip?.title ?: if (failed) "Lỗi phát video" else "Đang tải…",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            when {
                                failed -> "Chạm để thử lại"
                                service.pending -> "Đang tìm nguồn phát"
                                pause -> clip?.channel?.ifBlank { "Đang phát" } ?: "Đang phát"
                                else -> "Đã tạm dừng"
                            },
                            color = if (failed) MaterialTheme.colorScheme.error else muted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!failed && !service.pending) {
                    IconButton(
                        onClick = {
                            if (pause) player.pause()
                            else {
                                if (player.playbackState == Player.STATE_ENDED)
                                    player.seekToDefaultPosition()
                                player.play()
                            }
                        },
                        modifier =
                            Modifier.glass(25, Color(0x3212172B)).semantics {
                                contentDescription = if (pause) "Tạm dừng" else "Phát"
                            },
                    ) {
                        val accent = mint
                        Canvas(Modifier.size(22.dp)) {
                            val w = size.width
                            if (pause)
                                for (x in listOf(0.21f, 0.59f)) drawRect(
                                    accent,
                                    Offset(w * x, w * .12f),
                                    Size(w * .20f, w * .76f),
                                )
                            else
                                drawPath(
                                    Path().apply {
                                        moveTo(.22f * w, .08f * w)
                                        lineTo(.9f * w, .5f * w)
                                        lineTo(.22f * w, .92f * w)
                                        this.close()
                                    },
                                    accent,
                                )
                        }
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.semantics { contentDescription = "Đóng và dừng video" },
                ) {
                    Canvas(Modifier.size(17.dp)) {
                        val w = size.width
                        drawLine(Color.White, Offset.Zero, Offset(w, w), 2.dp.toPx())
                        drawLine(Color.White, Offset(0f, w), Offset(w, 0f), 2.dp.toPx())
                    }
                }
            }
        }
    }
}
