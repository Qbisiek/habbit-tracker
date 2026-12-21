package kubisp.habittracker.platform.backup

import kotlinx.coroutines.test.runTest
import kubisp.habittracker.domain.backup.BackupFileId
import kubisp.habittracker.domain.backup.ExportResult
import kubisp.habittracker.domain.backup.ImportResult
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupRoundTripTest {
    private val file = BackupFileId("content://documents/backup.json")

    @Test
    fun `BHV-EXPORT-1 data exported and imported into an empty app with Replace all are the same`() = runTest {
        val exportingApp = BackupTestApp(this)
        exportingApp.givenStoredData(sampleData())
        val emptyApp = BackupTestApp(this, files = exportingApp.files)

        val exported = exportingApp.backup.export(file)
        val imported = emptyApp.importReplacingAll(file)

        assertEquals(ExportResult.Exported, exported)
        assertEquals(ImportResult.Imported, imported)
        assertEquals(sampleData(), emptyApp.storedData())
    }
}
