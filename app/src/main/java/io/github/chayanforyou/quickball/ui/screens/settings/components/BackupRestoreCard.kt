package io.github.chayanforyou.quickball.ui.screens.settings.components

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.quickball.R
import io.github.chayanforyou.quickball.domain.models.BackupConfig
import io.github.chayanforyou.quickball.ui.components.rememberDocumentOpener
import io.github.chayanforyou.quickball.ui.components.rememberDocumentSaver
import io.github.chayanforyou.quickball.ui.theme.AppCardDefaults
import io.github.chayanforyou.quickball.ui.viewmodels.QuickBallViewModel
import io.github.chayanforyou.quickball.utils.LanguageUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val BACKUP_EXTENSION = ".qbbackup"

/**
 * Saves all settings to a file and restores them from one.
 */
@Composable
fun BackupRestoreCard(
    viewModel: QuickBallViewModel,
    onRestored: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Checked backup waiting for the user to confirm
    var pendingBackup by rememberSaveable { mutableStateOf<String?>(null) }

    fun showMessage(message: String, duration: Int = Toast.LENGTH_SHORT) {
        Toast.makeText(context, message, duration).show()
    }

    fun restore(json: String) {
        val config = BackupConfig.fromJson(json) ?: return
        val skipped = viewModel.restoreBackup(config)
        onRestored()
        if (skipped > 0) {
            showMessage(context.getString(R.string.backup_restored_skipped, skipped), Toast.LENGTH_LONG)
        } else {
            showMessage(context.getString(R.string.backup_restored))
        }

        // Last, because it recreates the activity
        LanguageUtils.getAllLanguages()
            .find { it.code == config.language && it != LanguageUtils.getCurrentLanguage(context) }
            ?.let { LanguageUtils.setLanguage(context, it) }
    }

    val saveBackup = rememberDocumentSaver(
        content = { viewModel.createBackup(LanguageUtils.getCurrentLanguage(context).code) },
        onResult = { saved ->
            showMessage(context.getString(if (saved) R.string.backup_saved else R.string.backup_failed))
        }
    )

    val openBackup = rememberDocumentOpener(BACKUP_EXTENSION) { json ->
        if (json != null && BackupConfig.fromJson(json) != null) {
            pendingBackup = json
        } else {
            showMessage(context.getString(R.string.restore_failed))
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = AppCardDefaults.cardColors()
    ) {
        BackupActionRow(
            icon = Icons.Outlined.FileUpload,
            title = stringResource(R.string.backup_title),
            description = stringResource(R.string.backup_description),
            onClick = {
                val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                saveBackup("quickball-backup-$date$BACKUP_EXTENSION")
            }
        )
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
        BackupActionRow(
            icon = Icons.Outlined.Restore,
            title = stringResource(R.string.restore_title),
            description = stringResource(R.string.restore_description),
            onClick = openBackup
        )
    }

    pendingBackup?.let { json ->
        AlertDialog(
            onDismissRequest = { pendingBackup = null },
            title = { Text(stringResource(R.string.restore_confirm_title)) },
            text = { Text(stringResource(R.string.restore_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingBackup = null
                        restore(json)
                    }
                ) {
                    Text(stringResource(R.string.restore_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBackup = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun BackupActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
