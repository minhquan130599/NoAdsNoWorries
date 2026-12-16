package vn.noads.player

import android.app.PendingIntent
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import androidx.compose.runtime.*
import androidx.media3.common.*
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.*
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.*

@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    inner class LocalBinder : Binder() {
        val service
            get() = this@PlaybackService
    }

    private val local = LocalBinder()
    private val jobs = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var loading: Job? = null
    private var skipping: Job? = null
    private val prefs by lazy { getSharedPreferences("local", MODE_PRIVATE) }
    lateinit var player: ExoPlayer
        private set

    private lateinit var session: MediaSession
    var activeId by mutableStateOf<String?>(null)
        private set

    var playback by mutableStateOf<Playback?>(null)
        private set

    var pending by mutableStateOf(true)
    var failure by mutableStateOf("")
    var status by mutableStateOf("")
    var index by mutableIntStateOf(0)
    val library by lazy { Library(prefs) }
    var queue by mutableStateOf(emptyList<Clip>())
    var autoplay by mutableStateOf(false)
    var soundOnly by mutableStateOf(false)
    var speed by mutableFloatStateOf(1f)
    var skipped by mutableLongStateOf(0)
    var timer by mutableIntStateOf(0)
    private var timerJob: Job? = null
    private var retry403 = false
    private var logged = false
    private var suppressHistory = false
    var saved = false

    fun clearHistory() {
        library.clear()
        suppressHistory = true
    }

    fun advance(step: Int = 1) {
        val next = Plan.adjacent(queue, activeId, step) ?: return
        open(
            next,
            readClips(prefs).any { it.id == next },
            prefs.getBoolean("sponsor", false),
            backgroundStart = true,
        )
    }

    private var preFade: Float? = null

    fun sleep(minutes: Int) {
        timerJob?.cancel()
        preFade?.let { player.volume = it }
        preFade = null
        timer = minutes * 60
        if (minutes <= 0) return
        val deadline = android.os.SystemClock.elapsedRealtime() + minutes * 60000L
        timerJob =
            jobs.launch {
                while (isActive) {
                    val left = deadline - android.os.SystemClock.elapsedRealtime()
                    if (left <= 0) break
                    timer = ((left + 999) / 1000).toInt()
                    if (left <= 30000) {
                        if (preFade == null) preFade = player.volume
                        player.volume = (preFade ?: 1f) * Plan.fade(left)
                    }
                    delay(500)
                }
                timer = 0
                player.pause()
                preFade?.let { player.volume = it }
                preFade = null
            }
    }

    fun audioOnly(on: Boolean) {
        soundOnly = on
        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, on)
                .build()
    }

    fun rate(value: Float) {
        speed = value.coerceIn(.25f, 3f)
        player.setPlaybackSpeed(speed)
    }

    fun autoQuality() {
        prefs.edit().putInt("quality", 0).apply()
        playback?.let { select(preferred(it.choices), false) }
    }

    private fun preferred(items: List<Source>) =
        Plan.quality(
            items,
            prefs.getInt("quality", 0),
            getSystemService(android.net.ConnectivityManager::class.java)?.isActiveNetworkMetered ==
                true,
        )

    fun sponsorsChanged(on: Boolean) {
        skipping?.cancel()
        status = ""
        if (on && playback != null) activeId?.let { skipSponsors(it) }
    }

    var visible = false
    private var position = 0L
    private val tried = mutableSetOf<Int>()
    private val factory by lazy {
        DefaultMediaSourceFactory(
            DefaultHttpDataSource.Factory()
                .setUserAgent(
                    "Mozilla/5.0 (Linux; Android) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36"
                )
                .setConnectTimeoutMs(12000)
                .setReadTimeoutMs(18000)
        )
    }

    override fun onCreate() {
        super.onCreate()
        autoplay = prefs.getBoolean("autoplay", false)
        skipped = prefs.getLong("skipped", 0L)
        player =
            ExoPlayer.Builder(this).build().apply {
                setAudioAttributes(AudioAttributes.DEFAULT, true)
                setHandleAudioBecomingNoisy(true)
                setWakeMode(C.WAKE_MODE_LOCAL)
                addListener(
                    object : Player.Listener {
                        override fun onPlayerError(error: PlaybackException) {
                            if (activeId == null) return
                            val choices = playback?.choices.orEmpty()
                            val next = PlaybackPolicy.next(choices.size, index, tried)
                            if (next != null) {
                                position = player.currentPosition.coerceAtLeast(0)
                                index = next
                                start(choices[next], player.playWhenReady)
                            } else {
                                val http =
                                    generateSequence<Throwable>(error) { it.cause }
                                        .filterIsInstance<
                                            HttpDataSource.InvalidResponseCodeException
                                        >()
                                        .firstOrNull()
                                        ?.responseCode
                                if (http == 403 && !retry403) {
                                    val key = activeId ?: return
                                    val resume = player.playWhenReady
                                    val offset = player.currentPosition
                                    jobs.launch {
                                        yield()
                                        if (activeId == key)
                                            open(
                                                key,
                                                saved,
                                                prefs.getBoolean("sponsor", false),
                                                true,
                                                resume,
                                                offset,
                                            )
                                    }
                                    return
                                }
                                failure =
                                    when {
                                        http != null ->
                                            "Nguồn phát trả về HTTP $http. Thử tải lại hoặc mở bên ngoài."
                                        error.errorCode in 4001..4999 ->
                                            "Thiết bị không giải mã được video (mã ${error.errorCode})."
                                        else ->
                                            "Không phát được video (mã ${error.errorCode}). Thử lại hoặc mở bên ngoài."
                                    }
                            }
                        }

                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            if (!isPlaying) savePosition()
                            else if (!logged) {
                                logged = true
                                if (!suppressHistory) playback?.clip?.let { library.log(it) }
                            }
                        }

                        override fun onPlaybackStateChanged(state: Int) {
                            if (state == Player.STATE_ENDED) {
                                savePosition()
                                if (autoplay && (timer == 0 || timer > 1))
                                    jobs.launch {
                                        yield()
                                        if (player.playbackState == Player.STATE_ENDED && autoplay)
                                            advance()
                                    }
                            }
                        }
                    }
                )
            }
        val intent =
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        session =
            MediaSession.Builder(this, player)
                .setSessionActivity(
                    PendingIntent.getActivity(
                        this,
                        0,
                        intent,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    )
                )
                .build()
        addSession(session)
    }

    override fun onBind(intent: Intent?): IBinder? =
        if (intent?.action == LOCAL) local else super.onBind(intent)

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession = session

    fun savePosition() {
        val id = activeId ?: return
        if (
            !library.privateMode &&
                !suppressHistory &&
                (saved || library.history.any { it.id == id }) &&
                !player.isCurrentMediaItemLive &&
                player.duration > 0
        ) {
            prefs
                .edit()
                .putLong(
                    "pos." + id,
                    PlaybackPolicy.bookmark(player.currentPosition, player.duration),
                )
                .apply()
        }
    }

    fun open(
        id: String,
        save: Boolean,
        sponsors: Boolean,
        retry: Boolean = false,
        backgroundStart: Boolean = false,
        refreshOffset: Long? = null,
    ) {
        if (activeId == id && !retry) {
            saved = save
            return
        }
        reset()
        activeId = id
        retry403 = refreshOffset != null
        logged = false
        suppressHistory = library.privateMode
        saved = save
        position = refreshOffset ?: if (!library.privateMode) prefs.getLong("pos." + id, 0L) else 0L
        pending = true
        loading =
            jobs.launch {
                try {
                    val result = withContext(Dispatchers.IO) { VideoSource.load(id) }
                    playback = result
                    if (result.choices.isEmpty()) failure = "Video này chưa có luồng tương thích."
                    else {
                        index = preferred(result.choices)
                        start(
                            result.choices[index],
                            if (refreshOffset != null)
                                backgroundStart && (visible || prefs.getBoolean("background", true))
                            else
                                visible || (backgroundStart && prefs.getBoolean("background", true)),
                        )
                        if (prefs.getBoolean("sponsor", sponsors)) skipSponsors(id)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failure = "Không tải được video. Kiểm tra mạng hoặc thử mở bên ngoài."
                } finally {
                    if (isActive) pending = false
                }
            }
    }

    fun select(i: Int, rememberChoice: Boolean = true) {
        val source = playback?.choices?.getOrNull(i) ?: return
        if (rememberChoice) prefs.edit().putInt("quality", source.height).apply()
        val resume = player.playWhenReady || failure.isNotBlank()
        position = player.currentPosition.coerceAtLeast(0)
        tried.clear()
        index = i
        start(source, resume)
    }

    private fun start(source: Source, resume: Boolean) {
        tried.add(index)
        failure = ""
        val media =
            MediaItem.Builder()
                .setUri(source.url)
                .setMediaId(activeId.orEmpty())
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(playback?.clip?.title)
                        .setArtist(playback?.clip?.channel)
                        .build()
                )
        if (source.hls) media.setMimeType(MimeTypes.APPLICATION_M3U8)
        val main = factory.createMediaSource(media.build())
        val combined =
            source.audio?.let {
                MergingMediaSource(main, factory.createMediaSource(MediaItem.fromUri(it)))
            } ?: main
        if (source.hls && position == 0L) player.setMediaSource(combined)
        else player.setMediaSource(combined, position)
        player.prepare()

        player.playWhenReady = resume
    }

    private fun skipSponsors(id: String) {
        skipping =
            jobs.launch {
                val ranges =
                    try {
                        withContext(Dispatchers.IO) { VideoSource.sponsors(id) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        status = "SponsorBlock tạm thời không khả dụng."
                        return@launch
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
                    )
                        Rules.skip(player.currentPosition, ranges)?.let {
                            if (it <= player.duration) {
                                skipped += (it - player.currentPosition).coerceAtLeast(0)
                                prefs.edit().putLong("skipped", skipped).apply()
                                player.seekTo(it)
                            }
                        }
                }
            }
    }

    private fun reset() {
        loading?.cancel()
        skipping?.cancel()
        savePosition()
        activeId = null
        player.stop()
        player.clearMediaItems()
        playback = null
        failure = ""
        status = ""
        index = 0
        tried.clear()
    }

    fun closeVideo() {
        sleep(0)
        queue = emptyList()
        audioOnly(false)
        rate(1f)
        reset()
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        closeVideo()
    }

    override fun onDestroy() {
        savePosition()
        activeId = null
        jobs.cancel()
        session.release()
        player.release()
        super.onDestroy()
    }

    companion object {
        const val LOCAL = "vn.noads.player.BIND_LOCAL"
    }
}
