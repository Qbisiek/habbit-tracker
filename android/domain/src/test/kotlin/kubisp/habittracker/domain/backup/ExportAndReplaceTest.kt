package kubisp.habittracker.domain.backup

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kubisp.habittracker.domain.habit.Direction
import kubisp.habittracker.domain.habit.HabitDraft
import kubisp.habittracker.domain.habit.MeasurementDraft
import kubisp.habittracker.domain.habit.NumericUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExportAndReplaceTest {
    private val importFile = BackupFileId("content://documents/backup.json")
    private val exportFile = BackupFileId("content://documents/before-import.json")

    @Test
    fun `BHV-IMPORT-5b a backup of the current data is written first, then the data are replaced`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val current = dataInPolish()
        domain.givenStoredData(current)
        val fileData = dataOfAllKinds()
        val candidate = domain.candidateFrom(importFile, fileData)

        val result = domain.backup.exportAndReplace(exportFile, candidate)

        assertEquals(ExportAndReplaceResult.Replaced, result)
        assertEquals(BackupContent(exportedAt = NOW, data = current), domain.files.backupContentOf(exportFile))
        assertEquals(fileData, domain.storedData())
    }

    @Test
    fun `BHV-IMPORT-5d writing the export fails, so nothing is replaced`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val current = dataInPolish()
        domain.givenStoredData(current)
        val candidate = domain.candidateFrom(importFile, dataOfAllKinds())
        domain.files.failsWriting = true

        val result = domain.backup.exportAndReplace(exportFile, candidate)

        assertEquals(ExportAndReplaceResult.NotExported, result)
        assertEquals(current, domain.storedData())
    }

    @Test
    fun `BHV-IMPORT-5d reading the data for the export fails, so nothing is written and nothing is replaced`() =
        runTest {
            val domain = BackupTestDomain(backgroundScope)
            val current = dataInPolish()
            domain.givenStoredData(current)
            val candidate = domain.candidateFrom(importFile, dataOfAllKinds())
            domain.storage.failsReadingSnapshot = true

            val result = domain.backup.exportAndReplace(exportFile, candidate)

            assertEquals(ExportAndReplaceResult.NotExported, result)
            assertNull(domain.files.backupContentOf(exportFile))
            assertEquals(current.habits, domain.storage.habits().first())
        }

    @Test
    fun `BHV-IMPORT-5e writing the imported data fails, the data are unchanged and the backup stays`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val current = dataInPolish()
        domain.givenStoredData(current)
        val candidate = domain.candidateFrom(importFile, dataOfAllKinds())
        domain.storage.failsWriting = true

        val result = domain.backup.exportAndReplace(exportFile, candidate)

        assertEquals(ExportAndReplaceResult.ImportFailed, result)
        assertEquals(current, domain.storedData())
        assertEquals(BackupContent(exportedAt = NOW, data = current), domain.files.backupContentOf(exportFile))
    }

    @Test
    fun `no other write falls between the backup and the replacement`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val current = dataInPolish()
        domain.givenStoredData(current)
        val fileData = dataOfAllKinds()
        val candidate = domain.candidateFrom(importFile, fileData)
        val exportMayFinish = CompletableDeferred<Unit>()
        domain.files.writesWaitFor = exportMayFinish

        val exportAndReplace = async { domain.backup.exportAndReplace(exportFile, candidate) }
        runCurrent()
        val tea =
            HabitDraft("Tea", Direction.BUILD, MeasurementDraft.Numeric(NumericUnit.Custom("cups"), plusStep = null))
        val creation = async { domain.habits.createHabit(tea) }
        runCurrent()
        val storedWhileExporting = domain.storedData()
        exportMayFinish.complete(Unit)
        exportAndReplace.await()
        creation.await()

        assertEquals(current, storedWhileExporting)
        assertEquals(current, domain.files.backupContentOf(exportFile)?.data)
        assertEquals(fileData.habits.map { it.name } + "Tea", domain.storedData().habits.map { it.name })
    }

    @Test
    fun `the replacement withdraws the undo offer`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val current = dataInPolish()
        domain.givenStoredData(current)
        domain.entries.deleteEntry(current.entries.single())
        val candidate = domain.candidateFrom(importFile, dataOfAllKinds())

        domain.backup.exportAndReplace(exportFile, candidate)

        assertNull(domain.undo.offer.value)
    }
}
