package kubisp.habittracker.domain.backup

import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import kubisp.habittracker.domain.fake.aBinaryEntry
import kubisp.habittracker.domain.fake.aHabit
import kubisp.habittracker.domain.fake.aNumericEntry
import kubisp.habittracker.domain.fake.decimal
import kubisp.habittracker.domain.habit.Measurement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadImportFileTest {
    private val file = BackupFileId("content://documents/backup.json")
    private val exportedAt = Instant.parse("2026-11-09T18:00:00Z")

    @Test
    fun `BHV-IMPORT-9b a file that is not a backup of this app is rejected as such`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        domain.files.putNotABackup(file)

        val result = domain.backup.readImportFile(file)

        assertEquals(ImportFileResult.Rejected(ImportRejection.NOT_A_BACKUP), result)
    }

    @Test
    fun `BHV-IMPORT-9 a backup of a newer format version is rejected as from a newer version`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        domain.files.putBackup(file, BackupContent(exportedAt, dataOfAllKinds()), CURRENT_FORMAT_VERSION + 1)

        val result = domain.backup.readImportFile(file)

        assertEquals(ImportFileResult.Rejected(ImportRejection.NEWER_VERSION), result)
    }

    @Test
    fun `a backup with a format version below the first one is rejected as damaged`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        domain.files.putBackup(file, BackupContent(exportedAt, dataOfAllKinds()), formatVersion = 0)

        val result = domain.backup.readImportFile(file)

        assertEquals(ImportFileResult.Rejected(ImportRejection.DAMAGED), result)
    }

    @Test
    fun `BHV-IMPORT-9a a backup cut off within its header is rejected as damaged`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        domain.files.putBackupCutOffInHeader(file)

        val result = domain.backup.readImportFile(file)

        assertEquals(ImportFileResult.Rejected(ImportRejection.DAMAGED), result)
    }

    @Test
    fun `BHV-IMPORT-9a a backup cut off after its header is rejected as damaged`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        domain.files.putBackupCutOffAfterHeader(file)

        val result = domain.backup.readImportFile(file)

        assertEquals(ImportFileResult.Rejected(ImportRejection.DAMAGED), result)
    }

    @Test
    fun `BHV-IMPORT-13 a file with an invalid entry is rejected as damaged and the data are unchanged`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val stored = dataOfAllKinds()
        domain.givenStoredData(stored)
        val water = aHabit(name = "Water")
        val invalid =
            DataSnapshot(
                listOf(water),
                emptyList(),
                listOf(aNumericEntry(water.id, value = decimal("-1"))),
                emptyList()
            )
        domain.files.putBackup(file, BackupContent(exportedAt, invalid))

        val result = domain.backup.readImportFile(file)

        assertEquals(ImportFileResult.Rejected(ImportRejection.DAMAGED), result)
        assertEquals(stored, domain.storedData())
    }

    @Test
    fun `BHV-IMPORT-R2 a valid file gives the summary, counting same names also of archived habits`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val archivedReading = aHabit(name = "Reading", archivedOn = LocalDate.of(2026, 11, 2))
        domain.givenStoredData(
            DataSnapshot(listOf(archivedReading, aHabit(name = "Water")), emptyList(), emptyList(), emptyList())
        )
        val reading = aHabit(name = " reading", measurement = Measurement.Binary)
        val sport = aHabit(name = "Sport", measurement = Measurement.Binary)
        val entries =
            listOf(
                aBinaryEntry(reading.id),
                aBinaryEntry(sport.id),
                aBinaryEntry(sport.id, date = LocalDate.of(2026, 11, 9))
            )
        domain.files.putBackup(
            file,
            BackupContent(exportedAt, DataSnapshot(listOf(reading, sport), emptyList(), entries, emptyList()))
        )

        val result = domain.backup.readImportFile(file)

        assertTrue("$result", result is ImportFileResult.Valid)
        val summary = (result as ImportFileResult.Valid).summary
        assertEquals(ImportSummary(exportedAt, habitCount = 2, entryCount = 3, sameNameHabitCount = 1), summary)
    }

    @Test
    fun `reading a valid file changes no data`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val stored = dataOfAllKinds()
        domain.givenStoredData(stored)
        domain.files.putBackup(file, BackupContent(exportedAt, dataInPolish()))

        domain.backup.readImportFile(file)

        assertEquals(stored, domain.storedData())
    }
}
