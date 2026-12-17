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
import org.json.JSONException
import org.json.JSONObject

internal const val project = "minhquan130599/NoAdsNoWorries"
internal const val repo = "https://github.com/$project/releases"

private val stableTag = Regex("""v[0-9]+\.[0-9]+\.[0-9]+""")

internal sealed interface UpdateCheck {
    data object NoStableRelease : UpdateCheck
    data object UpToDate : UpdateCheck
    data object RateLimited : UpdateCheck
    data object NetworkError : UpdateCheck
    data object InvalidRelease : UpdateCheck
    data class HttpError(val status: Int) : UpdateCheck
    data class Available(val release: Release) : UpdateCheck

    fun message(): String = when (this) {
        NoStableRelease -> "GitHub chưa có bản phát hành ổn định."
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
            readBody: () -> String,
        ): UpdateCheck = when {
            code == 404 -> NoStableRelease
            code == 429 || (code == 403 && rateLimited) -> RateLimited
            code !in 200..299 -> HttpError(code)
            else -> try {
                val json = JSONObject(readBody())
                val tag = json.getString("tag_name")
                when {
                    !stableTag.matches(tag) || json.optBoolean("draft") || json.optBoolean("prerelease") ->
                        InvalidRelease
                    !Plan.newer(tag, installed) -> UpToDate
                    else -> {
                        val assets = json.getJSONArray("assets")
                        (0 until assets.length()).asSequence()
                            .mapNotNull { assets.optJSONObject(it) }
                            .map {
                                Release(
                                    tag,
                                    it.optString("browser_download_url"),
                                    it.optString("digest"),
                                    it.optLong("size"),
                                )
                            }
                            .firstOrNull { it.valid() }
                            ?.let(::Available) ?: InvalidRelease
                    }
                }
            } catch (e: JSONException) {
                InvalidRelease
            }
        }
    }
}

internal data class Release(val tag: String, val url: String, val hash: String, val size: Long) {
    fun valid() =
        stableTag.matches(tag) &&
            url == "$repo/download/$tag/NoAdsNoWorries-${tag.drop(1)}.apk" &&
            Regex("sha256:[a-f0-9]{64}").matches(hash) &&
            size in 1..104857600L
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
            val request = Request.Builder()
                .url("https://api.github.com/repos/$project/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .build()
            try {
                metadata.newCall(request).execute().use { response ->
                    UpdateCheck.from(
                        response.code,
                        response.header("X-RateLimit-Remaining") == "0" ||
                            response.header("Retry-After") != null,
                        BuildConfig.VERSION_NAME,
                    ) { response.body?.string().orEmpty() }
                }
            } catch (e: IOException) {
                UpdateCheck.NetworkError
            }
        }

    @Suppress("DEPRECATION")
    fun verify(ctx: Context, file: File, release: Release) {
        require(release.valid() && file.length() == release.size)
        val hash = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(65536)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                hash.update(buf, 0, n)
            }
        }
        require("sha256:" + hash.digest().hex() == release.hash)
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
            require(release.valid())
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
