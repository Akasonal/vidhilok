package com.vidhilok.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** A published version of the app. [sha256] is GitHub's checksum of the file, in hex. */
data class AppRelease(val version: String, val apkUrl: String, val size: Long, val sha256: String)

/** The app's own releases on GitHub ([repo] = "owner/name", public): finds a newer one and downloads it. */
class AppReleases(private val repo: String, private val client: OkHttpClient = VidhilokApi.defaultClient()) {

    /** The newest release above [current], or null. Test builds are pre-releases, so those count too. */
    suspend fun newerThan(current: String): AppRelease? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("https://api.github.com/repos/$repo/releases?per_page=20")
            .header("Accept", "application/vnd.github+json").build()
        client.newCall(request).execute().use { r ->
            if (!r.isSuccessful) throw ApiException(r.code, null)
            pickNewer(r.body.string(), current, repo)
        }
    }

    /** Saves the release to [file]; the file only appears once complete and matching its checksum. */
    suspend fun download(release: AppRelease, file: File, onProgress: (Float) -> Unit) = withContext(Dispatchers.IO) {
        val part = File(file.path + ".part")
        try {
            client.newCall(Request.Builder().url(release.apkUrl).build()).execute().use { r ->
                if (!r.isSuccessful) throw ApiException(r.code, null)
                r.body.byteStream().use { input ->
                    part.outputStream().use { out ->
                        val buffer = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            ensureActive()
                            val n = input.read(buffer)
                            if (n < 0) break
                            out.write(buffer, 0, n)
                            done += n
                            onProgress((done.toFloat() / release.size).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            if (!matches(part, release)) throw IOException("The download does not match its checksum")
            if (!part.renameTo(file)) throw IOException("Could not save the update")
        } finally {
            part.delete()
        }
    }

    companion object {
        fun matches(file: File, release: AppRelease): Boolean {
            if (file.length() != release.size) return false
            val sha = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    sha.update(buffer, 0, n)
                }
            }
            return sha.digest().joinToString("") { "%02x".format(it) } == release.sha256
        }
    }
}

@Serializable
private data class ReleaseDto(
    @SerialName("tag_name") val tag: String,
    val draft: Boolean = false,
    val assets: List<AssetDto> = emptyList(),
)

@Serializable
private data class AssetDto(
    val name: String,
    val size: Long,
    @SerialName("browser_download_url") val url: String,
    val digest: String? = null,
)

private val releasesJson = Json { ignoreUnknownKeys = true }

/** The highest version above [current] with an .apk from [repo] itself and a checksum. */
internal fun pickNewer(json: String, current: String, repo: String): AppRelease? {
    val now = versionOf(current) ?: return null
    return releasesJson.decodeFromString<List<ReleaseDto>>(json).filter { !it.draft }.mapNotNull { r ->
        val version = versionOf(r.tag) ?: return@mapNotNull null
        val apk = r.assets.firstOrNull { it.name.endsWith(".apk") && it.url.startsWith("https://github.com/$repo/releases/download/") } ?: return@mapNotNull null
        val sha = apk.digest?.takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:")?.lowercase() ?: return@mapNotNull null
        version to AppRelease(r.tag.removePrefix("v"), apk.url, apk.size, sha)
    }.filter { compare(it.first, now) > 0 }.maxWithOrNull { a, b -> compare(a.first, b.first) }?.second
}

/** "v0.12.0" → [0, 12, 0]; null for anything else. */
private fun versionOf(s: String): List<Int>? =
    s.removePrefix("v").split(".").map { it.toIntOrNull() ?: return null }.takeIf { it.size == 3 }

private fun compare(a: List<Int>, b: List<Int>): Int = a.zip(b).map { (x, y) -> x.compareTo(y) }.firstOrNull { it != 0 } ?: 0
