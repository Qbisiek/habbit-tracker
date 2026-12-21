package kubisp.habittracker.presentation.backup

import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kubisp.habittracker.domain.backup.BackupFileId
import kubisp.habittracker.domain.backup.DataSnapshot
import kubisp.habittracker.domain.fake.aHabit
import kubisp.habittracker.presentation.shell.ShellMessage
import kubisp.habittracker.presentation.shell.ShellMessages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ImportPresenterTest {
    private val file = BackupFileId("content://backup")
    private val exportFile = BackupFileId("content://export")
    private val shellMessages = ShellMessages()

    @Test
    fun `BHV-IMPORT-R2 a valid file shows the summary with the export date and the numbers of habits and entries`() =
        runTest {
            val import = givenImport()
            import.domain.givenBackup(file, backupData("Reading", "Sport", entriesPerHabit = 3))

            import.presenter.onAction(ImportAction.FileChosen(file.value))
            runCurrent()

            val expected = ImportState.Summary(
                exportedOn = LocalDate.of(2026, 11, 10),
                habitCount = 2,
                entryCount = 6,
                sameNameHabitCount = 0
            )
            assertEquals(expected, import.presenter.state.value)
        }

    @Test
    fun `BHV-IMPORT-15 the summary counts the habits of the file that have the name of a habit in the app`() = runTest {
        val import = givenImport()
        import.domain.givenStoredHabits(aHabit(name = "Reading"), aHabit(name = "Water"))
        import.domain.givenBackup(file, backupData("reading ", "Sport", "Water"))

        import.presenter.onAction(ImportAction.FileChosen(file.value))
        runCurrent()

        assertEquals(2, summary(import).sameNameHabitCount)
    }

    @Test
    fun `BHV-IMPORT-R1 a file that is not a backup shows the rejection dialog and no choice`() = runTest {
        val import = givenImport()
        import.domain.files.putNotABackup(file)

        import.presenter.onAction(ImportAction.FileChosen(file.value))
        runCurrent()

        assertEquals(ImportState.Rejected(ImportRejectionReason.NOT_A_BACKUP), import.presenter.state.value)
    }

    @Test
    fun `BHV-IMPORT-9a a file cut off after its header is rejected as damaged`() = runTest {
        val import = givenImport()
        import.domain.files.putBackupCutOffAfterHeader(file)

        import.presenter.onAction(ImportAction.FileChosen(file.value))
        runCurrent()

        assertEquals(ImportState.Rejected(ImportRejectionReason.DAMAGED), import.presenter.state.value)
    }

    @Test
    fun `BHV-IMPORT-9 a file from a newer version is rejected as from a newer version of the app`() = runTest {
        val import = givenImport()
        import.domain.files.putBackupCutOffAfterHeader(file, formatVersion = Int.MAX_VALUE)

        import.presenter.onAction(ImportAction.FileChosen(file.value))
        runCurrent()

        assertEquals(ImportState.Rejected(ImportRejectionReason.NEWER_VERSION), import.presenter.state.value)
    }

    @Test
    fun `OK in the rejection dialog closes it and leaves the data unchanged`() = runTest {
        val import = givenImport()
        import.domain.givenStoredHabits(aHabit(name = "Reading"))
        val before = import.domain.storedData()
        import.domain.files.putNotABackup(file)
        import.presenter.onAction(ImportAction.FileChosen(file.value))
        runCurrent()

        import.presenter.onAction(ImportAction.RejectionConfirmed)
        runCurrent()

        assertEquals(ImportState.Idle, import.presenter.state.value)
        assertEquals(before, import.domain.storedData())
    }

    @Test
    fun `BHV-IMPORT-10 Cancel on the summary closes it and changes nothing`() = runTest {
        val import = givenImport()
        import.domain.givenStoredHabits(aHabit(name = "Reading"))
        val before = import.domain.storedData()
        givenSummaryOf(import, backupData("Sport"))

        import.presenter.onAction(ImportAction.Cancel)
        runCurrent()

        assertEquals(ImportState.Idle, import.presenter.state.value)
        assertEquals(before, import.domain.storedData())
        assertNull(shellMessages.message.value)
    }

    @Test
    fun `BHV-IMPORT-R2 Add to existing adds the habits of the file and hands UI-MSG-IMPORT-DONE to the App shell`() =
        runTest {
            val import = givenImport()
            import.domain.givenStoredHabits(aHabit(name = "Reading"))
            givenSummaryOf(import, backupData("Sport", "Water", entriesPerHabit = 2))

            import.presenter.onAction(ImportAction.AddToExisting)
            runCurrent()

            assertEquals(listOf("Reading", "Sport", "Water"), import.domain.storedData().habits.map { it.name })
            assertEquals(ImportState.Idle, import.presenter.state.value)
            assertEquals(ShellMessage.ImportDone(habitCount = 2, entryCount = 4), shellMessages.message.value)
        }

    @Test
    fun `BHV-IMPORT-R2 Replace all asks for a confirmation first and changes nothing yet`() = runTest {
        val import = givenImport()
        import.domain.givenStoredHabits(aHabit(name = "Reading"))
        val before = import.domain.storedData()
        givenSummaryOf(import, backupData("Sport"))

        import.presenter.onAction(ImportAction.ReplaceAll)
        runCurrent()

        assertTrue(summary(import).isReplaceDialogShown)
        assertEquals(before, import.domain.storedData())
    }

    @Test
    fun `Cancel in the Replace all dialog returns to the summary with nothing changed`() = runTest {
        val import = givenImport()
        import.domain.givenStoredHabits(aHabit(name = "Reading"))
        val before = import.domain.storedData()
        givenSummaryOf(import, backupData("Sport"))
        import.presenter.onAction(ImportAction.ReplaceAll)

        import.presenter.onAction(ImportAction.ReplaceCancelled)
        runCurrent()

        assertEquals(false, summary(import).isReplaceDialogShown)
        assertEquals(before, import.domain.storedData())
    }

    @Test
    fun `BHV-IMPORT-5a Replace replaces the data by the file and hands UI-MSG-IMPORT-DONE to the App shell`() =
        runTest {
            val import = givenImport()
            import.domain.givenStoredHabits(aHabit(name = "Reading"))
            val content = backupData("Sport", "Water", entriesPerHabit = 2)
            givenSummaryOf(import, content)
            import.presenter.onAction(ImportAction.ReplaceAll)

            import.presenter.onAction(ImportAction.Replace)
            runCurrent()

            assertEquals(content, import.domain.storedData())
            assertEquals(ImportState.Idle, import.presenter.state.value)
            assertEquals(ShellMessage.ImportDone(habitCount = 2, entryCount = 4), shellMessages.message.value)
        }

    @Test
    fun `BHV-IMPORT-5b Export and replace writes the backup first, then replaces the data and closes the summary`() =
        runTest {
            val import = givenImport()
            import.domain.givenStoredHabits(aHabit(name = "Reading"))
            val before = import.domain.storedData()
            val content = backupData("Sport")
            givenSummaryOf(import, content)
            import.presenter.onAction(ImportAction.ReplaceAll)

            import.presenter.onAction(ImportAction.ExportAndReplaceTo(exportFile.value))
            runCurrent()

            assertEquals(before, import.domain.files.backupContentOf(exportFile)?.data)
            assertEquals(content, import.domain.storedData())
            assertEquals(ImportState.Idle, import.presenter.state.value)
            assertEquals(ShellMessage.ImportDone(habitCount = 1, entryCount = 1), shellMessages.message.value)
        }

    @Test
    fun `BHV-IMPORT-5c a cancelled save dialog replaces nothing and shows UI-MSG-IMPORT-NOT-REPLACED on the summary`() =
        runTest {
            val import = givenImport()
            import.domain.givenStoredHabits(aHabit(name = "Reading"))
            val before = import.domain.storedData()
            givenSummaryOf(import, backupData("Sport"))
            import.presenter.onAction(ImportAction.ReplaceAll)

            import.presenter.onAction(ImportAction.ExportAndReplaceCancelled)
            runCurrent()

            assertEquals(before, import.domain.storedData())
            assertEquals(ImportMessage.NOT_REPLACED, summary(import).message)
            assertEquals(false, summary(import).isReplaceDialogShown)
            assertNull(shellMessages.message.value)
        }

    @Test
    fun `BHV-IMPORT-5d a failed export replaces nothing and shows UI-MSG-IMPORT-NOT-REPLACED on the summary`() =
        runTest {
            val import = givenImport()
            import.domain.givenStoredHabits(aHabit(name = "Reading"))
            val before = import.domain.storedData()
            givenSummaryOf(import, backupData("Sport"))
            import.domain.files.failsWriting = true
            import.presenter.onAction(ImportAction.ReplaceAll)

            import.presenter.onAction(ImportAction.ExportAndReplaceTo(exportFile.value))
            runCurrent()

            assertEquals(before, import.domain.storedData())
            assertEquals(ImportMessage.NOT_REPLACED, summary(import).message)
            assertNull(shellMessages.message.value)
        }

    @Test
    fun `BHV-IMPORT-5e a failed replacement after the export says the backup was saved and stays on the summary`() =
        runTest {
            val import = givenImport()
            import.domain.givenStoredHabits(aHabit(name = "Reading"))
            val before = import.domain.storedData()
            givenSummaryOf(import, backupData("Sport"))
            import.domain.storage.failsWriting = true
            import.presenter.onAction(ImportAction.ReplaceAll)

            import.presenter.onAction(ImportAction.ExportAndReplaceTo(exportFile.value))
            runCurrent()

            assertEquals(before, import.domain.storedData())
            assertNotNull(import.domain.files.backupContentOf(exportFile))
            assertEquals(ImportMessage.FAILED_BACKUP_SAVED, summary(import).message)
        }

    @Test
    fun `BHV-IMPORT-20 a failed Add to existing shows UI-MSG-IMPORT-FAILED and the user can try again`() = runTest {
        val import = givenImport()
        givenSummaryOf(import, backupData("Sport"))
        import.domain.storage.failsWriting = true
        import.presenter.onAction(ImportAction.AddToExisting)
        runCurrent()
        val afterFailure = summary(import)
        import.domain.storage.failsWriting = false

        import.presenter.onAction(ImportAction.AddToExisting)
        runCurrent()

        assertEquals(ImportMessage.FAILED, afterFailure.message)
        assertEquals(false, afterFailure.isImporting)
        assertEquals(listOf("Sport"), import.domain.storedData().habits.map { it.name })
        assertEquals(ImportState.Idle, import.presenter.state.value)
    }

    @Test
    fun `BHV-IMPORT-R3 a failed Replace shows UI-MSG-IMPORT-FAILED on the summary and leaves the data unchanged`() =
        runTest {
            val import = givenImport()
            import.domain.givenStoredHabits(aHabit(name = "Reading"))
            val before = import.domain.storedData()
            givenSummaryOf(import, backupData("Sport"))
            import.domain.storage.failsWriting = true
            import.presenter.onAction(ImportAction.ReplaceAll)

            import.presenter.onAction(ImportAction.Replace)
            runCurrent()

            assertEquals(before, import.domain.storedData())
            assertEquals(ImportMessage.FAILED, summary(import).message)
            assertEquals(false, summary(import).isReplaceDialogShown)
        }

    @Test
    fun `while an import runs no other choice is taken`() = runTest {
        val import = givenImport()
        givenSummaryOf(import, backupData("Sport"))
        val exportWritten = CompletableDeferred<Unit>()
        import.domain.files.writesWaitFor = exportWritten
        import.presenter.onAction(ImportAction.ReplaceAll)
        import.presenter.onAction(ImportAction.ExportAndReplaceTo(exportFile.value))
        runCurrent()
        val whileImporting = summary(import)

        import.presenter.onAction(ImportAction.Cancel)
        import.presenter.onAction(ImportAction.AddToExisting)
        exportWritten.complete(Unit)
        runCurrent()

        assertTrue(whileImporting.isImporting)
        assertEquals(listOf("Sport"), import.domain.storedData().habits.map { it.name })
        assertEquals(ShellMessage.ImportDone(habitCount = 1, entryCount = 1), shellMessages.message.value)
    }

    @Test
    fun `a shown message of the summary is cleared`() = runTest {
        val import = givenImport()
        givenSummaryOf(import, backupData("Sport"))
        import.presenter.onAction(ImportAction.ReplaceAll)
        import.presenter.onAction(ImportAction.ExportAndReplaceCancelled)

        import.presenter.onAction(ImportAction.MessageShown(ImportMessage.NOT_REPLACED))
        runCurrent()

        assertNull(summary(import).message)
    }

    @Test
    fun `the save dialog of Export and replace suggests the name of an export`() = runTest {
        val import = givenImport()

        val name = import.presenter.defaultExportFileName()

        assertEquals("habit-tracker-2026-11-11.json", name)
    }

    private fun TestScope.givenImport() = Import(this, shellMessages)

    private class Import(testScope: TestScope, shellMessages: ShellMessages) {
        val domain = BackupPresentationTestDomain(testScope.backgroundScope)
        val presenter = ImportPresenter(domain.backup, domain.clock, shellMessages, testScope.backgroundScope)
    }

    private fun TestScope.givenSummaryOf(import: Import, content: DataSnapshot) {
        import.domain.givenBackup(file, content)
        import.presenter.onAction(ImportAction.FileChosen(file.value))
        runCurrent()
        check(import.presenter.state.value is ImportState.Summary)
    }

    private fun summary(import: Import): ImportState.Summary {
        val state = import.presenter.state.value
        check(state is ImportState.Summary) { "$state" }
        return state
    }
}
