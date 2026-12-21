package kubisp.habittracker.domain.backup

/** The result of reading an import file (`docs/DESIGN.md` section 7, steps 1 to 3). */
sealed interface ImportFileResult {
    /** BHV-IMPORT-R2: the summary to show and the content to import once the user chooses a mode. */
    data class Valid(val summary: ImportSummary, val candidate: ImportCandidate) : ImportFileResult

    /** BHV-IMPORT-R1: no choice is offered and the data are unchanged. */
    data class Rejected(val reason: ImportRejection) : ImportFileResult
}
