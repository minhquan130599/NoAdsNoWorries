package vn.noads.player

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList.YouTube
import org.schabi.newpipe.extractor.downloader.*
import org.schabi.newpipe.extractor.localization.*
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.*

data class Clip(
    val id: String,
    val title: String,
    val channel: String = "",
    val image: String = "",
)

data class Source(
    val url: String,
    val height: Int = 0,
    val audio: String? = null,
    val hls: Boolean = false,
)

data class Playback(val clip: Clip, val choices: List<Source>)

object VideoSource {
    private val http = OkHttpClient.Builder().callTimeout(25, TimeUnit.SECONDS).build()

    private object Network : Downloader() {
        override fun execute(request: Request): Response {
            val builder = okhttp3.Request.Builder().url(request.url())
            request.headers().forEach { (key, values) ->
                if (!key.equals("Accept-Encoding", true))
                    values.forEach { builder.addHeader(key, it) }
            }
            val method = request.httpMethod()
            val data =
                request.dataToSend()
                    ?: if (method in listOf("POST", "PUT", "PATCH")) byteArrayOf() else null
            builder.method(method, data?.toRequestBody())
            return http.newCall(builder.build()).execute().use {
                Response(
                    it.code,
                    it.message,
                    it.headers.toMultimap(),
                    it.body?.string(),
                    it.request.url.toString(),
                )
            }
        }
    }

    init {
        NewPipe.init(Network, Localization("vi", "VN"), ContentCountry("VN"))
    }

    fun search(q: String): List<Clip> {
        val query = YouTube.getSearchExtractor(q)
        query.fetchPage()
        return SearchInfo.getInfo(query)
            .relatedItems
            .filterIsInstance<StreamInfoItem>()
            .mapNotNull { item ->
                val id = Rules.id(item.url) ?: return@mapNotNull null
                Clip(
                    id,
                    item.name,
                    item.uploaderName.orEmpty(),
                    item.thumbnails.lastOrNull()?.url.orEmpty(),
                )
            }
            .distinctBy { it.id }
    }

    private fun Stream.direct() =
        isUrl && content.startsWith("https://") && deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP

    fun load(id: String): Playback {
        val info = StreamInfo.getInfo(YouTube, Rules.url(id))
        val clip =
            Clip(
                id,
                info.name,
                info.uploaderName.orEmpty(),
                info.thumbnails.lastOrNull()?.url.orEmpty(),
            )
        val sources = mutableListOf<Source>()
        info.hlsUrl
            ?.takeIf { it.startsWith("https://") }
            ?.let { sources.add(Source(it, hls = true)) }
        info.videoStreams
            .filter { it.direct() }
            .forEach { sources.add(Source(it.content, it.height)) }
        val audio =
            info.audioStreams
                .filter { it.direct() }
                .maxWithOrNull(
                    compareBy<AudioStream> { it.format?.suffix == "m4a" }
                        .thenBy { it.averageBitrate }
                )
        if (audio != null)
            info.videoOnlyStreams
                .filter { it.direct() && it.height in 144..1080 }
                .sortedByDescending { it.format?.suffix == "mp4" }
                .distinctBy { it.height }
                .forEach { sources.add(Source(it.content, it.height, audio.content)) }
        return Playback(clip, PlaybackPolicy.sources(sources))
    }

    // Only requested after explicit opt-in. No history or user identifiers are attached.
    fun sponsors(id: String): List<LongRange> {
        val request =
            okhttp3.Request.Builder()
                .url("https://sponsor.ajay.app/api/skipSegments?videoID=$id&category=sponsor")
                .build()
        return http.newCall(request).execute().use { response ->
            if (response.code == 404) return emptyList()
            check(response.isSuccessful)
            val items = JSONArray(response.body!!.string())
            (0 until items.length()).mapNotNull { i ->
                val obj = items.getJSONObject(i)
                if (
                    obj.optString("category") != "sponsor" ||
                        obj.optString("actionType", "skip") != "skip"
                )
                    return@mapNotNull null
                val pair = obj.getJSONArray("segment")
                val start = pair.getDouble(0)
                val end = pair.getDouble(1)
                if (start >= 0 && end > start && end < 604800)
                    (start * 1000).toLong() until (end * 1000).toLong()
                else null
            }
        }
    }
}
