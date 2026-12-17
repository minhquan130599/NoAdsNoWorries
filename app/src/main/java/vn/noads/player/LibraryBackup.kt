package vn.noads.player

import android.content.ContentResolver
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

internal data class LibrarySnapshot(val saved: List<Clip>, val lists: Map<String, List<Clip>>) {
    fun merge(incoming: LibrarySnapshot): LibrarySnapshot {
        val combined = LinkedHashMap(lists)
        incoming.lists.forEach { (name, clips) ->
            combined[name] = ((combined[name] ?: emptyList()) + clips).distinctBy { it.id }
        }
        return LibrarySnapshot((saved + incoming.saved).distinctBy { it.id }, combined)
    }
}

internal object LibraryBackup {
    private const val FORMAT = "noadsnoworries.library"
    private const val VERSION = 1
    private const val MAX_BYTES = 2 * 1024 * 1024
    private const val MAX_PLAYLISTS = 1000
    private const val MAX_ENTRIES = 10000
    private const val MAX_METADATA = 2048
    private val idPattern = Regex("[a-zA-Z0-9_-]{11}")

    fun readDocument(resolver: ContentResolver, uri: Uri): LibrarySnapshot =
        checkNotNull(resolver.openInputStream(uri)).use(::read)

    fun writeDocument(resolver: ContentResolver, uri: Uri, snapshot: LibrarySnapshot) {
        val payload = encode(snapshot)
        checkNotNull(resolver.openOutputStream(uri, "wt")).use { it.write(payload) }
    }

    fun read(input: InputStream): LibrarySnapshot {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            require(n <= MAX_BYTES - output.size()) { "Backup too large" }
            output.write(buffer, 0, n)
        }
        val json = Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(output.toByteArray()))
        val raw = json.toString()
        requireShallowJson(raw)
        val tokener = JSONTokener(raw)
        val root = tokener.nextValue() as? JSONObject ?: error("Expected an object")
        require(tokener.nextClean() == '\u0000' && root.length() == 4)
        require(root.get("format") == FORMAT && root.get("version") == VERSION)
        val lists = root.getJSONArray("playlists")
        require(lists.length() <= MAX_PLAYLISTS)
        var count = 0

        fun decode(items: JSONArray): List<Clip> {
            require(items.length() <= MAX_ENTRIES - count)
            count += items.length()
            return List(items.length()) { i ->
                val item = items.getJSONArray(i)
                require(item.length() == 3)
                val id = item.get(0) as? String ?: error("Invalid ID")
                val title = item.get(1) as? String ?: error("Invalid title")
                val channel = item.get(2) as? String ?: error("Invalid channel")
                require(idPattern.matches(id) && title.length <= MAX_METADATA && channel.length <= MAX_METADATA)
                Clip(id, title, channel)
            }.distinctBy { it.id }
        }

        val saved = decode(root.getJSONArray("saved"))
        val playlists = linkedMapOf<String, List<Clip>>()
        for (i in 0 until lists.length()) {
            val item = lists.getJSONObject(i)
            require(item.length() == 2)
            val name = item.get("name") as? String ?: error("Invalid playlist name")
            require(name.isNotBlank() && name.length <= 48 && name == name.trim() && name !in playlists)
            playlists[name] = decode(item.getJSONArray("clips"))
        }
        return LibrarySnapshot(saved, playlists)
    }

    // org.json recurses on nested objects. Bound the nesting before handing it a user-supplied file.
    private fun requireShallowJson(raw: String) {
        var depth = 0
        var quoted = false
        var escaped = false
        for (c in raw) {
            if (quoted) {
                if (escaped) escaped = false
                else if (c == '\\') escaped = true
                else if (c == '"') quoted = false
            } else {
                when (c) {
                    '"' -> quoted = true
                    '[', '{' -> require(++depth <= 8) { "Backup nesting too deep" }
                    ']', '}' -> require(--depth >= 0) { "Backup nesting invalid" }
                    // Reject lenient quote/comment syntax that org.json might otherwise accept.
                    '\'', '#', '/' -> error("Invalid JSON")
                }
            }
        }
        require(depth == 0 && !quoted)
    }

    fun encode(snapshot: LibrarySnapshot): ByteArray {
        fun encode(items: List<Clip>) = JSONArray().apply {
            for (clip in items) put(JSONArray(listOf(clip.id, clip.title, clip.channel)))
        }
        val payload = JSONObject().apply {
            put("format", FORMAT)
            put("version", VERSION)
            put("saved", encode(snapshot.saved))
            put("playlists", JSONArray().apply {
                snapshot.lists.forEach { (name, clips) ->
                    put(JSONObject().put("name", name).put("clips", encode(clips)))
                }
            })
        }.toString().toByteArray(Charsets.UTF_8)
        // An export must be importable with the same version and limits.
        read(payload.inputStream())
        return payload
    }
}
