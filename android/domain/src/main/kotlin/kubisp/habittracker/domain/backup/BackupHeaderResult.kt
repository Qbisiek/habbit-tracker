package kubisp.habittracker.domain.backup

/** The first step of reading an import file (Decision 96): its header, before the content is mapped. */
sealed interface BackupHeaderResult {
    /** A backup of this app; Domain decides whether [formatVersion] is supported (Decision 49). */
    data class Header(val formatVersion: Int) : BackupHeaderResult

    /** No header with the marker of this app, e.g. a photo or another JSON file (BHV-IMPORT-9b). */
    data object NotABackup : BackupHeaderResult

    /** A backup of this app cut off or broken within its header (BHV-IMPORT-9a), or a file that could not be read. */
    data object Damaged : BackupHeaderResult
}
