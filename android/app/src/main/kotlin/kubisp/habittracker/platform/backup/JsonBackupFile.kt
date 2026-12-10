package kubisp.habittracker.platform.backup

import java.io.IOException
import java.io.StringReader
import java.time.DateTimeException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kubisp.habittracker.domain.backup.BackupContent
import kubisp.habittracker.domain.backup.BackupContentResult
import kubisp.habittracker.domain.backup.BackupFileId
import kubisp.habittracker.domain.backup.BackupHeaderResult
import kubisp.habittracker.domain.backup.BackupWriteResult
import kubisp.habittracker.domain.port.BackupFile
import kubisp.habittracker.platform.backup.v1.BackupFileV1
import kubisp.habittracker.platform.backup.v1.toDomain
import kubisp.habittracker.platform.backup.v1.toFile

/**
 * The Backup file port as a JSON file (`docs/DESIGN.md` section 7, Decisions 30 and 36): the file model of each format
 * version is mapped to and from the domain entities here. A file that cannot be read counts as damaged: the import
 * dialog has no other reason for it (`docs/UX.md`, UI-DIALOG-IMPORT-REJECTED).
 */
class JsonBackupFile(private val streams: BackupFileStreams, private val ioDispatcher: CoroutineDispatcher) :
    BackupFile {
    private val json = Json

    override suspend fun write(file: BackupFileId, content: BackupContent): BackupWriteResult =
        withContext(ioDispatcher) {
            val bytes = json.encodeToString(BackupFileV1.serializer(), content.toFile()).encodeToByteArray()
            try {
                // Closing is part of the write: a provider may report a failed write only when the file is closed.
                streams.openForWriting(file).use { it.write(bytes) }
                BackupWriteResult.Written
            } catch (e: IOException) {
                BackupWriteResult.Failed
            }
        }

    override suspend fun readHeader(file: BackupFileId): BackupHeaderResult = withContext(ioDispatcher) {
        try {
            when (val header = streams.openForReading(file).bufferedReader().use(::readFileHeader)) {
                is FileHeader.Found -> BackupHeaderResult.Header(header.formatVersion)
                FileHeader.Broken -> BackupHeaderResult.Damaged
                FileHeader.Missing -> BackupHeaderResult.NotABackup
            }
        } catch (e: IOException) {
            BackupHeaderResult.Damaged
        }
    }

    override suspend fun readContent(file: BackupFileId): BackupContentResult = withContext(ioDispatcher) {
        try {
            val text = streams.openForReading(file).bufferedReader().use { it.readText() }
            contentOf(text)?.let(BackupContentResult::Content) ?: BackupContentResult.Damaged
        } catch (e: IOException) {
            BackupContentResult.Damaged
        }
    }

    private fun contentOf(text: String): BackupContent? = when (formatVersionOf(text)) {
        BackupFileV1.FORMAT_VERSION -> decodeOrNull {
            json.decodeFromString(BackupFileV1.serializer(), text).toDomain()
        }

        else -> null
    }

    private fun formatVersionOf(text: String): Int? =
        (readFileHeader(StringReader(text)) as? FileHeader.Found)?.formatVersion

    // The failures of untrusted text: SerializationException is an IllegalArgumentException (its API docs), as are the
    // refusals of the domain entities (e.g. a start with a fraction of a second, BHV-TIMER-R2) and of UUID and
    // BigDecimal parsing; java.time parsing throws DateTimeException; an exponent out of range in a decimal throws
    // ArithmeticException.
    private fun decodeOrNull(decode: () -> BackupContent): BackupContent? = try {
        decode()
    } catch (e: IllegalArgumentException) {
        null
    } catch (e: DateTimeException) {
        null
    } catch (e: ArithmeticException) {
        null
    }
}
