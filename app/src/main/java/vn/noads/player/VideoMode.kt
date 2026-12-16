package vn.noads.player

/** A layout change never ends the playback session. Only an explicit close does. */
enum class VideoMode {
    AUTO,
    FULL,
    PORTRAIT,
    DOCKED;

    fun isWide(landscape: Boolean) = this == FULL || (this == AUTO && landscape)

    fun back(fullscreen: Boolean) = if (fullscreen) PORTRAIT else DOCKED
}
