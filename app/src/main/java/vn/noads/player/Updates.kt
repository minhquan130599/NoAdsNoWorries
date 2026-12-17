package vn.noads.player

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal const val project = "minhquan130599/NoAdsNoWorries"
internal const val repo = "https://github.com/$project/releases"

private val stableTag = Regex("""v[0-9]+\.[0-9]+\.[0-9]+""")

internal enum class UpdateChannel(val endpoint: String) {
    Stable("/latest"),
    Preview("?per_page=100");

    fun downloadUrl(tag: String): String {
        val suffix = if (this == Preview) "-Preview" else ""
        return "$repo/download/$tag/NoAdsNoWorries-${tag.drop(1)}$suffix.apk"
    }

    companion object {
        fun fromPackage(packageName: String) =
            if (packageName == "vn.noads.player.glass.preview") Preview else Stable
    }
}

internal sealed interface UpdateCheck {
    data object NoStableRelease : UpdateCheck
    data object NoPreviewRelease : UpdateCheck
    data object PreviewUpToDate : UpdateCheck
    data object UpToDate : UpdateCheck
    data object RateLimited : UpdateCheck
    data object NetworkError : UpdateCheck
    data object InvalidRelease : UpdateCheck
    data class HttpError(val status: Int) : UpdateCheck
    data class Available(val release: Release) : UpdateCheck

    fun message(): String = when (this) {
        NoStableRelease -> "GitHub chưa có bản phát hành ổn định."
        NoPreviewRelease -> "GitHub chưa có bản Preview tương thích."
        PreviewUpToDate -> "Không có bản Preview mới hơn."
        UpToDate -> "Không có phiên bản ổn định mới hơn."
        RateLimited -> "GitHub đang giới hạn lượt kiểm tra. Hãy thử lại sau."
        NetworkError -> "Không kết nối được GitHub. Hãy kiểm tra mạng rồi thử lại."
        InvalidRelease -> "Bản phát hành thiếu APK hoặc SHA-256 hợp lệ."
        is HttpError -> "GitHub trả về lỗi HTTP $status. Hãy thử lại sau."
        is Available -> "Đã có ${release.tag} · ${release.size / 1048576} MB"
    }

    companion object {
        fun from(
            code: Int,
            rateLimited: Boolean,
            installed: String,
            channel: UpdateChannel = UpdateChannel.Stable,
            readBody: () -> String,
        ): UpdateCheck = when {
            code == 404 -> if (channel == UpdateChannel.Preview) NoPreviewRelease else NoStableRelease
            code == 429 || (code == 403 && rateLimited) -> RateLimited
            code !in 200..299 -> HttpError(code)
            else -> try {
                if (channel == UpdateChannel.Preview) {
                    preview(JSONArray(readBody()), installed)
                } else stable(JSONObject(readBody()), installed)
            } catch (e: JSONException) {
                InvalidRelease
            }
        }

        private fun stable(json: JSONObject, installed: String): UpdateCheck {

            val tag = json.getString("tag_name")
            if (!stableTag.matches(tag) || json.optBoolean("draft") || json.optBoolean("prerelease"))
                return InvalidRelease
            if (!Plan.newer(tag, installed)) return UpToDate
            return asset(json.getJSONArray("assets"), tag, UpdateChannel.Stable)?.let(::Available)
                ?: InvalidRelease
        }

        private fun preview(list: JSONArray, installed: String): UpdateCheck {
            val channel = UpdateChannel.Preview
            var compatible = false
            var invalid = false
            var best: Release? = null
            for (i in 0 until list.length()) {
                val json = list.optJSONObject(i) ?: continue
                if (json.opt("prerelease") != true || json.opt("draft") != false) continue
                val tag = json.optString("tag_name")
                if (!stableTag.matches(tag)) continue
                val assets = json.optJSONArray("assets") ?: continue
                val expected = channel.downloadUrl(tag).substringAfterLast('/')
                // A prerelease for some other project component is not a Preview release.
                val hasPreviewApk = (0 until assets.length()).any {
                    assets.optJSONObject(it)?.optString("name") == expected
                }
                if (!hasPreviewApk) continue
                compatible = true
                if (!Plan.newer(tag, installed)) continue
                val release = asset(assets, tag, channel)
                if (release == null) {
                    invalid = true
                } else if (best == null || Plan.newer(tag, best.tag.removePrefix("v"))) {
                    best = release
                }
            }
            return best?.let(::Available)
                ?: if (invalid) InvalidRelease else if (compatible) PreviewUpToDate else NoPreviewRelease
        }

        private fun asset(assets: JSONArray, tag: String, channel: UpdateChannel): Release? =
            (0 until assets.length()).asSequence()
                .mapNotNull { assets.optJSONObject(it) }
                .filter {
                    channel != UpdateChannel.Preview ||
                        (it.optString("name") == channel.downloadUrl(tag).substringAfterLast('/') &&
                            it.opt("state") == "uploaded")
                }
                .map {
                    Release(
                        tag,
                        it.optString("browser_download_url"),
                        it.optString("digest"),
                        it.optLong("size"),
                        channel,
                    )
                }
                .firstOrNull { it.valid() }
    }
}

internal data class Release(
    val tag: String,
    val url: String,
    val hash: String,
    val size: Long,
    val channel: UpdateChannel = UpdateChannel.Stable,
) {
    fun valid() =
        stableTag.matches(tag) &&
            url == channel.downloadUrl(tag) &&
            Regex("sha256:[a-f0-9]{64}").matches(hash) &&
            size in 1..104857600L

    fun matchesFile(file: File): Boolean {
        if (!valid() || file.length() != size) return false
        val hash = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(65536)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                hash.update(buf, 0, n)
            }
        }
        return "sha256:" + hash.digest().hex() == this.hash
    }
}

internal data class Identity(
    val name: String,
    val version: String?,
    val code: Long,
    val signatures: Set<String>,
) {
    fun accepts(other: Identity, tag: String) =
        name == other.name &&
            other.code > code &&
            other.version == tag.removePrefix("v") &&
            Plan.newer(tag, version.orEmpty()) &&
            signatures.isNotEmpty() &&
            signatures == other.signatures
}

private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }

@Suppress("DEPRECATION")
private fun PackageInfo.identity(): Identity {
    val signers = if (Build.VERSION.SDK_INT >= 28) signingInfo?.apkContentsSigners else signatures
    return Identity(
        packageName,
        versionName,
        if (Build.VERSION.SDK_INT >= 28) longVersionCode else versionCode.toLong(),
        signers
            .orEmpty()
            .map { MessageDigest.getInstance("SHA-256").digest(it.toByteArray()).hex() }
            .toSet(),
    )
}

internal object Updates {
    private val client =
        OkHttpClient.Builder().followSslRedirects(false).callTimeout(3, TimeUnit.MINUTES).build()

    private val metadata = client.newBuilder()
        .callTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()

    suspend fun latest(): UpdateCheck =
        withContext(Dispatchers.IO) {
            val channel = UpdateChannel.fromPackage(BuildConfig.APPLICATION_ID)
            val request = Request.Builder()
                .url("https://api.github.com/repos/$project/releases${channel.endpoint}")
                .header("Accept", "application/vnd.github+json")
                .build()
            try {
                metadata.newCall(request).execute().use { response ->
                    UpdateCheck.from(
                        response.code,
                        response.header("X-RateLimit-Remaining") == "0" ||
                            response.header("Retry-After") != null,
                        BuildConfig.VERSION_NAME,
                        channel,
                    ) { response.body?.string().orEmpty() }
                }
            } catch (e: IOException) {
                UpdateCheck.NetworkError
            }
        }

    @Suppress("DEPRECATION")
    fun verify(ctx: Context, file: File, release: Release) {
        require(release.channel == UpdateChannel.fromPackage(ctx.packageName))
        require(release.matchesFile(file))
        val flags =
            if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
            else PackageManager.GET_SIGNATURES
        val pm = ctx.packageManager
        val candidate =
            requireNotNull(pm.getPackageArchiveInfo(file.absolutePath, flags)).identity()
        require(
            pm.getPackageInfo(ctx.packageName, flags).identity().accepts(candidate, release.tag)
        )
    }

    suspend fun download(ctx: Context, release: Release, progress: (Int) -> Unit) =
        withContext(Dispatchers.IO) {
            require(release.channel == UpdateChannel.fromPackage(ctx.packageName) && release.valid())
            val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
            val tmp = File.createTempFile("update-", ".apk", dir)
            try {
                client.newCall(Request.Builder().url(release.url).build()).execute().use { response
                    ->
                    check(response.isSuccessful)
                    val input = response.body!!.byteStream()
                    tmp.outputStream().use { out ->
                        val buf = ByteArray(65536)
                        var size = 0L
                        var last = 0
                        while (true) {
                            ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            size += n
                            require(size <= release.size)
                            out.write(buf, 0, n)
                            val pct = (size * 100 / release.size).toInt()
                            if (pct != last) {
                                last = pct
                                withContext(Dispatchers.Main) { progress(pct) }
                            }
                        }
                    }
                }
                verify(ctx, tmp, release)
                ensureActive()
                val apk = File(dir, "verified.apk")
                check(tmp.renameTo(apk))
                apk
            } finally {
                tmp.delete()
            }
        }

    fun installer(ctx: Context, apk: File): Intent {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".updates", apk)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
