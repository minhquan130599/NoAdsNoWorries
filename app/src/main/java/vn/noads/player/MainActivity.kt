package vn.noads.player

import android.app.PictureInPictureParams
import android.content.*
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import android.os.IBinder
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.*
import org.json.JSONArray

class MainActivity : ComponentActivity() {
    var videoEdgeToEdge by mutableStateOf(false)
        private set

    fun setPlayerLayout(mode: VideoMode, immersive: Boolean) {
        videoEdgeToEdge = immersive && !mini
        val bars = WindowInsetsControllerCompat(window, window.decorView)
        if (videoEdgeToEdge) {
            bars.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(WindowInsetsCompat.Type.systemBars())
        } else if (!mini) bars.show(WindowInsetsCompat.Type.systemBars())
        val orientation =
            when (mode) {
                VideoMode.FULL -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                VideoMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        if (!mini && requestedOrientation != orientation) requestedOrientation = orientation
    }

    var mini by mutableStateOf(false)
        private set

    var service by mutableStateOf<PlaybackService?>(null)
        private set

    private var bound = false
    private val connection =
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                val playback = (binder as PlaybackService.LocalBinder).service
                playback.visible =
                    lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)
                service = playback
            }

            override fun onServiceDisconnected(name: ComponentName) {
                service = null
            }
        }
    val canFloat
        get() = packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    fun floatPlayer() {
        val size = service?.player?.videoSize ?: return
        val ratio = PlaybackPolicy.ratio(size.width, size.height)
        val params = PictureInPictureParams.Builder().setAspectRatio(Rational(ratio, 1000)).build()
        if (!runCatching { enterPictureInPictureMode(params) }.getOrDefault(false))
            Toast.makeText(
                    this,
                    "Hãy cho phép cửa sổ nổi trong cài đặt Android.",
                    Toast.LENGTH_LONG,
                )
                .show()
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        mini = isInPictureInPictureMode
    }

    override fun onStart() {
        super.onStart()
        service?.visible = true
    }

    override fun onStop() {
        service?.let {
            it.visible = false
            it.savePosition()
            if (
                !getSharedPreferences("local", MODE_PRIVATE).getBoolean("background", true) ||
                    isInPictureInPictureMode
            )
                it.player.pause()
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (isFinishing) service?.closeVideo()
        if (bound) unbindService(connection)
        super.onDestroy()
    }

    private var shared by mutableStateOf<String?>(null)

    private fun receive(i: Intent) {
        if (i.action == Intent.ACTION_SEND)
            shared = i.getStringExtra(Intent.EXTRA_TEXT).orEmpty().take(2000)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        mini = isInPictureInPictureMode
        bound =
            bindService(
                Intent(this, PlaybackService::class.java).setAction(PlaybackService.LOCAL),
                connection,
                BIND_AUTO_CREATE,
            )
        if (savedInstanceState == null) receive(intent)
        setContent {
            val prefs = remember { getSharedPreferences("local", MODE_PRIVATE) }
            var theme by remember {
                mutableStateOf(GlassTheme.resolve(prefs.getString("glassTheme", null)))
            }
            var reduced by remember { mutableStateOf(prefs.getBoolean("reduced", false)) }
            CompositionLocalProvider(
                ReduceGlass provides reduced,
                LocalGlassTheme provides theme,
                LocalScene provides remember(theme) { Scene() },
            ) {
                val clip = service?.takeIf { it.dynamic }?.playback?.clip
                val shade by
                    androidx.compose.animation.animateColorAsState(
                        if (clip == null) Color.Transparent else artworkColor(clip),
                        androidx.compose.animation.core.tween(if (reduced) 0 else 650),
                        label = "Album",
                    )
                CompositionLocalProvider(LocalArt provides shade) {
                    MaterialTheme(
                        colorScheme =
                            darkColorScheme(
                                primary = mint,
                                onPrimary = ink,
                                background = ink,
                                surface = ink,
                                onSurface = Color.White,
                                surfaceVariant = slate,
                                onSurfaceVariant = muted,
                            )
                    ) {
                        Box(Modifier.fillMaxSize().background(ink)) {
                            if (!mini && !videoEdgeToEdge) Aurora()
                            Surface(
                                modifier =
                                    if (mini || videoEdgeToEdge) Modifier.fillMaxSize()
                                    else Modifier.fillMaxSize().safeDrawingPadding(),
                                color = Color.Transparent,
                                contentColor = Color.White,
                            ) {
                                val connected = service
                                if (connected != null)
                                    Home(
                                        connected,
                                        shared,
                                        {
                                            reduced = it
                                            prefs.edit().putBoolean("reduced", it).apply()
                                        },
                                        { choice ->
                                            theme = choice
                                            prefs.edit().putString("glassTheme", choice.key).apply()
                                        },
                                    ) {
                                        shared = null
                                    }
                                else if (!bound)
                                    Text("Không thể kết nối trình phát. Hãy mở lại ứng dụng.")
                                else
                                    Box(
                                        Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator()
                                    }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Home(
    service: PlaybackService,
    shared: String?,
    reduceChange: (Boolean) -> Unit,
    themeChange: (GlassTheme) -> Unit,
    consume: () -> Unit,
) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("local", Context.MODE_PRIVATE) }
    var saved by remember { mutableStateOf(readClips(prefs)) }
    var sponsor by remember { mutableStateOf(prefs.getBoolean("sponsor", false)) }
    val video = service.activeId
    val library = service.library
    var shelf by rememberSaveable { mutableStateOf("saved") }
    val collection =
        when (shelf) {
            "history" -> library.history
            "saved" -> saved
            else -> library.lists[shelf.removePrefix("list:")].orEmpty()
        }
    val activity = ctx as MainActivity
    var mode by rememberSaveable { mutableStateOf(VideoMode.AUTO) }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val fullscreen = video != null && mode.isWide(landscape) && service.failure.isEmpty()
    var onlyVideo by rememberSaveable(video) { mutableStateOf(false) }
    val focusAvailable =
        video != null && service.failure.isEmpty() && !service.soundOnly &&
            service.playback != null && !activity.mini && mode != VideoMode.DOCKED
    val focused = onlyVideo && focusAvailable
    val resultsState = rememberLazyListState()
    LaunchedEffect(focusAvailable) { if (!focusAvailable) onlyVideo = false }
    LaunchedEffect(mode, fullscreen, focused, activity.mini) {
        activity.setPlayerLayout(mode, fullscreen || focused)
    }
    LaunchedEffect(service.failure) {
        if (service.failure.isNotEmpty() && mode == VideoMode.FULL) mode = VideoMode.PORTRAIT
    }
    var query by rememberSaveable { mutableStateOf("") }
    var term by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var list by remember { mutableStateOf(emptyList<Clip>()) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    val picks =
        remember(library.privateMode, library.history, library.pool, saved, library.lists) {
            if (library.privateMode) emptyList()
            else
                Suggestions.rank(
                    library.history,
                    library.pool + saved + library.lists.values.flatten(),
                )
        }
    val keyboard = LocalSoftwareKeyboardController.current
    fun showVideo(id: String) {
        keyboard?.hide()
        if (id != service.activeId) {
            service.queue =
                (if (tab == 1) collection else list).takeIf { q -> q.any { it.id == id } }.orEmpty()
            service.open(id, saved.any { it.id == id }, sponsor)
        }
        mode = VideoMode.AUTO
    }
    fun collapse() {
        if (focused) onlyVideo = false else mode = mode.back(fullscreen)
    }
    fun close() {
        mode = VideoMode.AUTO

        service.closeVideo()
    }
    fun toggle(c: Clip) {
        if (saved.any { it.id == c.id } && library.history.none { it.id == c.id })
            prefs.edit().remove("pos." + c.id).apply()
        saved =
            if (saved.any { it.id == c.id }) saved.filterNot { it.id == c.id }
            else listOf(c) + saved
        val data = JSONArray()
        saved.forEach { data.put(JSONArray(listOf(it.id, it.title, it.channel, it.image))) }
        prefs.edit().putString("saved", data.toString()).apply()
    }
    fun submit(value: String) {
        keyboard?.hide()
        query = value.trim().take(500)
        tab = 0
        val id = Rules.id(query)
        if (id != null) {
            showVideo(id)
            return
        }
        if (query.contains("://")) {
            term = ""
            message = "Liên kết không hợp lệ. Hãy dùng link video YouTube."
            return
        }
        term = query
        retry++
    }
    LaunchedEffect(shared) {
        if (shared != null) {
            val id = Rules.id(shared)
            if (id != null) showVideo(id)
            else {
                if (video != null) mode = VideoMode.DOCKED
                tab = 0
                term = ""
                message = "Không tìm thấy liên kết video YouTube."
            }
            consume()
        }
    }
    LaunchedEffect(term, retry, tab) { resultsState.scrollToItem(0) }
    LaunchedEffect(term, retry) {
        list = emptyList()
        busy = false
        if (term.isNotEmpty()) {
            busy = true
            message = ""
            try {
                val token = library.searchToken()
                list = withContext(Dispatchers.IO) { VideoSource.search(term) }
                library.collect(token, list)
                if (list.isEmpty()) message = "Không có video phù hợp. Hãy thử từ khóa khác."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = "Không tải được kết quả. Kiểm tra mạng hoặc thử dán liên kết video."
            } finally {
                busy = false
            }
        }
    }
    val id = video
    val expanded = id != null && mode != VideoMode.DOCKED
    BackHandler(expanded || tab != 0 || term.isNotEmpty()) {
        when {
            expanded -> collapse()
            tab != 0 -> tab = 0
            else -> {
                term = ""
                query = ""
                message = ""
            }
        }
    }
    val isSaved = saved.any { it.id == id }
    LaunchedEffect(id, isSaved) { service.saved = isSaved }
    if (id != null && (expanded || activity.mini)) {
        key(id) {
            Watch(
                service,
                id,
                sponsor,
                isSaved,
                ::toggle,
                fullscreen,
                focused,
                focusAvailable,
                { onlyVideo = it },
                { enter ->
                    onlyVideo = false
                    mode = if (enter) VideoMode.FULL else VideoMode.PORTRAIT
                },
                ::collapse,
            )
        }
        return
    }
    val clipboard = LocalClipboardManager.current
    val ime = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val focus = LocalFocusManager.current
    val compact = ime || LocalConfiguration.current.screenHeightDp < 450
    fun choose(i: Int) {
        keyboard?.hide()
        focus.clearFocus()
        tab = i
    }
    fun clear() {
        query = ""
        term = ""
        message = ""
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 620.dp).fillMaxSize()) {
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 19.dp)) {
                if (!compact)
                    Row(
                        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f)) { Wordmark() }
                        if (tab == 0)
                            Orb(
                                Glyph.Paste,
                                "Dán liên kết hoặc từ khóa",
                                {
                                    val pasted = clipboard.getText()?.text?.trim().orEmpty()
                                    if (pasted.isNotEmpty()) submit(pasted)
                                    else
                                        Toast.makeText(
                                                ctx,
                                                "Hãy sao chép một liên kết hoặc từ khóa trước.",
                                                Toast.LENGTH_SHORT,
                                            )
                                            .show()
                                },
                            )
                    }
                else Spacer(Modifier.height(5.dp))
                if (tab == 0) {
                    SearchField(
                        query,
                        { query = it.take(500) },
                        {
                            if (query.isNotBlank()) submit(query)
                            else
                                Toast.makeText(
                                        ctx,
                                        "Nhập từ khóa hoặc liên kết video.",
                                        Toast.LENGTH_SHORT,
                                    )
                                    .show()
                        },
                        ::clear,
                    )
                    Spacer(Modifier.height(if (compact) 8.dp else 22.dp))
                    when {
                        busy -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        message.isNotBlank() ->
                            Column(
                                Modifier.fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .glass()
                                    .padding(20.dp)
                            ) {
                                Text(message, color = muted)
                                if (term.isNotEmpty())
                                    TextButton(onClick = { retry++ }) { Text("Thử lại") }
                            }
                        term.isBlank() ->
                            Discovery(
                                ::submit,
                                if (library.privateMode) null else library.history.firstOrNull(),
                                ::showVideo,
                                picks,
                                { chosen ->
                                    showVideo(chosen)
                                    service.queue = picks
                                },
                            )
                        else -> Results(list, saved, resultsState, ::showVideo, ::toggle)
                    }
                } else if (tab == 1) {
                    ShelfHeader(service, shelf, { shelf = it }, collection.size)
                    if (collection.isEmpty())
                        Column(
                            Modifier.fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .glass()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("Chưa có video", fontWeight = FontWeight.Bold)
                            Text(
                                "Dùng nút lưu hoặc thêm vào danh sách khi đang xem.",
                                color = muted,
                            )
                            Button(onClick = { choose(0) }) { Text("Tìm video") }
                        }
                    else
                        key(shelf) {
                            Results(
                                collection,
                                saved,
                                rememberLazyListState(),
                                ::showVideo,
                                ::toggle,
                            )
                        }
                } else
                    SettingsPane(
                        service,
                        sponsor,
                        {
                            sponsor = it
                            service.sponsorsChanged(it)
                            prefs.edit().putBoolean("sponsor", it).apply()
                        },
                        reduceChange,
                        themeChange,
                    )
            }
            if (id != null) MiniPlayer(service, { showVideo(id) }, ::close)
            if (!ime) Dock(tab, ::choose)
        }
    }
}
