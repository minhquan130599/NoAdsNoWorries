package vn.noads.player

import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PreviewUpdateChannelTest {
    private val preview = UpdateChannel.Preview
    private val digest = "sha256:" + "1".repeat(64)

    private fun check(body: String = "[]", code: Int = 200, installed: String = "1.5.1") =
        UpdateCheck.from(code, false, installed, preview) { body }

    private fun record(
        tag: String = "v1.5.2",
        prerelease: Boolean = true,
        draft: Boolean = false,
        url: String = preview.downloadUrl(tag),
        name: String = preview.downloadUrl(tag).substringAfterLast('/'),
        hash: String = digest,
        size: Long = 6291456,
        state: String = "uploaded",
    ) = """{"tag_name":"$tag","prerelease":$prerelease,"draft":$draft,"assets":[{"name":"$name","browser_download_url":"$url","digest":"$hash","size":$size,"state":"$state"}]}"""

    @Test fun channelIsFixedByPackageAndDoesNotSelectOtherPreviewPackages() {
        assertEquals(preview, UpdateChannel.fromPackage("vn.noads.player.glass.preview"))
        assertEquals(UpdateChannel.Stable, UpdateChannel.fromPackage("vn.noads.player"))
        assertEquals(UpdateChannel.Stable, UpdateChannel.fromPackage("vn.noads.player.glass.next"))
        assertEquals(UpdateChannel.Stable, UpdateChannel.fromPackage("vn.noads.player.glass.v150"))
    }

    @Test fun previewHandlesEmptyMissingAndIncompatibleReleases() {
        assertEquals(UpdateCheck.NoPreviewRelease, check(code = 404))
        assertEquals(UpdateCheck.NoPreviewRelease, check())
        assertEquals(UpdateCheck.NoPreviewRelease, check("[" + record(name = "unrelated.apk") + "]"))
        assertEquals(UpdateCheck.NoPreviewRelease, check("[" + record(prerelease = false) + "]"))
        assertEquals(UpdateCheck.NoPreviewRelease, check("[" + record(draft = true) + "]"))
        assertEquals(UpdateCheck.InvalidRelease, check("{malformed"))
        assertEquals(UpdateCheck.RateLimited, check(code = 429))
    }

    @Test fun previewChoosesNewestCompatibleVersionNumericallyRegardlessOfOrder() {
        val answer = check(listOf(record("v1.5.2"), record("v1.5.10"), record("v1.5.9")).joinToString(",", "[", "]"))
        assertEquals(UpdateCheck.Available(Release("v1.5.10", preview.downloadUrl("v1.5.10"), digest, 6291456, preview)), answer)
        assertEquals(UpdateCheck.PreviewUpToDate, check("[" + record("v1.5.1") + "]"))
        assertEquals(UpdateCheck.PreviewUpToDate, check("[" + record("v1.5.0") + "]"))
    }

    @Test fun previewRejectsInvalidDigestSizeLocationAndUploadState() {
        listOf(
            record(hash = ""),
            record(hash = "sha256:invalid"),
            record(size = 0),
            record(size = 104857601),
            record(url = "https://example.com/update.apk"),
            record(url = UpdateChannel.Stable.downloadUrl("v1.5.2")),
            record(state = "new")
        ).forEach { assertEquals(UpdateCheck.InvalidRelease, check("[$it]")) }
    }

    @Test fun previewValidatesDownloadedBytesRatherThanTrustingMetadataAlone() {
        val file = File.createTempFile("preview-fixture-", ".apk")
        try {
            val apk = Release("v1.5.2", preview.downloadUrl("v1.5.2"),
                "sha256:ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", 3, preview)
            file.writeText("abc")
            assertTrue(apk.matchesFile(file))
            file.writeText("bad")
            assertFalse(apk.matchesFile(file))
            file.writeText("ab")
            assertFalse(apk.matchesFile(file))
        } finally {
            file.delete()
        }
    }

    @Test fun previewRetainsExactIdentityAndCannotInstallDowngrade() {
        val installed = Identity("vn.noads.player.glass.preview", "1.5.1", 152, setOf("existing"))
        val new = installed.copy(version = "1.5.2", code = 153)
        assertTrue(installed.accepts(new, "v1.5.2"))
        assertFalse(installed.accepts(new.copy(signatures = setOf("replacement")), "v1.5.2"))
        assertFalse(installed.accepts(new.copy(name = "vn.noads.player"), "v1.5.2"))
        assertFalse(installed.accepts(new.copy(version = "1.5.3"), "v1.5.2"))
        assertFalse(installed.accepts(new.copy(code = 152), "v1.5.2"))
        assertFalse(installed.accepts(new.copy(version = "1.5.0"), "v1.5.0"))
    }
}
