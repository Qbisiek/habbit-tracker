package kubisp.habittracker.gui.backup

import androidx.annotation.StringRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.DialogProperties
import kubisp.habittracker.R
import kubisp.habittracker.presentation.backup.ImportRejectionReason

/**
 * UI-DIALOG-IMPORT-REJECTED (BHV-IMPORT-R1): a message the user must not miss, with one button. It stays until a
 * button is tapped (`docs/UX.md` section 7), so a tap outside does not close it; system back counts as OK.
 */
@Composable
fun ImportRejectedDialog(reason: ImportRejectionReason, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onConfirm,
        properties = DialogProperties(dismissOnClickOutside = false),
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.ui_dialog_import_rejected_ok)) }
        },
        text = { Text(stringResource(R.string.ui_dialog_import_rejected, stringResource(reasonText(reason)))) }
    )
}

@StringRes
private fun reasonText(reason: ImportRejectionReason): Int = when (reason) {
    ImportRejectionReason.NOT_A_BACKUP -> R.string.ui_dialog_import_rejected_not_a_backup
    ImportRejectionReason.DAMAGED -> R.string.ui_dialog_import_rejected_damaged
    ImportRejectionReason.NEWER_VERSION -> R.string.ui_dialog_import_rejected_newer_version
}

@Preview
@Composable
private fun ImportRejectedDialogPreview() {
    MaterialTheme {
        ImportRejectedDialog(ImportRejectionReason.NOT_A_BACKUP, onConfirm = {})
    }
}
