package kubisp.habittracker.platform.backup

import java.time.ZoneId
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kubisp.habittracker.domain.backup.BackupFileId
import kubisp.habittracker.domain.backup.BackupOperations
import kubisp.habittracker.domain.backup.DataSnapshot
import kubisp.habittracker.domain.backup.ImportFileResult
import kubisp.habittracker.domain.backup.ImportResult
import kubisp.habittracker.domain.fake.FakeClock
import kubisp.habittracker.domain.fake.FakeStorage
import kubisp.habittracker.domain.operation.DomainLock
import kubisp.habittracker.domain.undo.CurrentUndoOffer

/**
 * One app for the backup tests: the Domain operations of export and import with the JSON adapter of the Backup file
 * port, as App connects them, over in-memory storage and in-memory files. Two apps can share [files], like two phones
 * that see the same exported file.
 */
class BackupTestApp(scope: TestScope, val files: InMemoryBackupFiles = InMemoryBackupFiles()) {
    private val storage = FakeStorage()
    private val clock = FakeClock(SAMPLE_EXPORTED_AT, ZoneId.of("Europe/Warsaw"))
    private val lock = DomainLock()
    private val backupFile = JsonBackupFile(files, StandardTestDispatcher(scope.testScheduler))
    private val currentUndoOffer = CurrentUndoOffer(lock, clock, scope.backgroundScope)
    val backup = BackupOperations(lock, storage, storage, backupFile, clock, currentUndoOffer)

    suspend fun storedData(): DataSnapshot = storage.readExportSnapshot()

    suspend fun givenStoredData(data: DataSnapshot) {
        storage.importReplacingAll(data)
    }

    /** The user picks [file] and, when it is valid, chooses *Replace all* (BHV-IMPORT-R2). */
    suspend fun importReplacingAll(file: BackupFileId): ImportResult {
        val read = backup.readImportFile(file)
        check(read is ImportFileResult.Valid) { "The file was rejected: $read" }
        return backup.importReplacingAll(read.candidate)
    }
}
