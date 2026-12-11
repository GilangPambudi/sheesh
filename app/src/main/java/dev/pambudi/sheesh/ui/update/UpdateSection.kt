package dev.pambudi.sheesh.ui.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.pambudi.sheesh.update.AppRelease
import dev.pambudi.sheesh.update.Updater

/** Baris "Perbarui Aplikasi" di Setelan: versi terpasang, status, dan tombol aksi. */
@Composable
fun UpdateSection(
    state: UpdateUiState,
    onCheck: () -> Unit,
    onOpenDialog: () -> Unit,
) {
    val status = state.status
    val subtitle = when (status) {
        UpdateStatus.Idle -> "Versi terpasang v${state.currentVersion}"
        UpdateStatus.Checking -> "Memeriksa rilis terbaru di GitHub..."
        UpdateStatus.UpToDate -> "v${state.currentVersion} sudah versi terbaru"
        is UpdateStatus.Available -> "Versi ${status.release.version} tersedia (terpasang v${state.currentVersion})"
        is UpdateStatus.WaitingPermission -> "Izinkan Sheesh memasang aplikasi, lalu kembali ke sini"
        is UpdateStatus.Downloading -> "Mengunduh v${status.release.version} · ${status.percent}%"
        is UpdateStatus.Installing -> "Membuka layar pemasangan Android..."
        is UpdateStatus.Failed -> status.message
    }
    val busy = status == UpdateStatus.Checking ||
        status is UpdateStatus.Downloading ||
        status is UpdateStatus.Installing ||
        status is UpdateStatus.WaitingPermission

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            ) {
                Text(
                    text = "Perbarui Aplikasi",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = if (status is UpdateStatus.Failed) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (status is UpdateStatus.Available) {
                FilledTonalButton(onClick = onOpenDialog, shape = CircleShape) {
                    Text("Perbarui")
                }
            } else {
                FilledTonalButton(onClick = onCheck, enabled = !busy, shape = CircleShape) {
                    Text(if (status == UpdateStatus.Checking) "Memeriksa..." else "Cek")
                }
            }
        }

        if (status is UpdateStatus.Downloading) {
            LinearProgressIndicator(
                progress = { status.percent / 100f },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Dialog "Versi X tersedia" dengan catatan rilis ringkas, tombol Perbarui / Nanti. */
@Composable
fun UpdateDialog(
    release: AppRelease,
    isDebugBuild: Boolean,
    onUpdate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val notes = Updater.trimNotes(release.notes)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Versi ${release.version} tersedia") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (notes.isNotBlank()) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isDebugBuild) {
                    Text(
                        text = "Ini build debug, jadi tidak memasang pembaruan sendiri. Pasang APK rilis secara manual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            if (isDebugBuild) {
                TextButton(onClick = onDismiss) { Text("Tutup") }
            } else {
                TextButton(onClick = onUpdate) { Text("Perbarui") }
            }
        },
        dismissButton = if (isDebugBuild) {
            null
        } else {
            { TextButton(onClick = onDismiss) { Text("Nanti") } }
        },
    )
}
