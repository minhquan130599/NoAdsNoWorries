package vn.noads.player

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UpdateCheckTest {
    private fun check(code: Int, body: String = "", limited: Boolean = false) =
        UpdateCheck.from(code, limited, "1.5.1") { body }

    @Test fun noStableReleaseIsNotANetworkError() {
        assertEquals(UpdateCheck.NoStableRelease, check(404))
        assertEquals(UpdateCheck.RateLimited, check(403, limited = true))
        assertEquals(UpdateCheck.RateLimited, check(429))
        assertEquals(UpdateCheck.HttpError(403), check(403))
        assertEquals(UpdateCheck.HttpError(503), check(503))
    }

    @Test fun malformedJsonAndInvalidAssetsAreNotNetworkErrors() {
        assertEquals(UpdateCheck.InvalidRelease, check(200, "oops"))
        assertEquals(UpdateCheck.InvalidRelease, check(200, """{"tag_name":"v1.5.2","assets":[]}"""))
        assertEquals(UpdateCheck.InvalidRelease, check(200, """{"tag_name":"v1.5.2","prerelease":true}"""))
        assertEquals(UpdateCheck.UpToDate, check(200, """{"tag_name":"v1.5.1"}"""))
    }

    @Test fun validStableApkCanBeOfferedWithoutRelaxingUrlAndDigestChecks() {
        fun body(url: String, digest: String) =
            """{"tag_name":"v1.5.2","assets":[null,{"browser_download_url":"$url","digest":"$digest","size":6291456}]}"""
        val url = "$repo/download/v1.5.2/NoAdsNoWorries-1.5.2.apk"
        val digest = "sha256:" + "1".repeat(64)
        assertEquals(UpdateCheck.Available(Release("v1.5.2", url, digest, 6291456)), check(200, body(url, digest)))
        assertEquals(UpdateCheck.InvalidRelease, check(200, body(url, "")))
        assertEquals(UpdateCheck.InvalidRelease, check(200, body("https://example.com/candidate.apk", digest)))
    }
}
