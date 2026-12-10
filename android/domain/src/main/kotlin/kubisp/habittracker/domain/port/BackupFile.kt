package kubisp.habittracker.domain.port

import kubisp.habittracker.domain.backup.BackupContent
import kubisp.habittracker.domain.backup.BackupContentResult
import kubisp.habittracker.domain.backup.BackupFileId
import kubisp.habittracker.domain.backup.BackupHeaderResult
import kubisp.habittracker.domain.backup.BackupWriteResult

/**
 * The export and import file (`docs/DESIGN.md` sections 3 and 7). An import file is read in two steps (Decision 96):
 * [readHeader] first, then, only for a format version that Domain supports, [readContent]. The content is not checked
 * against the rules of the app (BHV-IMPORT-R4); that is Domain's work.
 */
interface BackupFile {
    /** Returns [BackupWriteResult.Written] only when the whole file was written. */
    suspend fun write(file: BackupFileId, content: BackupContent): BackupWriteResult

    /** Reads only the header, so a backup cut off later still has its header. */
    suspend fun readHeader(file: BackupFileId): BackupHeaderResult

    /** Maps the content of any format version the app supports, older ones included (BHV-EXPORT-2). */
    suspend fun readContent(file: BackupFileId): BackupContentResult
}
