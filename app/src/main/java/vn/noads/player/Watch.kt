package vn.noads.player

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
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
    focused: Boolean,
    focusAvailable: Boolean,
    focusChange: (Boolean) -> Unit,
    resize: (Boolean) -> Unit,
    back: () -> Unit,
) {
    val ctx = LocalContext.current
    val activity = ctx as MainActivity
    val prefs = remember { ctx.getSharedPreferences("local", android.content.Context.MODE_PRIVATE) }
    var background by remember { mutableStateOf(prefs.getBoolean("background", true)) }
    var locked by remember { mutableStateOf(false) }
    val originalBrightness = remember { activity.window.attributes.screenBrightness }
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
        onDispose {
            player.removeListener(listener)
            player.setPlaybackSpeed(service.speed)
            activity.window.attributes =
                activity.window.attributes.apply { screenBrightness = originalBrightness }
        }
    }

    val pending = service.pending
    val failure = service.failure
    val playback = service.playback
    val index = service.index
    val status = service.status
    val wide = activity.mini || fullscreen
    val detailsScroll = rememberScrollState()
    var drag by remember { mutableStateOf<Float?>(null) }
    var controls by remember { mutableStateOf(false) }
    val progress by animateFloatAsState(
        targetValue = drag ?: if (focused) 1f else 0f,
        animationSpec = if (drag != null || !focusAvailable) snap() else tween(220),
        label = "Chỉ xem",
    )
    LaunchedEffect(focusAvailable, locked, fullscreen) { drag = null }
    // Keep the same AndroidView in the same composition slot, including during rotation.
    // Media3 fits the original aspect ratio inside the interpolated black viewport.
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(alpha = progress))) {
        val top = if (wide) 0.dp else 72.dp
        val compact = if (wide) maxHeight else (maxWidth * (9f / 16f)).coerceAtMost((maxHeight - top).coerceAtLeast(1.dp))
        if (!wide && !focused) {
            Column(Modifier.fillMaxSize().alpha(1f - progress)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Orb(Glyph.Down, "Thu nhỏ", back)
                    Text(
                        "Đang xem",
                        Modifier.weight(1f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    if (
                        !service.soundOnly && activity.canFloat && playback != null && failure.isEmpty()
                    )
                        Orb(Glyph.Mini, "Cửa sổ nổi", { activity.floatPlayer() })
                    if (failure.isEmpty()) Orb(Glyph.Full, "Toàn màn hình", { resize(true) })
                }
                Spacer(Modifier.height(compact))
                Column(
                    Modifier.fillMaxWidth()
                        .detailsPull(
                            enabled = focusAvailable && !locked,
                            height = compact.value,
                            onDrag = { drag = it },
                            enter = { focusChange(true) },
                        )
                        .verticalScroll(detailsScroll)
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (pending) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text("Đang tìm nguồn phát…")
                    }
                    if (failure.isNotBlank()) {
                        Column(
                            Modifier.fillMaxWidth().glass(22, Color(0xA232152B)).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(failure, color = MaterialTheme.colorScheme.error)
                            Text(
                                "Trình phát web dùng trang YouTube và có thể hiển thị quảng cáo. Các điều khiển riêng của ứng dụng sẽ tạm dừng.",
                                fontSize = 13.sp,
                                color = muted,
                            )
                            Button(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    val offset = service.resumeOffset()
                                    player.pause()
                                    service.sleep(0)
                                    runCatching {
                                            ctx.startActivity(
                                                Intent(ctx, WebPlaybackActivity::class.java)
                                                    .putExtra("id", id)
                                                    .putExtra("offset", offset)
                                            )
                                        }
                                        .onFailure {
                                            service.failure =
                                                "Không thể mở trình phát web trên thiết bị này."
                                        }
                                },
                            ) {
                                Text("Xem trong ứng dụng bằng web")
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                TextButton(onClick = { service.open(id, saved, sponsors, true) }) {
                                    Text("Thử lại")
                                }
                                TextButton(
                                    onClick = {
                                        runCatching {
                                                ctx.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(Rules.url(id)))
                                                )
                                            }
                                            .onFailure {
                                                service.failure = "Không có ứng dụng mở liên kết."
                                            }
                                    }
                                ) {
                                    Text("Mở ngoài")
                                }
                            }
                        }
                    }
                    playback?.let { item ->
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    item.clip.title,
                                    fontSize = 20.sp,
                                    lineHeight = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    item.clip.channel,
                                    Modifier.padding(top = 4.dp),
                                    color = muted,
                                    fontSize = 14.sp,
                                )
                            }
                            Orb(
                                if (saved) Glyph.Check else Glyph.Save,
                                if (saved) "Bỏ lưu" else "Lưu video",
                                { toggle(item.clip) },
                                saved,
                            )
                        }
                        Options(service, item.clip, if (focusAvailable) ({ focusChange(true) }) else null)
                        if (status.isNotBlank()) Text(status, color = mint, fontSize = 13.sp)
                        Column(Modifier.fillMaxWidth().glass()) {
                            if (item.choices.isNotEmpty()) {
                                Column(Modifier.padding(18.dp)) {
                                    Text(
                                        "Chất lượng",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Row(
                                        Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    ) {
                                        if (item.choices.none { it.hls })
                                            TextButton(onClick = { service.autoQuality() }) {
                                                Text("Theo mạng")
                                            }
                                        item.choices.forEachIndexed { i, source ->
                                            if (
                                                item.choices.indexOfFirst {
                                                    it.height == source.height && it.hls == source.hls
                                                } != i
                                            )
                                                return@forEachIndexed
                                            val current = item.choices.getOrNull(index)
                                            val active =
                                                current?.height == source.height &&
                                                    current.hls == source.hls
                                            Text(
                                                if (source.hls) "Tự động"
                                                else if (source.height > 0) "${source.height}p"
                                                else "Gốc",
                                                modifier =
                                                    Modifier.semantics { selected = active }
                                                        .glass(
                                                            23,
                                                            if (active) mint else Color(0x25212B40),
                                                        ) {
                                                            service.select(i)
                                                        }
                                                        .padding(horizontal = 17.dp, vertical = 12.dp),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = if (active) ink else Color.White,
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    Modifier.padding(horizontal = 18.dp),
                                    color = Color.White.copy(alpha = .14f),
                                )
                            }
                            SettingLine(
                                Glyph.Music,
                                "Phát nền",
                                "Tiếp tục nghe khi khóa màn hình",
                                background,
                            ) {
                                background = it
                                prefs.edit().putBoolean("background", it).apply()
                            }
                        }
                    }
                    if (!pending && failure.isBlank())
                        TextButton(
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
                            Mark(Glyph.Open, 18, mint)
                            Spacer(Modifier.width(7.dp))
                            Text("Mở bên ngoài")
                        }
                }
            }
        }
        Box(
            Modifier.fillMaxWidth()
                .offset(y = top * (1f - progress))
                .height(compact + (maxHeight - compact) * progress)
                .background(Color.Black)
        ) {
            if (service.soundOnly) Album(playback?.clip, playing)
            AndroidView(
                factory = {
                    WatchFrame(it).also { frame ->
                        frame.video.apply {
                            this.player = service.player
                            gestures(activity, service)
                            setFullscreenButtonClickListener { requested ->
                                if (requested != frame.layoutFullscreen) resize(requested)
                            }
                            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                            setControllerVisibilityListener(
                                PlayerView.ControllerVisibilityListener { visibility ->
                                    controls = visibility == android.view.View.VISIBLE
                                }
                            )
                        }
                    }
                },
                update = { frame ->
                    frame.enabledSwipe = focusAvailable && !locked
                    frame.onDrag = { drag = it }
                    frame.onMode = focusChange
                    frame.focusedVideo = focused
                    val view = frame.video
                    frame.layoutFullscreen = fullscreen
                    view.setShutterBackgroundColor(
                        if (service.soundOnly) android.graphics.Color.TRANSPARENT
                        else android.graphics.Color.BLACK
                    )
                    view.videoSurfaceView?.visibility =
                        if (service.soundOnly) android.view.View.INVISIBLE
                        else android.view.View.VISIBLE
                    view.useController = !activity.mini && !locked
                    frame.bindQueue(service)
                    view.keepScreenOn = playing && !activity.mini
                },
                onReset = null,
                onRelease = { it.video.player = null },
                modifier = Modifier.matchParentSize(),
            )
            if (locked)
                Box(
                    Modifier.matchParentSize().clickable(
                        interactionSource =
                            remember {
                                androidx.compose.foundation.interaction.MutableInteractionSource()
                            },
                        indication = null,
                    ) {}
                )
            if (focused && controls)
                Box(Modifier.align(androidx.compose.ui.Alignment.TopStart).safeDrawingPadding().padding(12.dp)) {
                    TextButton(onClick = { focusChange(false) }) { Text("Thoát Chỉ xem") }
                }
            if (!activity.mini && !focused && (fullscreen || locked))
                Box(Modifier.align(androidx.compose.ui.Alignment.TopStart).padding(12.dp)) {
                    Orb(
                        Glyph.Shield,
                        if (locked) "Mở khóa" else "Khóa cảm ứng",
                        { locked = !locked },
                        locked,
                    )
                }
        }
    }
}
