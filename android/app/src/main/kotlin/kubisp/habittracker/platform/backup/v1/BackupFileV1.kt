package kubisp.habittracker.platform.backup.v1

import kotlinx.serialization.Serializable

/**
 * Format version 1 of the backup file (`docs/DESIGN.md` section 7, Decision 30). [app] and [formatVersion] come first:
 * they are the header that is read before the rest. A later version gets its own model; this one stays to read old
 * files (BHV-EXPORT-2). Times are ISO-8601 text, identities UUID text, exact decimals plain text with their places.
 */
@Serializable
internal data class BackupFileV1(
    val app: String,
    val formatVersion: Int,
    val exportedAt: String,
    val habits: List<FileHabit>,
    val goals: List<FileGoal>,
    val entries: List<FileEntry>,
    val runningTimers: List<FileRunningTimer>
) {
    companion object {
        /** Selects this model for reading; the version written is Domain's current one (Decision 49). */
        const val FORMAT_VERSION = 1
    }
}
