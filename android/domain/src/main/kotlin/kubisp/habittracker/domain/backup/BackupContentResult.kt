package kubisp.habittracker.domain.backup

/** The second step of reading an import file (Decision 96): its content, mapped but not yet checked by Domain. */
sealed interface BackupContentResult {
    data class Content(val content: BackupContent) : BackupContentResult

    /** The content cannot be read or mapped, e.g. a file cut off after its header (BHV-IMPORT-9a). */
    data object Damaged : BackupContentResult
}
