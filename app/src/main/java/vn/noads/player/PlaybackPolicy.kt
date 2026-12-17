package vn.noads.player

// Keep distinct transports at a given height: a muxed stream may fail while its split equivalent
// works.
object PlaybackPolicy {
    fun ratio(width: Int, height: Int): Int =
        if (width <= 0 || height <= 0) 1778
        else (width * 1000L / height).coerceIn(420L, 2380L).toInt()

    fun sources(input: List<Source>): List<Source> =
        input
            .filter {
                it.url.startsWith("https://") &&
                    (it.audio == null || it.audio.startsWith("https://"))
            }
            .distinctBy { it.url to it.audio }
            .sortedWith(
                compareBy<Source> {
                        when {
                            it.hls -> 0
                            it.height in 361..720 -> 1
                            it.height in 721..1080 -> 2
                            else -> 3
                        }
                    }
                    .thenByDescending { it.height }
                    .thenBy { it.audio != null }
            )

    fun next(size: Int, current: Int, tried: Set<Int>): Int? {
        if (current !in 0 until size) return null
        return (1 until size).map { (it + current) % size }.firstOrNull { it !in tried }
    }

    // Try one different transport before refreshing a denied URL, not every resolution.
    fun alternative(sources: List<Source>, current: Int, tried: Set<Int>, http: Int?): Int? {
        if (http != 403) return next(sources.size, current, tried)
        val source = sources.getOrNull(current) ?: return null
        if (tried.size >= 2) return null
        return sources.indices.firstOrNull {
            it != current && it !in tried && sources[it].hls != source.hls
        }
            ?: sources.indices.firstOrNull {
                it != current &&
                    it !in tried &&
                    (sources[it].audio == null) != (source.audio == null)
            }
    }

    fun bookmark(position: Long, duration: Long): Long =
        if (duration > 5000 && position in 1000L..(duration - 5000L)) position else 0
}

// Fixed renditions need a source change. HLS keeps Media3's native adaptive selection.
class AdaptiveQuality {
    private var since = 0L
    private var pending = -1

    fun reset(now: Long) {
        since = now
        pending = -1
    }

    fun sample(
        items: List<Source>,
        current: Int,
        failed: Set<Int>,
        bps: Long,
        now: Long,
        stalled: Boolean = false,
    ): Int? {
        val item = items.getOrNull(current) ?: return null
        if (item.hls || item.height <= 0 || now - since < (if (stalled) 8000L else 20000L))
            return null
        val limit =
            when {
                stalled -> item.height - 1
                bps <= 0 -> return null
                bps >= 6000000 -> 1080
                bps >= 3000000 -> 720
                bps >= 1500000 -> 480
                bps >= 750000 -> 360
                else -> 240
            }
        val available =
            items.indices.filter { it !in failed && !items[it].hls && items[it].height > 0 }
        val best =
            available.filter { items[it].height <= limit }.maxByOrNull { items[it].height }
                ?: available.minByOrNull { items[it].height }
                ?: return null
        if (items[best].height == item.height || (stalled && items[best].height >= item.height)) {
            pending = -1
            return null
        }
        if (!stalled && pending != best) {
            pending = best
            return null
        }
        reset(now)
        return best
    }
}
