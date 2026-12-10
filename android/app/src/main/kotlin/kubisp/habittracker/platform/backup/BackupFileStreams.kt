package kubisp.habittracker.platform.backup

import java.io.InputStream
import java.io.OutputStream
import kubisp.habittracker.domain.backup.BackupFileId

/** Opens the file behind an opaque identifier (Decision 60). Every failure to open it is an `IOException`. */
interface BackupFileStreams {
    fun openForReading(file: BackupFileId): InputStream

    /** Opens the file for writing from its start; what it contained before is discarded. */
    fun openForWriting(file: BackupFileId): OutputStream
}
