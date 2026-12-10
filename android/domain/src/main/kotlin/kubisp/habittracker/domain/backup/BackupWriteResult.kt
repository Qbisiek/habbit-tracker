package kubisp.habittracker.domain.backup

sealed interface BackupWriteResult {
    /** The whole file was written. */
    data object Written : BackupWriteResult

    /** Nothing or only a part of the file was written (BHV-EXPORT-3). */
    data object Failed : BackupWriteResult
}
