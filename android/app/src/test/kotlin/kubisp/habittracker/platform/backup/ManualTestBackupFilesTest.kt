package kubisp.habittracker.platform.backup

import kotlinx.coroutines.test.runTest
import kubisp.habittracker.domain.backup.BackupFileId
import kubisp.habittracker.domain.backup.DataSnapshot
import kubisp.habittracker.domain.backup.ImportFileResult
import kubisp.habittracker.domain.backup.ImportRejection
import kubisp.habittracker.domain.backup.ImportResult
import kubisp.habittracker.domain.fake.aHabit
import kubisp.habittracker.domain.fake.aNumericEntry
import kubisp.habittracker.domain.habit.Measurement
import kubisp.habittracker.domain.habit.habitsOnDayScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The files for the user's manual test of a milestone, kept in `src/test/resources/backup/manual/` (see the README
 * there): the test data imported in both modes, and the files that are rejected. These tests keep the files in step
 * with the format and the rules of the app and pin what the manual test of the README expects; when a later
 * milestone extends the test data, the README and these tests change with it.
 */
class ManualTestBackupFilesTest {
    private val file = BackupFileId("content://documents/test-data.json")

    @Test
    fun `the test data are imported with Replace all as the README says`() = runTest {
        val app = BackupTestApp(this)
        app.givenStoredData(existingData)
        app.files[file] = testResource(TEST_DATA)

        val result = app.importReplacingAll(file)

        assertEquals(ImportResult.Imported, result)
        assertEquals(6, app.storedData().habits.size)
        assertEquals(218, app.storedData().entries.size)
    }

    @Test
    fun `every habit of the test data has entries`() = runTest {
        val app = BackupTestApp(this)
        app.files[file] = testResource(TEST_DATA)

        app.importReplacingAll(file)

        val data = app.storedData()
        val habitsWithEntries = data.entries.map { it.habitId }.toSet()
        assertEquals(data.habits.map { it.id }.toSet(), habitsWithEntries)
    }

    @Test
    fun `the test data are imported with Add to existing a second time, all habits with the same names`() = runTest {
        val app = BackupTestApp(this)
        app.files[file] = testResource(TEST_DATA)
        app.importReplacingAll(file)
        val once = app.storedData()

        val read = app.backup.readImportFile(file) as ImportFileResult.Valid
        val result = app.backup.importAddingToExisting(read.candidate)

        assertEquals(ImportResult.Imported, result)
        assertEquals(read.summary.habitCount, read.summary.sameNameHabitCount)
        assertEquals(2 * once.habits.size, app.storedData().habits.size)
        assertEquals(2 * once.entries.size, app.storedData().entries.size)
    }

    // Until M7 the Day screen shows only numeric habits (T7.7); archived habits are never on it (BHV-HABIT-R4).
    @Test
    fun `every habit of the test data is numeric and not archived, so the Day screen shows it`() = runTest {
        val app = BackupTestApp(this)
        app.files[file] = testResource(TEST_DATA)

        app.importReplacingAll(file)

        val habits = app.storedData().habits
        assertTrue(habits.all { it.measurement is Measurement.Numeric })
        assertEquals(habits.size, habitsOnDayScreen(habits, "en").size)
    }

    @Test
    fun `the file with an invalid entry is rejected as damaged and the data are unchanged`() = runTest {
        val app = BackupTestApp(this)
        app.givenStoredData(existingData)
        app.files[file] = testResource(REJECTED_INVALID_ENTRY)

        val result = app.backup.readImportFile(file)

        assertEquals(ImportFileResult.Rejected(ImportRejection.DAMAGED), result)
        assertEquals(existingData, app.storedData())
    }

    @Test
    fun `the file with an invalid entry is valid without the value 0 of its entry`() = runTest {
        val app = BackupTestApp(this)
        val text = testResource(REJECTED_INVALID_ENTRY).decodeToString()
        app.files[file] = text.replace("\"value\": \"0.000\"", "\"value\": \"2.000\"").encodeToByteArray()

        val result = app.backup.readImportFile(file)

        assertTrue(result is ImportFileResult.Valid)
    }

    @Test
    fun `the file of a newer format version is rejected as newer and the data are unchanged`() = runTest {
        val app = BackupTestApp(this)
        app.givenStoredData(existingData)
        app.files[file] = testResource(REJECTED_NEWER_VERSION)

        val result = app.backup.readImportFile(file)

        assertEquals(ImportFileResult.Rejected(ImportRejection.NEWER_VERSION), result)
        assertEquals(existingData, app.storedData())
    }

    private val existingData: DataSnapshot = aHabit(name = "Run").let { run ->
        DataSnapshot(listOf(run), emptyList(), listOf(aNumericEntry(run.id)), emptyList())
    }

    private companion object {
        const val TEST_DATA = "/backup/manual/test-data.json"
        const val REJECTED_INVALID_ENTRY = "/backup/manual/rejected-invalid-entry.json"
        const val REJECTED_NEWER_VERSION = "/backup/manual/rejected-newer-version.json"
    }
}
