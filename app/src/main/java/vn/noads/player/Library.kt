package vn.noads.player

import android.content.SharedPreferences
import androidx.compose.runtime.*
import org.json.JSONArray
import org.json.JSONObject

object Plan {
    fun recent(clips: List<Clip>, clip: Clip) =
        (listOf(clip) + clips.filterNot { it.id == clip.id }).take(60)

    fun adjacent(queue: List<Clip>, id: String?, step: Int): String? {
        val i = queue.indexOfFirst { it.id == id }
        return if (i < 0) null else queue.getOrNull(i + step)?.id
    }

    fun quality(sources: List<Source>, preference: Int, metered: Boolean): Int {
        if (preference == 0 && sources.any { it.hls }) return sources.indexOfFirst { it.hls }
        val target = if (preference > 0) preference else if (metered) 480 else 1080
        val candidates = sources.indices.filter { sources[it].height > 0 }
        return candidates.filter { sources[it].height <= target }.maxByOrNull { sources[it].height }
            ?: candidates.minByOrNull { sources[it].height }
            ?: 0
    }

    fun newer(tag: String, installed: String): Boolean {
        fun parse(v: String) =
            v.removePrefix("v")
                .split('.')
                .map { it.toIntOrNull() ?: -1 }
                .takeIf { it.size == 3 && it.all { n -> n >= 0 } }
        val a = parse(tag) ?: return false
        val b = parse(installed) ?: return false
        return a.indices.firstOrNull { a[it] != b[it] }?.let { a[it] > b[it] } ?: false
    }

    fun seek(now: Long, duration: Long, delta: Long) =
        (now + delta).coerceIn(0L, duration.coerceAtLeast(0))

    fun fade(remaining: Long) = (remaining / 30000f).coerceIn(0f, 1f)
}

fun decodeClips(list: JSONArray) =
    List(list.length()) { i ->
        list.getJSONArray(i).let {
            Clip(it.getString(0), it.getString(1), it.getString(2), it.getString(3))
        }
    }

fun encodeClips(clips: List<Clip>) =
    JSONArray().apply {
        clips.forEach { put(JSONArray(listOf(it.id, it.title, it.channel, it.image))) }
    }

fun readClips(prefs: SharedPreferences, key: String = "saved") =
    runCatching { decodeClips(JSONArray(prefs.getString(key, "[]"))) }.getOrDefault(emptyList())

class Library(private val prefs: SharedPreferences) {
    var history by mutableStateOf(readClips(prefs, "history"))
        private set

    var privateMode by mutableStateOf(prefs.getBoolean("private", false))
        private set

    var lists by
        mutableStateOf(
            runCatching {
                    val root = JSONObject(prefs.getString("playlists", "{}") ?: "{}")
                    root.keys().asSequence().associateWith { decodeClips(root.getJSONArray(it)) }
                }
                .getOrDefault(emptyMap())
        )
        private set

    fun privacy(on: Boolean) {
        privateMode = on
        prefs.edit().putBoolean("private", on).apply()
    }

    fun log(clip: Clip) {
        if (privateMode) return
        val old = history
        history = Plan.recent(old, clip)
        val e = prefs.edit().putString("history", encodeClips(history).toString())
        old.lastOrNull()?.let { last ->
            if (history.none { it.id == last.id } && readClips(prefs).none { it.id == last.id })
                e.remove("pos." + last.id)
        }
        e.apply()
    }

    fun clear() {
        val e = prefs.edit().remove("history")
        val keep = readClips(prefs).map { it.id }.toSet()
        history.filterNot { it.id in keep }.forEach { e.remove("pos." + it.id) }
        e.apply()
        history = emptyList()
    }

    fun update(name: String, clips: List<Clip>?) {
        if (name.isBlank()) return
        lists = if (clips == null) lists - name else lists + (name to clips.distinctBy { it.id })
        val root = JSONObject()
        lists.forEach { (k, v) -> root.put(k, encodeClips(v)) }
        prefs.edit().putString("playlists", root.toString()).apply()
    }
}
