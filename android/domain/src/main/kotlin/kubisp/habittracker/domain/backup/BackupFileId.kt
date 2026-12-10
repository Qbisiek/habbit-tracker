package kubisp.habittracker.domain.backup

/**
 * The file chosen in a system dialog for an export or an import: an opaque identifier created by the GUI and
 * understood only by Platform services (Decision 60).
 */
@JvmInline
value class BackupFileId(val value: String)
