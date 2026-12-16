package vn.noads.player

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.*
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun Watch(
    service: PlaybackService,
    id: String,
    sponsors: Boolean,
    saved: Boolean,
    toggle: (Clip) -> Unit,
    fullscreen: Boolean,
    resize: (Boolean) -> Unit,
    back: () -> Unit,
) {
    val ctx = LocalContext.current
    val activity = ctx as MainActivity
    val prefs = remember { ctx.getSharedPreferences("local", android.content.Context.MODE_PRIVATE) }
    var background by remember { mutableStateOf(prefs.getBoolean("background", true)) }
    val player = service.player
    var playing by remember { mutableStateOf(player.isPlaying) }
    DisposableEffect(player) {
        val listener =
            object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    playing = isPlaying
                }
            }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    val pending = service.pending
    val failure = service.failure
    val playback = service.playback
    val index = service.index
    val status = service.status
    val wide = activity.mini || fullscreen
    Column(Modifier.fillMaxSize()) {
        if (!wide)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = back) { Text("⌄  Thu nhỏ") }
                TextButton(onClick = { resize(true) }, enabled = failure.isEmpty()) {
                    Text("Toàn màn hình", maxLines = 1)
                }
                if (activity.canFloat)
                    TextButton(
                        enabled = playback != null && failure.isEmpty(),
                        onClick = { activity.floatPlayer() },
                    ) {
                        Text("Cửa sổ nổi")
                    }
            }
        AndroidView(
            factory = {
                PlayerView(it).also { view ->
                    view.player = player
                    view.setFullscreenButtonClickListener { resize(it) }
                    view.setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                }
            },
            update = { view ->
                view.setFullscreenButtonState(fullscreen)
                view.useController = !activity.mini
                view.keepScreenOn = playing && !activity.mini
            },
            onReset = null,
            onRelease = { it.player = null },
            modifier =
                if (wide) Modifier.fillMaxSize() else Modifier.fillMaxWidth().aspectRatio(16f / 9),
        )
        if (!wide)
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (pending) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text("Đang tìm nguồn phát…")
                }
                playback?.let { item ->
                    Text(item.clip.title, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(item.clip.channel, color = muted)
                    if (status.isNotBlank()) Text(status, color = mint, fontSize = 13.sp)
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item.choices.forEachIndexed { i, source ->
                            if (
                                item.choices.indexOfFirst {
                                    it.height == source.height && it.hls == source.hls
                                } != i
                            )
                                return@forEachIndexed
                            FilterChip(
                                selected = source.height == item.choices.getOrNull(index)?.height,
                                onClick = { service.select(i) },
                                label = {
                                    Text(
                                        if (source.hls) "Tự động"
                                        else if (source.height > 0) "${source.height}p" else "Gốc"
                                    )
                                },
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Phát nền")
                            Text("Tiếp tục nghe khi khóa màn hình", color = muted, fontSize = 12.sp)
                        }
                        Switch(
                            checked = background,
                            onCheckedChange = {
                                background = it
                                prefs.edit().putBoolean("background", it).apply()
                            },
                        )
                    }
                    Button(onClick = { toggle(item.clip) }) {
                        Text(if (saved) "Bỏ lưu" else "Lưu video")
                    }
                }
                if (failure.isNotBlank()) {
                    Text(failure, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { service.open(id, saved, sponsors, true) }) {
                        Text("Thử lại")
                    }
                }
                if (!pending)
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                    player.pause()
                                    ctx.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(Rules.url(id)))
                                    )
                                }
                                .onFailure { service.failure = "Không có ứng dụng mở liên kết." }
                        }
                    ) {
                        Text("Mở bên ngoài")
                    }
            }
    }
}
