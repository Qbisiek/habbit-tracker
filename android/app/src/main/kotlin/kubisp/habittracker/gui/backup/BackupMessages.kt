package kubisp.habittracker.gui.backup

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import kubisp.habittracker.R
import kubisp.habittracker.presentation.backup.ExportMessage
import kubisp.habittracker.presentation.backup.ImportMessage

/** Shows the snackbar of an export on the Habits screen (`docs/UX.md` section 7) until it was shown. */
@Composable
fun ExportMessageEffect(message: ExportMessage?, hostState: SnackbarHostState, onShown: (ExportMessage) -> Unit) {
    val text = message?.let { exportMessageText(it) }
    MessageEffect(message, text, hostState, onShown)
}

/** Shows the snackbar of a failed import on the import summary (`docs/UX.md` section 7) until it was shown. */
@Composable
fun ImportMessageEffect(message: ImportMessage?, hostState: SnackbarHostState, onShown: (ImportMessage) -> Unit) {
    val text = message?.let { stringResource(importMessageText(it)) }
    MessageEffect(message, text, hostState, onShown)
}

// Leaving the screen while the snackbar is shown cancels it; it is shown again when the screen returns.
@Composable
private fun <T : Any> MessageEffect(message: T?, text: String?, hostState: SnackbarHostState, onShown: (T) -> Unit) {
    val currentOnShown by rememberUpdatedState(onShown)
    LaunchedEffect(message, hostState) {
        if (message == null || text == null) return@LaunchedEffect
        hostState.showSnackbar(text)
        currentOnShown(message)
    }
}

@Composable
private fun exportMessageText(message: ExportMessage): String = when (message) {
    is ExportMessage.Done -> stringResource(R.string.ui_msg_export_done, message.fileName)
    ExportMessage.Failed -> stringResource(R.string.ui_msg_export_failed)
}

private fun importMessageText(message: ImportMessage): Int = when (message) {
    ImportMessage.NOT_REPLACED -> R.string.ui_msg_import_not_replaced
    ImportMessage.FAILED -> R.string.ui_msg_import_failed
    ImportMessage.FAILED_BACKUP_SAVED -> R.string.ui_msg_import_failed_backup_saved
}
