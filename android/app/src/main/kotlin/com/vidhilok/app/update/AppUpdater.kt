package com.vidhilok.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import com.vidhilok.app.BuildConfig
import com.vidhilok.core.network.AppRelease
import com.vidhilok.core.network.AppReleases
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

sealed interface UpdateState {
    data object None : UpdateState
    data class Available(val release: AppRelease, val failed: Boolean = false) : UpdateState
    data class Downloading(val release: AppRelease, val progress: Float) : UpdateState
    /** Downloaded and checked; Android's installer puts it over this app, keeping its data. */
    data class Ready(val release: AppRelease, val file: File) : UpdateState
}

/**
 * Updates the app in place from our GitHub releases. Android itself only accepts a file signed with
 * the same key as this app, and always asks the person before installing.
 */
class AppUpdater(private val context: Context, private val releases: AppReleases) {
    private val dir = File(context.cacheDir, "updates")
    private val _state = MutableStateFlow<UpdateState>(UpdateState.None)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private var checkedAt = 0L
    private var later: String? = null

    /** Looks for a newer version, at most every half hour. Without internet nothing is shown. */
    suspend fun check() {
        val now = SystemClock.elapsedRealtime()
        if (_state.value != UpdateState.None || (checkedAt != 0L && now - checkedAt < CHECK_EVERY_MS)) return
        checkedAt = now
        try {
            val r = releases.newerThan(BuildConfig.VERSION_NAME)
            if (r == null) withContext(Dispatchers.IO) { dir.deleteRecursively() }
            else if (r.version != later) _state.value = UpdateState.Available(r)
        } catch (e: CancellationException) {
            checkedAt = 0L
            throw e
        } catch (_: Exception) {
            checkedAt = 0L // try again the next time the app is opened
        }
    }

    suspend fun download(release: AppRelease) {
        _state.value = UpdateState.Downloading(release, 0f)
        val file = File(dir, "vidhilok-${release.version}.apk")
        try {
            val have = withContext(Dispatchers.IO) {
                dir.mkdirs()
                dir.listFiles().orEmpty().filter { it != file }.forEach { it.delete() }
                file.exists() && AppReleases.matches(file, release)
            }
            if (!have) releases.download(release, file) { _state.value = UpdateState.Downloading(release, it) }
            _state.value = UpdateState.Ready(release, file)
        } catch (e: CancellationException) {
            _state.value = UpdateState.Available(release)
            throw e
        } catch (_: Exception) {
            _state.value = UpdateState.Available(release, failed = true)
        }
    }

    /** "Later": not asked again for this version until the app is started afresh. */
    fun later(release: AppRelease) {
        later = release.version
        _state.value = UpdateState.None
    }

    fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Android asks once whether Vidhilok may install updates; this opens that switch. */
    fun askPermission(from: Context) {
        from.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
    }

    fun install(from: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
        from.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
        )
    }

    private companion object { const val CHECK_EVERY_MS = 30 * 60 * 1000L }
}
