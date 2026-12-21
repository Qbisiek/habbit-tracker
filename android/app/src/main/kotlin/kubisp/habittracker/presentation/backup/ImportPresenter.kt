package kubisp.habittracker.presentation.backup

import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kubisp.habittracker.domain.backup.BackupFileId
import kubisp.habittracker.domain.backup.BackupOperations
import kubisp.habittracker.domain.backup.ExportAndReplaceResult
import kubisp.habittracker.domain.backup.ImportCandidate
import kubisp.habittracker.domain.backup.ImportFileResult
import kubisp.habittracker.domain.backup.ImportRejection
import kubisp.habittracker.domain.backup.ImportResult
import kubisp.habittracker.domain.backup.ImportSummary
import kubisp.habittracker.domain.port.Clock
import kubisp.habittracker.presentation.shell.ShellMessage
import kubisp.habittracker.presentation.shell.ShellMessages

/**
 * The import from the Habits screen and the import summary (`docs/DESIGN.md` section 7, Import and "Export and
 * replace"; `docs/UX.md` sections 5 and 7). It keeps the import candidate of a valid file until the user chooses
 * (BHV-IMPORT-R2). After a successful import the summary is closed and UI-MSG-IMPORT-DONE is handed to the App shell
 * through [shellMessages], with the numbers of the summary; a failed attempt keeps the summary with its message.
 * [scope] is the scope of its holder.
 */
class ImportPresenter(
    private val backupOperations: BackupOperations,
    private val clock: Clock,
    private val shellMessages: ShellMessages,
    private val scope: CoroutineScope
) {
    private var step: ImportStep = ImportStep.Idle
    private val mutableState = MutableStateFlow(stateOf(step))

    val state: StateFlow<ImportState> = mutableState.asStateFlow()

    /** The name the save dialog of "Export and replace" suggests, as for a plain export. */
    fun defaultExportFileName(): String = suggestedExportFileName(clock)

    fun onAction(action: ImportAction) {
        when (action) {
            is ImportAction.FileChosen -> readFile(BackupFileId(action.fileId))
            ImportAction.RejectionConfirmed -> closeRejection()
            ImportAction.ReplaceAll -> changeChoice { copy(isReplaceDialogShown = true) }
            ImportAction.ReplaceCancelled -> changeChoice { copy(isReplaceDialogShown = false) }
            ImportAction.ExportAndReplaceCancelled -> changeChoice { notReplacedAfterCancelledExport() }
            ImportAction.Replace -> import { backupOperations.importReplacingAll(it).toOutcome() }
            is ImportAction.ExportAndReplaceTo -> import { exportAndReplace(BackupFileId(action.fileId), it) }
            ImportAction.AddToExisting -> import { backupOperations.importAddingToExisting(it).toOutcome() }
            ImportAction.Cancel -> cancel()
            is ImportAction.MessageShown -> clearMessage(action.message)
        }
    }

    // A failure of the storage while Domain reads the existing habits for the summary is not caught: it is not a
    // reason of UI-DIALOG-IMPORT-REJECTED, and it fails like every other read of a screen (T3.5, BackupOperations).
    private fun readFile(file: BackupFileId) {
        if (step != ImportStep.Idle) return
        moveTo(ImportStep.Reading)
        scope.launch { moveTo(stepAfterReading(backupOperations.readImportFile(file))) }
    }

    private fun closeRejection() {
        if (step is ImportStep.Rejected) moveTo(ImportStep.Idle)
    }

    // BHV-IMPORT-10: nothing changes.
    private fun cancel() {
        if (choosing() != null) moveTo(ImportStep.Idle)
    }

    private fun changeChoice(change: ImportStep.Choosing.() -> ImportStep.Choosing) {
        val choosing = choosing() ?: return
        moveTo(choosing.change())
    }

    private fun import(run: suspend (ImportCandidate) -> ImportOutcome) {
        val importing = choosing()?.copy(isReplaceDialogShown = false, isImporting = true, message = null) ?: return
        moveTo(importing)
        scope.launch {
            // The user may leave the screen while the data are written; the import is finished all the same, and
            // UI-MSG-IMPORT-DONE still reaches the App shell.
            withContext(NonCancellable) { finish(importing, run(importing.candidate)) }
        }
    }

    private suspend fun exportAndReplace(file: BackupFileId, candidate: ImportCandidate): ImportOutcome =
        when (backupOperations.exportAndReplace(file, candidate)) {
            ExportAndReplaceResult.Replaced -> ImportOutcome.Imported
            ExportAndReplaceResult.NotExported -> ImportOutcome.NotImported(ImportMessage.NOT_REPLACED)
            ExportAndReplaceResult.ImportFailed -> ImportOutcome.NotImported(ImportMessage.FAILED_BACKUP_SAVED)
        }

    // `docs/UX.md` section 7: after a successful import the user is on the Habits screen and only
    // UI-MSG-IMPORT-DONE is shown; after a failure the user stays on the summary and can try again or cancel.
    private fun finish(importing: ImportStep.Choosing, outcome: ImportOutcome) {
        when (outcome) {
            ImportOutcome.Imported -> {
                moveTo(ImportStep.Idle)
                shellMessages.show(ShellMessage.ImportDone(importing.summary.habitCount, importing.summary.entryCount))
            }

            is ImportOutcome.NotImported -> moveTo(importing.copy(isImporting = false, message = outcome.message))
        }
    }

    private fun clearMessage(shown: ImportMessage) {
        val choosing = step as? ImportStep.Choosing ?: return
        if (choosing.message == shown) moveTo(choosing.copy(message = null))
    }

    // The choices of the summary are taken only while no import runs.
    private fun choosing(): ImportStep.Choosing? = (step as? ImportStep.Choosing)?.takeUnless { it.isImporting }

    private fun stepAfterReading(result: ImportFileResult): ImportStep = when (result) {
        is ImportFileResult.Valid -> ImportStep.Choosing(
            summary = result.summary,
            exportedOn = result.summary.exportedAt.atZone(clock.timeZone()).toLocalDate(),
            candidate = result.candidate
        )

        is ImportFileResult.Rejected -> ImportStep.Rejected(result.reason.toRejectionReason())
    }

    private fun moveTo(next: ImportStep) {
        step = next
        mutableState.value = stateOf(next)
    }
}

/** Where the import is; [Choosing] holds the candidate, a Domain object that the state does not expose. */
private sealed interface ImportStep {
    data object Idle : ImportStep

    data object Reading : ImportStep

    data class Rejected(val reason: ImportRejectionReason) : ImportStep

    data class Choosing(
        val summary: ImportSummary,
        val exportedOn: LocalDate,
        val candidate: ImportCandidate,
        val isReplaceDialogShown: Boolean = false,
        val isImporting: Boolean = false,
        val message: ImportMessage? = null
    ) : ImportStep
}

private sealed interface ImportOutcome {
    data object Imported : ImportOutcome

    data class NotImported(val message: ImportMessage) : ImportOutcome
}

// BHV-IMPORT-5c: a cancelled save dialog of "Export and replace" replaces nothing.
private fun ImportStep.Choosing.notReplacedAfterCancelledExport(): ImportStep.Choosing =
    copy(isReplaceDialogShown = false, message = ImportMessage.NOT_REPLACED)

private fun ImportResult.toOutcome(): ImportOutcome = when (this) {
    ImportResult.Imported -> ImportOutcome.Imported
    ImportResult.Failed -> ImportOutcome.NotImported(ImportMessage.FAILED)
}

private fun ImportRejection.toRejectionReason(): ImportRejectionReason = when (this) {
    ImportRejection.NOT_A_BACKUP -> ImportRejectionReason.NOT_A_BACKUP
    ImportRejection.DAMAGED -> ImportRejectionReason.DAMAGED
    ImportRejection.NEWER_VERSION -> ImportRejectionReason.NEWER_VERSION
}

private fun stateOf(step: ImportStep): ImportState = when (step) {
    ImportStep.Idle -> ImportState.Idle

    ImportStep.Reading -> ImportState.Reading

    is ImportStep.Rejected -> ImportState.Rejected(step.reason)

    is ImportStep.Choosing -> ImportState.Summary(
        exportedOn = step.exportedOn,
        habitCount = step.summary.habitCount,
        entryCount = step.summary.entryCount,
        sameNameHabitCount = step.summary.sameNameHabitCount,
        isReplaceDialogShown = step.isReplaceDialogShown,
        isImporting = step.isImporting,
        message = step.message
    )
}
