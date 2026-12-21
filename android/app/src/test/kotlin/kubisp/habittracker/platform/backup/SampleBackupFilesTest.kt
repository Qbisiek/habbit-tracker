package kubisp.habittracker.platform.backup

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kubisp.habittracker.domain.backup.BackupFileId
import kubisp.habittracker.domain.backup.CURRENT_FORMAT_VERSION
import kubisp.habittracker.domain.backup.DataSnapshot
import kubisp.habittracker.domain.backup.ImportFileResult
import kubisp.habittracker.domain.backup.ImportRejection
import kubisp.habittracker.domain.backup.ImportResult
import kubisp.habittracker.domain.fake.aHabit
import kubisp.habittracker.domain.fake.aNumericEntry
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The sample backup files kept in `src/test/resources/backup/`. A sample file of a format version is never changed once
 * the version is released: a later app must still import it (BHV-EXPORT-2). A new format version adds its own sample.
 * While there is one version, [sampleData] is both what the v1 sample reads as and what the current version writes;
 * a second version separates the two.
 */
class SampleBackupFilesTest {
    private val file = BackupFileId("content://documents/backup.json")

    @Test
    fun `BHV-EXPORT-2 the sample file of format version 1 is imported with the data as in the file`() = runTest {
        val app = BackupTestApp(this)
        app.files[file] = resource(sampleFileOf(formatVersion = 1))

        val result = app.importReplacingAll(file)

        assertEquals(ImportResult.Imported, result)
        assertEquals(sampleData(), app.storedData())
    }

    @Test
    fun `the current format version writes the sample data as in its sample file`() = runTest {
        val app = BackupTestApp(this)
        app.givenStoredData(sampleData())

        app.backup.export(file)

        assertEquals(
            jsonOf(resource(sampleFileOf(CURRENT_FORMAT_VERSION))),
            jsonOf(checkNotNull(app.files[file]))
        )
    }

    @Test
    fun `BHV-IMPORT-9a the sample file cut off after its header is rejected as damaged and the data are unchanged`() =
        runTest {
            val app = BackupTestApp(this)
            app.givenStoredData(existingData)
            val text = resource(sampleFileOf(formatVersion = 1)).decodeToString()
            app.files[file] = text.substring(0, endOfHeader(text)).encodeToByteArray()

            val result = app.backup.readImportFile(file)

            assertEquals(ImportFileResult.Rejected(ImportRejection.DAMAGED), result)
            assertEquals(existingData, app.storedData())
        }

    @Test
    fun `BHV-IMPORT-9a the sample file cut off at the end of any line of its content is rejected as damaged`() =
        runTest {
            val app = BackupTestApp(this)
            val text = resource(sampleFileOf(formatVersion = 1)).decodeToString()
            val content = endOfHeader(text) until text.lastIndexOf('}')
            val cuts = content.filter { text[it] == '\n' }

            val results = cuts.map { cut ->
                app.files[file] = text.substring(0, cut).encodeToByteArray()
                app.backup.readImportFile(file)
            }

            assertEquals(cuts.map { ImportFileResult.Rejected(ImportRejection.DAMAGED) }, results)
        }

    @Test
    fun `BHV-IMPORT-9b a photo is rejected as not a backup of this app and the data are unchanged`() = runTest {
        val app = BackupTestApp(this)
        app.givenStoredData(existingData)
        app.files[file] = resource("/backup/photo.jpg")

        val result = app.backup.readImportFile(file)

        assertEquals(ImportFileResult.Rejected(ImportRejection.NOT_A_BACKUP), result)
        assertEquals(existingData, app.storedData())
    }

    private val existingData: DataSnapshot = aHabit(name = "Run").let { run ->
        DataSnapshot(listOf(run), emptyList(), listOf(aNumericEntry(run.id)), emptyList())
    }

    private fun sampleFileOf(formatVersion: Int) = "/backup/v$formatVersion/sample.json"

    private fun resource(path: String): ByteArray =
        checkNotNull(javaClass.getResourceAsStream(path)) { "No test resource $path" }.use { it.readBytes() }

    // Whitespace between the fields is not part of the format: the sample is indented to be readable.
    private fun jsonOf(bytes: ByteArray) = Json.parseToJsonElement(bytes.decodeToString())

    private fun endOfHeader(text: String): Int =
        checkNotNull(Regex("\"formatVersion\":\\s*\\d+,").find(text)) { "No header" }.range.last + 1
}
