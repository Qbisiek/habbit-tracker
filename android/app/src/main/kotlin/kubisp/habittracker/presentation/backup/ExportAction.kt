package kubisp.habittracker.presentation.backup

sealed interface ExportAction {
    /**
     * The user chose [fileId] in the system save dialog; [fileName] is the name of the file as the dialog created it.
     * A cancelled dialog sends no action: nothing is exported.
     */
    data class ExportTo(val fileId: String, val fileName: String) : ExportAction

    /** The snackbar of [message] has been shown. */
    data class MessageShown(val message: ExportMessage) : ExportAction
}
