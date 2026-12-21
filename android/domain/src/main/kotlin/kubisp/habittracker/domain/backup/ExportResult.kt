package kubisp.habittracker.domain.backup

sealed interface ExportResult {
    /** The whole file was written (UI-MSG-EXPORT-DONE). */
    data object Exported : ExportResult

    /** BHV-EXPORT-3: the data are unchanged (UI-MSG-EXPORT-FAILED). */
    data object Failed : ExportResult
}
