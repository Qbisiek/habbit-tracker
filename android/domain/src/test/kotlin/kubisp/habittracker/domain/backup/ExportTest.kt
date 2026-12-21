package kubisp.habittracker.domain.backup

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExportTest {
    private val file = BackupFileId("content://documents/backup.json")

    @Test
    fun `BHV-EXPORT-R1 the export writes all habits, goals, entries and running timers with the export date`() =
        runTest {
            val domain = BackupTestDomain(backgroundScope)
            val data = dataOfAllKinds()
            domain.givenStoredData(data)

            val result = domain.backup.export(file)

            assertEquals(ExportResult.Exported, result)
            assertEquals(BackupContent(exportedAt = NOW, data = data), domain.files.backupContentOf(file))
        }

    @Test
    fun `BHV-EXPORT-3 a failed write of the file is reported and the data are unchanged`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val data = dataOfAllKinds()
        domain.givenStoredData(data)
        domain.files.failsWriting = true

        val result = domain.backup.export(file)

        assertEquals(ExportResult.Failed, result)
        assertEquals(data, domain.storedData())
    }

    @Test
    fun `BHV-EXPORT-3 a failed read of the data is reported as a failed export and no file is written`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        domain.givenStoredData(dataOfAllKinds())
        domain.storage.failsReadingSnapshot = true

        val result = domain.backup.export(file)

        assertEquals(ExportResult.Failed, result)
        assertNull(domain.files.backupContentOf(file))
    }

    @Test
    fun `BHV-LANG-R3 names of habits and custom unit labels are exported as the user typed them`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val data = dataInPolish()
        domain.givenStoredData(data)

        domain.backup.export(file)

        assertEquals(data, domain.files.backupContentOf(file)?.data)
    }
}
