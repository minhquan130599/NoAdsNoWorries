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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import kotlinx.coroutines.*
import org.json.JSONArray

val mint = Color(0xFF78EDC2)
val slate = Color(0xFF1B272F)
val muted = Color(0xFFA5B5C2)
val ink = Color(0xFF10181F)
val rounded = RoundedCornerShape(18.dp)

class MainActivity : ComponentActivity() {
    var videoEdgeToEdge by mutableStateOf(false)
        private set

    fun setPlayerLayout(mode: VideoMode, fullscreen: Boolean) {
        videoEdgeToEdge = fullscreen && !mini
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
                Surface(
                    if (mini || videoEdgeToEdge) Modifier.fillMaxSize()
                    else Modifier.fillMaxSize().safeDrawingPadding()
                ) {
                    val connected = service
                    if (connected != null) Home(connected, shared) { shared = null }
                    else if (!bound) Text("Không thể kết nối trình phát. Hãy mở lại ứng dụng.")
                    else
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                }
            }
        }
    }
}

private fun readClips(prefs: SharedPreferences): List<Clip> =
    runCatching {
            val list = JSONArray(prefs.getString("saved", "[]"))
            List(list.length()) { i ->
                list.getJSONArray(i).let {
                    Clip(it.getString(0), it.getString(1), it.getString(2), it.getString(3))
                }
            }
        }
        .getOrDefault(emptyList())

@Composable
fun Home(service: PlaybackService, shared: String?, consume: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("local", Context.MODE_PRIVATE) }
    var saved by remember { mutableStateOf(readClips(prefs)) }
    var sponsor by remember { mutableStateOf(prefs.getBoolean("sponsor", false)) }
    var video by rememberSaveable { mutableStateOf<String?>(service.activeId) }
    val activity = ctx as MainActivity
    var mode by rememberSaveable { mutableStateOf(VideoMode.AUTO) }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val fullscreen = video != null && mode.isWide(landscape) && service.failure.isEmpty()
    val resultsState = rememberLazyListState()
    LaunchedEffect(mode, fullscreen, activity.mini) { activity.setPlayerLayout(mode, fullscreen) }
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
    val keyboard = LocalSoftwareKeyboardController.current
    fun showVideo(id: String) {
        keyboard?.hide()
        video = id
        mode = VideoMode.AUTO
    }
    fun collapse() {
        mode = mode.back(fullscreen)
    }
    fun close() {
        mode = VideoMode.AUTO
        video = null
        service.closeVideo()
    }
    fun toggle(c: Clip) {
        if (saved.any { it.id == c.id }) prefs.edit().remove("pos." + c.id).apply()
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
                list = withContext(Dispatchers.IO) { VideoSource.search(term) }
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
    LaunchedEffect(id, isSaved) { if (id != null) service.open(id, isSaved, sponsor) }
    if (id != null && (expanded || activity.mini)) {
        key(id) {
            Watch(
                service,
                id,
                sponsor,
                isSaved,
                ::toggle,
                fullscreen,
                { enter -> mode = if (enter) VideoMode.FULL else VideoMode.PORTRAIT },
                ::collapse,
            )
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp)) browser@{
            Row(
                Modifier.fillMaxWidth().padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(painterResource(R.drawable.noads), null, Modifier.size(44.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    "NoAdsNoWorries",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                )
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                listOf("Tìm kiếm", "Đã lưu", "Cài đặt").forEachIndexed { i, name ->
                    FilterChip(
                        selected = tab == i,
                        onClick = { tab = i },
                        label = { Text(name) },
                        colors =
                            FilterChipDefaults.filterChipColors(
                                selectedContainerColor = mint,
                                selectedLabelColor = ink,
                            ),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (tab == 2) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Surface(shape = rounded, color = slate) {
                        Column(Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "SponsorBlock",
                                    Modifier.weight(1f),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                )
                                Switch(
                                    checked = sponsor,
                                    onCheckedChange = {
                                        sponsor = it
                                        prefs.edit().putBoolean("sponsor", it).apply()
                                    },
                                )
                            }
                            Text(
                                "Tự bỏ qua đoạn tài trợ đã được cộng đồng đánh dấu. Khi bật, ứng dụng gửi mã video đến sponsor.ajay.app.",
                                color = muted,
                            )
                        }
                    }
                    Text("Quyền riêng tư", fontWeight = FontWeight.Bold)
                    Text(
                        "Danh sách đã lưu và vị trí xem của video đã lưu nằm trên máy. Từ khóa và yêu cầu phát được gửi tới YouTube. Không cần đăng nhập. Ứng dụng chỉ hoạt động trong trình phát này.",
                        color = muted,
                    )
                    Text(
                        "NoAdsNoWorries 0.3.1 • GPL-3.0\nNewPipeExtractor · Media3 · Coil · OkHttp",
                        color = muted,
                    )
                }
                return@browser
            }
            if (tab == 0) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(500) },
                    singleLine = true,
                    shape = rounded,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Từ khóa hoặc link YouTube", fontSize = 14.sp) },
                    trailingIcon = {
                        TextButton(onClick = { submit(query) }, enabled = query.isNotBlank()) {
                            Text("Mở")
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit(query) }),
                )
                Spacer(Modifier.height(16.dp))
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (message.isNotEmpty()) {
                    Text(message, color = muted)
                    if (term.isNotEmpty()) TextButton(onClick = { retry++ }) { Text("Thử lại") }
                }
                if (term.isBlank() && message.isBlank()) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Surface(
                            shape = rounded,
                            color = Color(0xFF173B39),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(22.dp)) {
                                Text(
                                    "Xem theo cách của bạn",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 23.sp,
                                    color = mint,
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Từ YouTube, nhấn Chia sẻ rồi chọn NoAdsNoWorries để mở video tại đây.",
                                    color = Color(0xFFD0EAE3),
                                )
                            }
                        }
                        Text(
                            "Khám phá",
                            Modifier.padding(vertical = 18.dp),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        )
                        listOf(
                                "Nhạc acoustic Việt",
                                "Du lịch Việt Nam",
                                "Khám phá vũ trụ",
                                "Âm thanh thiên nhiên",
                            )
                            .forEach { category ->
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clickable { submit(category) }
                                        .padding(vertical = 15.dp)
                                ) {
                                    Text(category, Modifier.weight(1f))
                                    Text("↗", color = mint)
                                }
                                HorizontalDivider(color = slate)
                            }
                    }
                }
            }
            if (tab == 1 && saved.isEmpty())
                Text("Nhấn Lưu bên dưới video để xem lại ở đây.", color = muted)
            val visible = if (tab == 0) list else saved
            LazyColumn(state = resultsState, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                items(visible, key = { it.id }) { clip ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(rounded)
                            .background(slate)
                            .clickable { showVideo(clip.id) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            clip.image,
                            null,
                            modifier =
                                Modifier.width(115.dp)
                                    .aspectRatio(16f / 9)
                                    .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(
                                clip.title,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                            )
                            Text(
                                clip.channel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = muted,
                                fontSize = 12.sp,
                            )
                        }
                        if (tab == 1) TextButton(onClick = { toggle(clip) }) { Text("Bỏ") }
                    }
                }
            }
        }
        if (id != null) MiniPlayer(service, { showVideo(id) }, ::close)
    }
}
