package com.pepperledger.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pepperledger.app.util.AppUpdater
import com.pepperledger.app.util.ReleaseInfo
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private sealed interface UpdateState {
    data object Checking : UpdateState
    data class UpToDate(val latestTag: String?) : UpdateState
    data class Available(val release: ReleaseInfo) : UpdateState
    data class Downloading(val release: ReleaseInfo) : UpdateState
    data class ReadyToInstall(val apkFile: File, val message: String) : UpdateState
    data class Error(val message: String) : UpdateState
}

@Composable
fun UpdateDialog(
    onDismiss: () -> Unit,
    initialRelease: ReleaseInfo? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentVersion = remember { AppUpdater.currentVersionName() }

    var updateState by remember(initialRelease) {
        mutableStateOf<UpdateState>(
            if (initialRelease != null) UpdateState.Available(initialRelease) else UpdateState.Checking,
        )
    }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    fun runCheck() {
        updateState = UpdateState.Checking
        scope.launch {
            updateState = try {
                val latest = AppUpdater.checkLatestRelease()
                when {
                    latest == null -> UpdateState.UpToDate(null)
                    latest.isNewer -> UpdateState.Available(latest)
                    else -> UpdateState.UpToDate(latest.tagName)
                }
            } catch (e: Exception) {
                UpdateState.Error(e.message ?: "Failed to check GitHub Releases.")
            }
        }
    }

    fun startDownload(release: ReleaseInfo) {
        downloadProgress = 0f
        updateState = UpdateState.Downloading(release)
        scope.launch {
            try {
                val file = AppUpdater.downloadApk(context, release) { progress ->
                    downloadProgress = progress
                }
                val launched = AppUpdater.installApkOrRequestPermission(context, file)
                if (launched) {
                    updateState = UpdateState.ReadyToInstall(
                        apkFile = file,
                        message = "Installer opened. Tap Update to finish installing ${release.tagName}.",
                    )
                } else {
                    updateState = UpdateState.ReadyToInstall(
                        apkFile = file,
                        message = "Allow 'Install unknown apps' for Pepper Ledger in Settings, then tap Install.",
                    )
                }
            } catch (e: Exception) {
                updateState = UpdateState.Error(e.message ?: "Download failed.")
            }
        }
    }

    LaunchedEffect(initialRelease) {
        if (initialRelease == null) {
            runCheck()
        }
    }

    val canDismiss = updateState !is UpdateState.Downloading

    AlertDialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        title = { Text("App Updates") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Installed version: v$currentVersion",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                when (val state = updateState) {
                    UpdateState.Checking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Checking GitHub Releases…")
                        }
                    }

                    is UpdateState.UpToDate -> {
                        val suffix = state.latestTag?.let { " (latest: $it)" } ?: ""
                        Text("You're up to date$suffix.")
                    }

                    is UpdateState.Available -> {
                        val sizeMb = if (state.release.apkSizeBytes > 0) {
                            String.format(Locale.US, " (%.1f MB)", state.release.apkSizeBytes / (1024.0 * 1024.0))
                        } else {
                            ""
                        }
                        Text(
                            text = "New version available: ${state.release.tagName}$sizeMb",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        if (state.release.notes.isNotBlank()) {
                            Text(
                                text = state.release.notes.take(400),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }

                    is UpdateState.Downloading -> {
                        Text("Downloading ${state.release.tagName}… ${(downloadProgress * 100).toInt()}%")
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is UpdateState.ReadyToInstall -> {
                        Text(state.message)
                    }

                    is UpdateState.Error -> {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (val state = updateState) {
                is UpdateState.Available -> {
                    TextButton(onClick = { startDownload(state.release) }) {
                        Text("Download & Install")
                    }
                }

                is UpdateState.ReadyToInstall -> {
                    TextButton(
                        onClick = { AppUpdater.installApkOrRequestPermission(context, state.apkFile) },
                    ) {
                        Text("Install")
                    }
                }

                is UpdateState.Error -> {
                    TextButton(onClick = { runCheck() }) {
                        Text("Retry")
                    }
                }

                else -> {}
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = canDismiss,
            ) {
                Text(if (updateState is UpdateState.UpToDate) "Done" else "Close")
            }
        },
    )
}
