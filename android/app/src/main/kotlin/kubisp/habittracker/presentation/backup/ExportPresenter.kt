package kubisp.habittracker.presentation.backup

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kubisp.habittracker.domain.backup.BackupFileId
import kubisp.habittracker.domain.backup.BackupOperations
import kubisp.habittracker.domain.backup.ExportResult
import kubisp.habittracker.domain.port.Clock

/**
 * The export of the Habits screen (BHV-EXPORT-R1, `docs/UX.md` section 7): the GUI opens the system save dialog with
 * [defaultFileName] and passes the chosen file. Its snackbars stay on the Habits screen (`docs/DESIGN.md` section 6).
 * [scope] is the scope of its holder.
 */
class ExportPresenter(
    private val backupOperations: BackupOperations,
    private val clock: Clock,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(ExportState())

    val state: StateFlow<ExportState> = mutableState.asStateFlow()

    fun defaultFileName(): String = suggestedExportFileName(clock)

    fun onAction(action: ExportAction) {
        when (action) {
            is ExportAction.ExportTo -> export(BackupFileId(action.fileId), action.fileName)
            is ExportAction.MessageShown -> mutableState.update { it.withoutMessage(action.message) }
        }
    }

    private fun export(file: BackupFileId, fileName: String) {
        if (mutableState.value.isExporting) return
        mutableState.update { it.copy(isExporting = true) }
        scope.launch {
            // The user may leave the screen while the file is written; the export is finished all the same.
            val result = withContext(NonCancellable) { backupOperations.export(file) }
            mutableState.value = ExportState(isExporting = false, message = messageOf(result, fileName))
        }
    }
}

private fun ExportState.withoutMessage(shown: ExportMessage): ExportState =
    if (message == shown) copy(message = null) else this

private fun messageOf(result: ExportResult, fileName: String): ExportMessage = when (result) {
    ExportResult.Exported -> ExportMessage.Done(fileName)
    ExportResult.Failed -> ExportMessage.Failed
}
