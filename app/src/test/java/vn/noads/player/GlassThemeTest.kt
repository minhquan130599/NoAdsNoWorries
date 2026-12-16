package vn.noads.player

import org.junit.Assert.*
import org.junit.Test

class GlassThemeTest {
    @Test
    fun missingOrInvalidKeyRestoresOriginalTheme() {
        assertEquals(GlassTheme.Aurora, GlassTheme.resolve(null))
        assertEquals(GlassTheme.Aurora, GlassTheme.resolve("deleted"))
    }

    @Test
    fun storedKeysRoundTrip() {
        GlassTheme.entries.forEach {
            assertTrue(it.key.isNotBlank())
            assertEquals(it, GlassTheme.resolve(it.key))
        }
    }

    @Test
    fun eachThemeHasItsOwnColorsAndLabel() {
        val themes = GlassTheme.entries
        assertEquals(6, themes.size)
        assertEquals(themes.size, themes.map { it.title }.distinct().size)
        assertEquals(themes.size, themes.map { it.light }.distinct().size)
    }
}
