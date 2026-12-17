package vn.noads.player

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

internal const val project = "minhquan130599/NoAdsNoWorries"
internal const val repo = "https://github.com/$project/releases"

internal data class Release(val tag: String, val url: String, val hash: String, val size: Long) {
    fun valid() =
        Regex("""v[0-9]+\.[0-9]+\.[0-9]+""").matches(tag) &&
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

    suspend fun latest() =
        withContext(Dispatchers.IO) {
            val request =
                Request.Builder()
                    .url("https://api.github.com/repos/$project/releases/latest")
                    .build()
            client.newCall(request).execute().use { r ->
                check(r.isSuccessful)
                val json = JSONObject(r.body!!.string())
                val tag = json.getString("tag_name")
                if (!Plan.newer(tag, BuildConfig.VERSION_NAME)) return@withContext null
                val assets = json.getJSONArray("assets")
                (0 until assets.length())
                    .map { assets.getJSONObject(it) }
                    .map {
                        Release(
                            tag,
                            it.optString("browser_download_url"),
                            it.optString("digest"),
                            it.optLong("size"),
                        )
                    }
                    .firstOrNull { it.valid() } ?: throw IllegalArgumentException()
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
