package vn.noads.player

import java.net.URI

object Rules {
    private val idPattern = Regex("[a-zA-Z0-9_-]{11}")
    private val sites =
        setOf("youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com", "youtu.be")

    fun id(text: String): String? {
        val candidate =
            Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
                .find(text)
                ?.value
                ?.trimEnd('.', ',', ')', ']') ?: return null
        val u = runCatching { URI(candidate) }.getOrNull() ?: return null
        val host = u.host?.lowercase() ?: return null
        if (host !in sites || u.userInfo != null || u.port != -1) return null
        val parts = u.path.orEmpty().trim('/').split('/')
        val value =
            when {
                host == "youtu.be" -> parts.singleOrNull()
                u.path == "/watch" ->
                    u.rawQuery?.split('&')?.firstOrNull { it.startsWith("v=") }?.drop(2)
                parts.size == 2 && parts[0] in listOf("shorts", "live", "embed") -> parts[1]
                else -> null
            }
        return value?.takeIf(idPattern::matches)
    }

    fun url(id: String) = "https://www.youtube.com/watch?v=$id"

    fun skip(position: Long, ranges: List<LongRange>): Long? =
        ranges.filter { it.first >= 0 && position in it }.maxOfOrNull { it.last + 1 }
}
