package kubisp.habittracker.presentation.backup

/**
 * The export from the menu of the Habits screen (UI-HABITS-MENU). [isExporting]: a file is being written, so a second
 * export is not started. [message]: the snackbar of the result, shown on the Habits screen until it was shown.
 */
data class ExportState(val isExporting: Boolean = false, val message: ExportMessage? = null)

/** The snackbars of an export (`docs/UX.md` section 7). */
sealed interface ExportMessage {
    /** UI-MSG-EXPORT-DONE: "Exported to <file name>". */
    data class Done(val fileName: String) : ExportMessage

    /** UI-MSG-EXPORT-FAILED (BHV-EXPORT-3). */
    data object Failed : ExportMessage
}
