package com.vidhilok.app.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vidhilok.app.R
import kotlinx.coroutines.launch

/** Tells the person about a new version when the app opens: download, then Android's own install screen. */
@Composable
fun UpdatePrompt(updater: AppUpdater) {
    val state by updater.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var askedPermission by remember { mutableStateOf(false) }

    val install: (UpdateState.Ready) -> Unit = {
        if (updater.canInstall()) updater.install(context, it.file) else { askedPermission = true; updater.askPermission(context) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        scope.launch { updater.check() }
        // Back from Android's switch: go straight on to the install screen.
        val ready = updater.state.value as? UpdateState.Ready
        if (askedPermission && ready != null && updater.canInstall()) { askedPermission = false; install(ready) }
    }
    // A finished download goes straight on to the install screen, once.
    val ready = state as? UpdateState.Ready
    LaunchedEffect(ready?.release?.version) { if (ready != null) install(ready) }

    val release = when (val s = state) {
        UpdateState.None -> return
        is UpdateState.Available -> s.release
        is UpdateState.Downloading -> s.release
        is UpdateState.Ready -> s.release
    }
    AlertDialog(
        onDismissRequest = { if (state !is UpdateState.Downloading) updater.later(release) },
        title = { Text(stringResource(R.string.update_title)) },
        text = {
            Column {
                Text(stringResource(R.string.update_body, release.version, (release.size / 1_000_000).toInt()))
                val s = state
                if (s is UpdateState.Available && s.failed) Text(stringResource(R.string.update_failed), Modifier.padding(top = 10.dp))
                if (s is UpdateState.Ready && !updater.canInstall()) Text(stringResource(R.string.update_allow), Modifier.padding(top = 10.dp))
                if (s is UpdateState.Downloading) LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth().padding(top = 16.dp))
            }
        },
        confirmButton = {
            when (val s = state) {
                is UpdateState.Available -> TextButton({ scope.launch { updater.download(release) } }) { Text(stringResource(R.string.update_now)) }
                is UpdateState.Ready -> TextButton({ install(s) }) { Text(stringResource(R.string.update_install)) }
                else -> Text(stringResource(R.string.update_downloading), Modifier.padding(12.dp))
            }
        },
        dismissButton = { if (state !is UpdateState.Downloading) TextButton({ updater.later(release) }) { Text(stringResource(R.string.update_later)) } },
    )
}
