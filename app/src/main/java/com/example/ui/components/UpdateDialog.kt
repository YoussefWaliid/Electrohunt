package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.UpdateDialogState
import com.example.ui.i18n.LocalAppStrings
import com.example.updater.ReleaseInfo
import java.io.File

@Composable
fun UpdateDialogHost(
  state: UpdateDialogState,
  onDownload: (ReleaseInfo) -> Unit,
  onInstall: (ReleaseInfo, File) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current

  when (state) {
    UpdateDialogState.Hidden -> Unit
    UpdateDialogState.Checking -> {
      AlertDialog(
        onDismissRequest = onDismiss,
        icon = { CircularProgressIndicator(modifier = Modifier.size(32.dp)) },
        title = { Text(strings.checkingUpdates) },
        text = { Text("${strings.currentVersionLabel}: v${BuildConfig.VERSION_NAME}") },
        confirmButton = {
          TextButton(onClick = onDismiss, modifier = Modifier.testTag("update_cancel_btn")) {
            Text(strings.later)
          }
        },
      )
    }
    UpdateDialogState.UpToDate -> {
      AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
          Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
        },
        title = { Text("v${BuildConfig.VERSION_NAME}") },
        text = { Text(strings.upToDateMessage) },
        confirmButton = {
          Button(onClick = onDismiss, modifier = Modifier.testTag("update_ok_btn")) {
            Text("OK")
          }
        },
      )
    }
    is UpdateDialogState.Available -> {
      val sizeMb =
        if (state.release.apkSizeBytes > 0) {
          String.format("%.1f MB", state.release.apkSizeBytes / (1024f * 1024f))
        } else ""
      AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
          Icon(
            imageVector = Icons.Filled.SystemUpdate,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
        },
        title = { Text("${strings.updateAvailableTitle}: ${state.release.tagName}") },
        text = {
          Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            Text(
              text =
                "v${BuildConfig.VERSION_NAME} → ${state.release.tagName}" +
                  if (sizeMb.isNotBlank()) " ($sizeMb)" else "",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            if (state.release.releaseNotes.isNotBlank()) {
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = state.release.releaseNotes,
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        },
        confirmButton = {
          Button(
            onClick = { onDownload(state.release) },
            modifier = Modifier.testTag("update_download_btn"),
          ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(" ${strings.updateDownloadInstall}")
          }
        },
        dismissButton = {
          TextButton(onClick = onDismiss, modifier = Modifier.testTag("update_later_btn")) {
            Text(strings.later)
          }
        },
      )
    }
    is UpdateDialogState.Downloading -> {
      AlertDialog(
        onDismissRequest = {},
        title = { Text("${strings.downloadingUpdate} (${state.release.tagName})") },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.totalBytes > 0) {
              LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier.fillMaxWidth().height(8.dp),
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "${(state.progress * 100).toInt()}%",
                  style = MaterialTheme.typography.labelMedium,
                )
                Text(
                  text =
                    String.format(
                      "%.1f / %.1f MB",
                      state.downloadedBytes / (1024f * 1024f),
                      state.totalBytes / (1024f * 1024f),
                    ),
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            } else {
              LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(8.dp))
            }
          }
        },
        confirmButton = {
          TextButton(onClick = onDismiss, modifier = Modifier.testTag("update_cancel_dl_btn")) {
            Text(strings.later)
          }
        },
      )
    }
    is UpdateDialogState.ReadyToInstall -> {
      AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
          Icon(
            imageVector = Icons.Filled.SystemUpdate,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
        },
        title = { Text(state.release.tagName) },
        text = { Text(state.release.apkFileName) },
        confirmButton = {
          Button(
            onClick = { onInstall(state.release, state.apkFile) },
            modifier = Modifier.testTag("update_install_btn"),
          ) {
            Text(strings.installUpdateNow)
          }
        },
        dismissButton = {
          TextButton(onClick = onDismiss) { Text(strings.later) }
        },
      )
    }
    is UpdateDialogState.NeedsPermission -> {
      AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
          Icon(
            imageVector = Icons.Filled.Security,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
          )
        },
        title = { Text(strings.permissionRequiredTitle) },
        text = { Text(strings.permissionRequiredBody) },
        confirmButton = {
          Button(
            onClick = {
              runCatching {
                context.startActivity(state.settingsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
              }
              onInstall(state.release, state.apkFile)
            },
            modifier = Modifier.testTag("update_grant_perm_btn"),
          ) {
            Text(strings.openSettings)
          }
        },
        dismissButton = {
          TextButton(onClick = onDismiss) { Text(strings.later) }
        },
      )
    }
    is UpdateDialogState.Error -> {
      AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
          Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
          )
        },
        title = { Text("Update Check") },
        text = { Text(state.message) },
        confirmButton = {
          Button(onClick = onDismiss, modifier = Modifier.testTag("update_err_ok_btn")) {
            Text("OK")
          }
        },
      )
    }
  }
}
