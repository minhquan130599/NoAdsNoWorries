package vn.noads.player

import android.content.ClipboardManager
import android.provider.Settings
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DnsSettingsTest {
    @Test fun androidVersionGate() {
        assertFalse(DnsSettings.supported(26))
        assertFalse(DnsSettings.supported(27))
        assertTrue(DnsSettings.supported(28))
        assertTrue(DnsSettings.supported(35))
    }

    @Test fun onlyOpensSystemNetworkSettings() {
        val app = RuntimeEnvironment.getApplication()
        assertTrue(DnsSettings.openNetworkSettings(app))
        assertEquals(Settings.ACTION_WIRELESS_SETTINGS, shadowOf(app).nextStartedActivity.action)
    }

    @Test fun explicitlyCopiesOnlyPublicResolverHostname() {
        val app = RuntimeEnvironment.getApplication()
        val clipboard = app.getSystemService(ClipboardManager::class.java)
        assertTrue(DnsSettings.copyHostname(app))
        assertEquals("dns.adguard-dns.com", clipboard.primaryClip!!.getItemAt(0).text.toString())
    }
}
