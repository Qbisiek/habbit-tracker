package kubisp.habittracker.platform.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kubisp.habittracker.domain.backup.BackupFileId

/** Files kept as bytes; a test can make opening, writing or closing a file fail as on a full or removed storage. */
class InMemoryBackupFiles : BackupFileStreams {
    private val files = mutableMapOf<BackupFileId, ByteArray>()

    var failsToOpen = false

    /** Writing fails once this many bytes of a file were written. */
    var failsToWriteAfterBytes: Int? = null

    var failsToClose = false

    operator fun get(file: BackupFileId): ByteArray? = files[file]

    operator fun set(file: BackupFileId, bytes: ByteArray) {
        files[file] = bytes
    }

    override fun openForReading(file: BackupFileId): InputStream {
        if (failsToOpen) throw IOException("The file cannot be opened")
        return ByteArrayInputStream(files[file] ?: throw FileNotFoundException(file.value))
    }

    override fun openForWriting(file: BackupFileId): OutputStream {
        if (failsToOpen) throw IOException("The file cannot be opened")
        files[file] = ByteArray(0)
        return FileOutputStream(file)
    }

    private inner class FileOutputStream(private val file: BackupFileId) : OutputStream() {
        private val written = ByteArrayOutputStream()

        override fun write(byte: Int) {
            if (written.size() == failsToWriteAfterBytes) throw IOException("No space left")
            written.write(byte)
            files[file] = written.toByteArray()
        }

        override fun close() {
            if (failsToClose) throw IOException("The file cannot be closed")
        }
    }
}
