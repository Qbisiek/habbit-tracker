package kubisp.habittracker.gui.backup

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kubisp.habittracker.presentation.backup.ExportAction
import kubisp.habittracker.presentation.backup.ExportPresenter
import kubisp.habittracker.presentation.backup.ImportAction
import kubisp.habittracker.presentation.backup.ImportPresenter

// The system save and open dialogs run in the GUI; their results reach Domain through Presentation as the string of
// the document's content URI (`docs/DESIGN.md` section 6, Decision 60).

private const val BACKUP_MIME_TYPE = "application/json"

// Any file can be picked: a photo is rejected as "not a backup of this app" (BHV-IMPORT-9b), and some providers do
// not label a JSON file as JSON.
private val IMPORT_MIME_TYPES = arrayOf("*/*")

/** Opens the save dialog of an export (`docs/UX.md` section 7) and passes the chosen file to [presenter]. */
@Composable
fun rememberExportDialog(presenter: ExportPresenter): () -> Unit {
    val context = LocalContext.current
    // Kept over a recreation while the system dialog is open.
    var suggestedName by rememberSaveable { mutableStateOf("") }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val fileName = displayNameOf(context, uri) ?: suggestedName
        presenter.onAction(ExportAction.ExportTo(uri.toString(), fileName))
    }
    return {
        suggestedName = presenter.defaultFileName()
        launcher.launch(suggestedName)
    }
}

/** Opens the open dialog of an import and passes the chosen file to [presenter]. */
@Composable
fun rememberImportDialog(presenter: ImportPresenter): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) presenter.onAction(ImportAction.FileChosen(uri.toString()))
    }
    return { launcher.launch(IMPORT_MIME_TYPES) }
}

/**
 * Opens the save dialog of "Export and replace" (`docs/DESIGN.md` section 7) and passes the chosen file, or the
 * cancelled dialog (BHV-IMPORT-5c), to [presenter].
 */
@Composable
fun rememberExportAndReplaceDialog(presenter: ImportPresenter): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)) { uri ->
        val action = when (uri) {
            null -> ImportAction.ExportAndReplaceCancelled
            else -> ImportAction.ExportAndReplaceTo(uri.toString())
        }
        presenter.onAction(action)
    }
    return { launcher.launch(presenter.defaultExportFileName()) }
}

// The name of the file as the provider created it: the user may change the suggested name, and a provider may add a
// suffix to a name that exists. The name is only for the message, so a provider that fails the query (e.g. with a
// SecurityException) gives no name, and the suggested one is shown.
private fun displayNameOf(context: Context, uri: Uri): String? = try {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
} catch (e: RuntimeException) {
    null
}
