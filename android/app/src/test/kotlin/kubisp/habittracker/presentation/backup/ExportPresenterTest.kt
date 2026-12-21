package kubisp.habittracker.presentation.backup

import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kubisp.habittracker.domain.backup.BackupContent
import kubisp.habittracker.domain.backup.BackupFileId
import kubisp.habittracker.domain.fake.aHabit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExportPresenterTest {
    private val file = BackupFileId("content://export")

    @Test
    fun `BHV-EXPORT-R1 an export writes all data to the chosen file and shows UI-MSG-EXPORT-DONE with its name`() =
        runTest {
            val export = givenExport()
            export.domain.givenStoredHabits(aHabit(name = "Reading"))
            val data = export.domain.storedData()

            export.presenter.onAction(ExportAction.ExportTo(file.value, "habit-tracker-2026-11-11.json"))
            runCurrent()

            assertEquals(BackupContent(NOW, data), export.domain.files.backupContentOf(file))
            assertEquals(ExportState(message = ExportMessage.Done("habit-tracker-2026-11-11.json")), export.state())
        }

    @Test
    fun `BHV-EXPORT-3 a failed export shows UI-MSG-EXPORT-FAILED and leaves the data unchanged`() = runTest {
        val export = givenExport()
        export.domain.givenStoredHabits(aHabit(name = "Reading"))
        val before = export.domain.storedData()
        export.domain.files.failsWriting = true

        export.presenter.onAction(ExportAction.ExportTo(file.value, "backup.json"))
        runCurrent()

        assertEquals(ExportState(message = ExportMessage.Failed), export.state())
        assertEquals(before, export.domain.storedData())
    }

    @Test
    fun `while a file is being written a second export is not started`() = runTest {
        val export = givenExport()
        val written = CompletableDeferred<Unit>()
        export.domain.files.writesWaitFor = written
        export.presenter.onAction(ExportAction.ExportTo(file.value, "first.json"))
        runCurrent()
        val whileExporting = export.state()

        export.presenter.onAction(ExportAction.ExportTo("content://second", "second.json"))
        written.complete(Unit)
        runCurrent()

        assertTrue(whileExporting.isExporting)
        assertNull(export.domain.files.backupContentOf(BackupFileId("content://second")))
        assertEquals(ExportState(message = ExportMessage.Done("first.json")), export.state())
    }

    @Test
    fun `a shown message is cleared`() = runTest {
        val export = givenExport()
        export.presenter.onAction(ExportAction.ExportTo(file.value, "backup.json"))
        runCurrent()

        export.presenter.onAction(ExportAction.MessageShown(ExportMessage.Done("backup.json")))

        assertEquals(ExportState(), export.state())
    }

    @Test
    fun `the save dialog suggests habit-tracker with today's date in the time zone of the device`() = runTest {
        val export = givenExport()
        export.domain.clock.setNow(Instant.parse("2026-11-11T23:30:00Z"))

        val name = export.presenter.defaultFileName()

        assertEquals("habit-tracker-2026-11-12.json", name)
    }

    private fun TestScope.givenExport() = Export(this)

    private class Export(testScope: TestScope) {
        val domain = BackupPresentationTestDomain(testScope.backgroundScope)
        val presenter = ExportPresenter(domain.backup, domain.clock, testScope.backgroundScope)

        fun state(): ExportState = presenter.state.value
    }
}
