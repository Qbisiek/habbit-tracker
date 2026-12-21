package kubisp.habittracker.presentation.backup

import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kubisp.habittracker.domain.backup.BackupContent
import kubisp.habittracker.domain.backup.BackupFileId
import kubisp.habittracker.domain.backup.BackupOperations
import kubisp.habittracker.domain.backup.DataSnapshot
import kubisp.habittracker.domain.fake.FakeBackupFile
import kubisp.habittracker.domain.fake.FakeClock
import kubisp.habittracker.domain.fake.FakeStorage
import kubisp.habittracker.domain.fake.aHabit
import kubisp.habittracker.domain.fake.aNumericEntry
import kubisp.habittracker.domain.habit.Habit
import kubisp.habittracker.domain.operation.DomainLock
import kubisp.habittracker.domain.undo.CurrentUndoOffer

/** Wed 11 Nov 2026, 21:00 in Warsaw. */
val NOW: Instant = Instant.parse("2026-11-11T20:00:00Z")

/** The Domain behind the backup presenters: one storage, one lock and one undo offer, as in App. */
class BackupPresentationTestDomain(scope: CoroutineScope) {
    val storage = FakeStorage()
    val clock = FakeClock(NOW, ZoneId.of("Europe/Warsaw"))
    val files = FakeBackupFile()
    private val lock = DomainLock()
    val backup = BackupOperations(lock, storage, storage, files, clock, CurrentUndoOffer(lock, clock, scope))

    suspend fun givenStoredHabits(vararg habits: Habit) {
        habits.forEach { storage.saveHabit(it) }
    }

    suspend fun storedData(): DataSnapshot = storage.readExportSnapshot()

    fun givenBackup(
        file: BackupFileId,
        data: DataSnapshot,
        exportedAt: Instant = Instant.parse("2026-11-09T23:30:00Z")
    ) {
        files.putBackup(file, BackupContent(exportedAt, data))
    }
}

/** Habits with entries: [habitNames] in this order, each habit with [entriesPerHabit] entries. */
fun backupData(vararg habitNames: String, entriesPerHabit: Int = 1): DataSnapshot {
    val habits = habitNames.map { aHabit(name = it) }
    val entries = habits.flatMap { habit -> List(entriesPerHabit) { aNumericEntry(habit.id) } }
    return DataSnapshot(habits, emptyList(), entries, emptyList())
}
