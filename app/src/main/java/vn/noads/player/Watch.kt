package vn.noads.player

import android.content.Intent
import android.content.res.Configuration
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
import androidx.lifecycle.*
import androidx.media3.common.*
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.*
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.*

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun Watch(id: String, sponsors: Boolean, saved: Boolean, toggle: (Clip) -> Unit, back: () -> Unit) {
    val ctx = LocalContext.current
    val lifecycle = (ctx as LifecycleOwner).lifecycle
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val player = remember {
        ExoPlayer.Builder(ctx).build().apply {
            setAudioAttributes(AudioAttributes.DEFAULT, true)
            setHandleAudioBecomingNoisy(true)
        }
    }
    var playback by remember { mutableStateOf<Playback?>(null) }
    var failure by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var index by remember { mutableIntStateOf(0) }
    var attempt by remember { mutableIntStateOf(0) }
    var pending by remember { mutableStateOf(true) }
    val prefs = remember { ctx.getSharedPreferences("local", android.content.Context.MODE_PRIVATE) }
    val keepPosition by rememberUpdatedState(saved)
    var position by remember {
        mutableLongStateOf(if (saved) prefs.getLong("pos." + id, 0L) else 0L)
    }
    fun savePosition() {
        if (keepPosition && !player.isCurrentMediaItemLive && player.duration > 0) {
            val current = player.currentPosition
            val mark = PlaybackPolicy.bookmark(current, player.duration)
            prefs.edit().putLong("pos." + id, mark).apply()
        }
    }
    val factory = remember {
        DefaultMediaSourceFactory(
            DefaultHttpDataSource.Factory()
                .setUserAgent(
                    "Mozilla/5.0 (Linux; Android) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36"
                )
        )
    }
    val tried = remember { mutableSetOf<Int>() }
    fun start(source: Source) {
        tried.add(index)
        failure = ""
        val media = MediaItem.Builder().setUri(source.url)
        if (source.hls) media.setMimeType(MimeTypes.APPLICATION_M3U8)
        val main = factory.createMediaSource(media.build())
        val combined =
            source.audio?.let {
                MergingMediaSource(main, factory.createMediaSource(MediaItem.fromUri(it)))
            } ?: main
        if (source.hls && position == 0L) player.setMediaSource(combined)
        else player.setMediaSource(combined, position)
        player.prepare()
        player.playWhenReady = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
    }
    DisposableEffect(player) {
        val observer = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_PAUSE) {
                savePosition()
                player.pause()
            }
        }
        lifecycle.addObserver(observer)
        val listener =
            object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    val options = playback?.choices.orEmpty()
                    val next = PlaybackPolicy.next(options.size, index, tried)
                    if (next != null) {
                        position = player.currentPosition.coerceAtLeast(0)
                        index = next
                        start(options[index])
                    } else
                        failure = "Không phát được luồng này. Hãy thử lại hoặc mở video bên ngoài."
                }
            }
        player.addListener(listener)
        onDispose {
            savePosition()
            lifecycle.removeObserver(observer)
            player.removeListener(listener)
            player.release()
        }
    }
    LaunchedEffect(attempt) {
        failure = ""
        pending = true
        tried.clear()
        index = 0
        try {
            val result = withContext(Dispatchers.IO) { VideoSource.load(id) }
            playback = result
            if (result.choices.isEmpty()) failure = "Video này chưa có luồng tương thích."
            else start(result.choices.first())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failure = "Không tải được video. Video có thể bị giới hạn hoặc nguồn phát đã thay đổi."
        } finally {
            pending = false
        }
    }
    LaunchedEffect(sponsors, playback) {
        if (!sponsors || playback == null) return@LaunchedEffect
        val ranges =
            try {
                withContext(Dispatchers.IO) { VideoSource.sponsors(id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status = "SponsorBlock tạm thời không khả dụng."
                return@LaunchedEffect
            }
        status =
            if (ranges.isEmpty()) "Chưa có đoạn tài trợ được đánh dấu."
            else "SponsorBlock • ${ranges.size} đoạn tài trợ"
        while (ranges.isNotEmpty()) {
            delay(400)
            if (
                player.isPlaying &&
                    player.isCurrentMediaItemSeekable &&
                    !player.isCurrentMediaItemLive
            ) {
                Rules.skip(player.currentPosition, ranges)?.let {
                    if (it <= player.duration) player.seekTo(it)
                }
            }
        }
    }
    val wide = landscape && !pending && failure.isEmpty()
    Column(Modifier.fillMaxSize()) {
        if (!wide) TextButton(onClick = back) { Text("‹   Quay lại") }
        AndroidView(
            factory = {
                PlayerView(it).also { view ->
                    view.player = player
                    view.setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                }
            },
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
                                onClick = {
                                    position = player.currentPosition.coerceAtLeast(0)
                                    tried.clear()
                                    index = i
                                    start(source)
                                },
                                label = {
                                    Text(
                                        if (source.hls) "Tự động"
                                        else if (source.height > 0) "${source.height}p" else "Gốc"
                                    )
                                },
                            )
                        }
                    }
                    Button(onClick = { toggle(item.clip) }) {
                        Text(if (saved) "Bỏ lưu" else "Lưu video")
                    }
                }
                if (failure.isNotBlank()) {
                    Text(failure, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { attempt++ }) { Text("Thử lại") }
                }
                if (!pending)
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                    ctx.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(Rules.url(id)))
                                    )
                                }
                                .onFailure { failure = "Không có ứng dụng mở liên kết." }
                        }
                    ) {
                        Text("Mở bên ngoài")
                    }
            }
    }
}
