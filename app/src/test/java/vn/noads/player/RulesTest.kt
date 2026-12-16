package vn.noads.player

import org.junit.Assert.*
import org.junit.Test

class RulesTest {
    private val key = "AbcdEFG_1-2"

    @Test
    fun watch() {
        assertEquals(key, Rules.id("https://www.youtube.com/watch?feature=share&v=$key&t=30"))
    }

    @Test
    fun share() {
        assertEquals(key, Rules.id("Xem ngay https://youtu.be/$key?si=abc"))
    }

    @Test
    fun mobile() {
        assertEquals(key, Rules.id("https://m.youtube.com/shorts/$key"))
    }

    @Test
    fun live() {
        assertEquals(key, Rules.id("https://youtube.com/live/$key/"))
    }

    @Test
    fun canonical() {
        assertEquals(key, Rules.id(Rules.url(key)))
    }

    @Test
    fun wrongHosts() {
        for (host in
            listOf(
                "youtube.com.example.org",
                "other.test",
                "example.com@youtube.com",
                "youtube.com@other.test",
                "youtube.com:8080",
            )) assertNull(Rules.id("https://$host/watch?v=$key"))
    }

    @Test
    fun invalid() {
        listOf(
                "https://youtu.be/abc",
                "https://youtu.be/",
                "https://youtube.com/watch?list=abc",
                "file:///etc/example",
                "https://youtube.com/shorts/12345678901/a",
                "nhạc thư giãn",
            )
            .forEach { assertNull(Rules.id(it)) }
    }

    @Test
    fun skipRange() {
        val ranges = listOf(1000L until 2000L)
        assertNull(Rules.skip(999L, ranges))
        assertEquals(2000L, Rules.skip(1000L, ranges))
        assertEquals(2000L, Rules.skip(1999L, ranges))
        assertNull(Rules.skip(2000L, ranges))
    }

    @Test
    fun overlaps() {
        assertEquals(4500L, Rules.skip(1500L, listOf(0L until 2000L, 1200L until 4500L)))
        assertNull(Rules.skip(1000L, emptyList()))
    }
}
