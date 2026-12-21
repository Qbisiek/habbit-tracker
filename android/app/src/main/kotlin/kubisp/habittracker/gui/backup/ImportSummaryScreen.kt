package kubisp.habittracker.gui.backup

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate
import kubisp.habittracker.R
import kubisp.habittracker.gui.format.dateText
import kubisp.habittracker.presentation.backup.ImportAction
import kubisp.habittracker.presentation.backup.ImportState

/** The import summary; back is "Cancel" (BHV-IMPORT-10), ignored by Presentation while an import runs. */
@Composable
fun ImportSummaryScreen(state: ImportState.Summary, onAction: (ImportAction) -> Unit, onExportAndReplace: () -> Unit) {
    val hostState = remember { SnackbarHostState() }
    BackHandler { onAction(ImportAction.Cancel) }
    ImportMessageEffect(state.message, hostState) { onAction(ImportAction.MessageShown(it)) }
    ImportSummaryContent(state, hostState, onAction, onExportAndReplace)
}

/**
 * UI-IMPORT-SUMMARY (BHV-IMPORT-R2, `docs/UX.md` section 5): the export date, the numbers of habits and entries, the
 * line about equal names when there are any, and three equal buttons, none highlighted. "Replace all" opens
 * UI-DIALOG-IMPORT-REPLACE.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportSummaryContent(
    state: ImportState.Summary,
    snackbarHostState: SnackbarHostState,
    onAction: (ImportAction) -> Unit,
    onExportAndReplace: () -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.ui_import_summary_title)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryLines(state)
            Spacer(Modifier.height(8.dp))
            ChoiceButton(R.string.ui_import_summary_replace_all, state) { onAction(ImportAction.ReplaceAll) }
            ChoiceButton(R.string.ui_import_summary_add_to_existing, state) { onAction(ImportAction.AddToExisting) }
            ChoiceButton(R.string.ui_import_summary_cancel, state) { onAction(ImportAction.Cancel) }
        }
    }
    if (state.isReplaceDialogShown) ImportReplaceDialog(onAction, onExportAndReplace)
}

@Composable
private fun SummaryLines(state: ImportState.Summary) {
    val locale = LocalConfiguration.current.locales[0]
    val style = MaterialTheme.typography.bodyLarge
    Text(stringResource(R.string.ui_import_summary_exported_on, dateText(state.exportedOn, locale)), style = style)
    Text(stringResource(R.string.ui_import_summary_habits, state.habitCount), style = style)
    Text(stringResource(R.string.ui_import_summary_entries, state.entryCount), style = style)
    if (state.sameNameHabitCount > 0) {
        val count = state.sameNameHabitCount
        Text(pluralStringResource(R.plurals.ui_import_summary_same_name, count, count), style = style)
    }
}

@Composable
private fun ChoiceButton(@StringRes text: Int, state: ImportState.Summary, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = !state.isImporting, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(text))
    }
}

/**
 * UI-DIALOG-IMPORT-REPLACE: "Cancel" returns to the summary. The three buttons are stacked in the order of
 * `docs/UX.md` section 7: side by side they do not fit in one row, and a wrapped row put "Cancel" alone on a second
 * line, before the others in reading order. It stays until a button is tapped (`docs/UX.md` section 7), so a tap
 * outside does not close it; system back counts as "Cancel".
 */
@Composable
private fun ImportReplaceDialog(onAction: (ImportAction) -> Unit, onExportAndReplace: () -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(ImportAction.ReplaceCancelled) },
        properties = DialogProperties(dismissOnClickOutside = false),
        text = { Text(stringResource(R.string.ui_dialog_import_replace)) },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = onExportAndReplace) {
                    Text(stringResource(R.string.ui_dialog_import_replace_export_and_replace))
                }
                TextButton(onClick = { onAction(ImportAction.Replace) }) {
                    Text(stringResource(R.string.ui_dialog_import_replace_replace))
                }
                TextButton(onClick = { onAction(ImportAction.ReplaceCancelled) }) {
                    Text(stringResource(R.string.ui_dialog_import_replace_cancel))
                }
            }
        }
    )
}

private val previewSummary = ImportState.Summary(
    exportedOn = LocalDate.of(2026, 11, 10),
    habitCount = 3,
    entryCount = 128,
    sameNameHabitCount = 2
)

@Preview
@Composable
private fun ImportSummaryContentPreview() {
    MaterialTheme {
        ImportSummaryContent(previewSummary, SnackbarHostState(), onAction = {}, onExportAndReplace = {})
    }
}

@Preview
@Composable
private fun ImportReplaceDialogPreview() {
    MaterialTheme {
        ImportSummaryContent(
            previewSummary.copy(isReplaceDialogShown = true),
            SnackbarHostState(),
            onAction = {},
            onExportAndReplace = {}
        )
    }
}
