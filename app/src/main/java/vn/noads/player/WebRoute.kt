package vn.noads.player

import java.net.URI

object WebRoute {
    private val domains = setOf("youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be")

    fun watch(id: String?, offsetMs: Long): String? {
        if (id == null || !Regex("[a-zA-Z0-9_-]{11}").matches(id)) return null
        val second = offsetMs.coerceIn(0L, 604800000L) / 1000
        return "https://m.youtube.com/watch?v=$id" + if (second > 0) "&t=${second}s" else ""
    }

    fun allowed(raw: String): Boolean {
        val url = runCatching { URI(raw) }.getOrNull() ?: return false
        return url.scheme == "https" &&
            url.host?.lowercase() in domains &&
            url.userInfo == null &&
            url.port == -1
    }
}
