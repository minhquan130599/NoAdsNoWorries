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

    fun bookmark(position: Long, duration: Long): Long =
        if (duration > 5000 && position in 1000L..(duration - 5000L)) position else 0
}
