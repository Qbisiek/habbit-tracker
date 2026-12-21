package kubisp.habittracker.domain.backup

/** "Export and replace" (Decision 88): the export first, the *Replace all* import only after it was written. */
sealed interface ExportAndReplaceResult {
    /** BHV-IMPORT-5b: the backup was written, then the data were replaced (UI-MSG-IMPORT-DONE). */
    data object Replaced : ExportAndReplaceResult

    /** BHV-IMPORT-5d: the export failed, so nothing was replaced (UI-MSG-IMPORT-NOT-REPLACED). */
    data object NotExported : ExportAndReplaceResult

    /**
     * BHV-IMPORT-5e: the backup was written, but writing the imported data failed; the data are unchanged and the
     * backup stays (UI-MSG-IMPORT-FAILED).
     */
    data object ImportFailed : ExportAndReplaceResult
}
