package kubisp.habittracker.domain.fake

import kotlinx.coroutines.Deferred
import kubisp.habittracker.domain.backup.BackupContent
import kubisp.habittracker.domain.backup.BackupContentResult
import kubisp.habittracker.domain.backup.BackupFileId
import kubisp.habittracker.domain.backup.BackupHeaderResult
import kubisp.habittracker.domain.backup.BackupWriteResult
import kubisp.habittracker.domain.backup.CURRENT_FORMAT_VERSION
import kubisp.habittracker.domain.port.BackupFile

/**
 * Backup files kept in memory. Like the JSON adapter, it reads the header of a backup also when the content is
 * damaged, maps the content only of a format version the app supports, and treats a file it cannot open as damaged.
 */
class FakeBackupFile : BackupFile {
    private val files = mutableMapOf<BackupFileId, StoredFile>()

    /** A write fails and leaves the file as it was. */
    var failsWriting = false

    /** When set, a write waits for it before it stores the file, so a test can act while the export is written. */
    var writesWaitFor: Deferred<Unit>? = null

    fun putBackup(file: BackupFileId, content: BackupContent, formatVersion: Int = CURRENT_FORMAT_VERSION) {
        files[file] = StoredFile.Backup(formatVersion, content)
    }

    /** BHV-IMPORT-9a: the header is complete, the content is not. */
    fun putBackupCutOffAfterHeader(file: BackupFileId, formatVersion: Int = CURRENT_FORMAT_VERSION) {
        files[file] = StoredFile.Backup(formatVersion, content = null)
    }

    /** BHV-IMPORT-9a: the file ends within its header. */
    fun putBackupCutOffInHeader(file: BackupFileId) {
        files[file] = StoredFile.CutOffInHeader
    }

    /** BHV-IMPORT-9b: e.g. a photo or another JSON file. */
    fun putNotABackup(file: BackupFileId) {
        files[file] = StoredFile.NotABackup
    }

    /** The content of [file] if it is a complete backup. */
    fun backupContentOf(file: BackupFileId): BackupContent? = (files[file] as? StoredFile.Backup)?.content

    override suspend fun write(file: BackupFileId, content: BackupContent): BackupWriteResult {
        writesWaitFor?.await()
        if (failsWriting) return BackupWriteResult.Failed
        files[file] = StoredFile.Backup(CURRENT_FORMAT_VERSION, content)
        return BackupWriteResult.Written
    }

    override suspend fun readHeader(file: BackupFileId): BackupHeaderResult = when (val stored = files[file]) {
        is StoredFile.Backup -> BackupHeaderResult.Header(stored.formatVersion)
        StoredFile.NotABackup -> BackupHeaderResult.NotABackup
        StoredFile.CutOffInHeader, null -> BackupHeaderResult.Damaged
    }

    override suspend fun readContent(file: BackupFileId): BackupContentResult {
        val stored = files[file] as? StoredFile.Backup
        val content = stored?.content?.takeIf { stored.formatVersion in 1..CURRENT_FORMAT_VERSION }
        return content?.let(BackupContentResult::Content) ?: BackupContentResult.Damaged
    }

    private sealed interface StoredFile {
        data class Backup(val formatVersion: Int, val content: BackupContent?) : StoredFile

        data object CutOffInHeader : StoredFile

        data object NotABackup : StoredFile
    }
}
