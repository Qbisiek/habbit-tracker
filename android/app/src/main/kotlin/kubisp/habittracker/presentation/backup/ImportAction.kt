package kubisp.habittracker.presentation.backup

sealed interface ImportAction {
    /** The user chose [fileId] in the system open dialog; a cancelled dialog sends no action. */
    data class FileChosen(val fileId: String) : ImportAction

    /** OK in UI-DIALOG-IMPORT-REJECTED. */
    data object RejectionConfirmed : ImportAction

    /** "Replace all" on the summary: opens UI-DIALOG-IMPORT-REPLACE. */
    data object ReplaceAll : ImportAction

    /** "Replace" in UI-DIALOG-IMPORT-REPLACE. */
    data object Replace : ImportAction

    /** "Export and replace" in UI-DIALOG-IMPORT-REPLACE, after the user chose [fileId] in the system save dialog. */
    data class ExportAndReplaceTo(val fileId: String) : ImportAction

    /** "Export and replace", but the user cancelled the system save dialog (BHV-IMPORT-5c). */
    data object ExportAndReplaceCancelled : ImportAction

    /** "Cancel" in UI-DIALOG-IMPORT-REPLACE: back to the summary. */
    data object ReplaceCancelled : ImportAction

    /** "Add to existing" on the summary. */
    data object AddToExisting : ImportAction

    /** "Cancel" on the summary (BHV-IMPORT-10). */
    data object Cancel : ImportAction

    /** The snackbar of [message] has been shown. */
    data class MessageShown(val message: ImportMessage) : ImportAction
}
