package kubisp.habittracker.domain.backup

sealed interface ImportResult {
    /** UI-MSG-IMPORT-DONE. */
    data object Imported : ImportResult

    /** BHV-IMPORT-R3, BHV-IMPORT-20: writing failed and the data are unchanged (UI-MSG-IMPORT-FAILED). */
    data object Failed : ImportResult
}
