package kubisp.habittracker.presentation.backup

import java.time.LocalDate

/** The import from the menu of the Habits screen (`docs/DESIGN.md` section 7, Import; `docs/UX.md` sections 5, 7). */
sealed interface ImportState {
    /** No import: the Habits screen is shown. */
    data object Idle : ImportState

    /** The chosen file is being checked; the Habits screen stays. */
    data object Reading : ImportState

    /** UI-DIALOG-IMPORT-REJECTED on the Habits screen (BHV-IMPORT-R1): no choice is offered. */
    data class Rejected(val reason: ImportRejectionReason) : ImportState

    /**
     * UI-IMPORT-SUMMARY (BHV-IMPORT-R2): the summary of a valid file and the three choices. [exportedOn] is the export
     * date in the time zone of the device; the line about equal names is shown only when [sameNameHabitCount] is above
     * 0. [isReplaceDialogShown]: UI-DIALOG-IMPORT-REPLACE is open. [isImporting]: an import or "Export and replace"
     * runs, so no choice can be made. [message]: the snackbar of a failed attempt; the user stays on the summary.
     */
    data class Summary(
        val exportedOn: LocalDate,
        val habitCount: Int,
        val entryCount: Int,
        val sameNameHabitCount: Int,
        val isReplaceDialogShown: Boolean = false,
        val isImporting: Boolean = false,
        val message: ImportMessage? = null
    ) : ImportState
}

/** The reasons of UI-DIALOG-IMPORT-REJECTED. */
enum class ImportRejectionReason {
    /** "it is not a backup of this app" (BHV-IMPORT-9, 9b). */
    NOT_A_BACKUP,

    /** "it is damaged" (BHV-IMPORT-9a, BHV-IMPORT-R4). */
    DAMAGED,

    /** "it is from a newer version of the app" (BHV-IMPORT-9). */
    NEWER_VERSION
}

/** The snackbars shown on the import summary (`docs/UX.md` section 7). */
enum class ImportMessage {
    /** UI-MSG-IMPORT-NOT-REPLACED: "Export and replace" did not export (BHV-IMPORT-5c, 5d). */
    NOT_REPLACED,

    /** UI-MSG-IMPORT-FAILED (BHV-IMPORT-R3, BHV-IMPORT-20). */
    FAILED,

    /** UI-MSG-IMPORT-FAILED after "Export and replace": the backup was saved (BHV-IMPORT-5e). */
    FAILED_BACKUP_SAVED
}
