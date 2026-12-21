package kubisp.habittracker.domain.backup

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kubisp.habittracker.domain.entry.EntryOperations
import kubisp.habittracker.domain.fake.FakeBackupFile
import kubisp.habittracker.domain.fake.FakeClock
import kubisp.habittracker.domain.fake.FakeStorage
import kubisp.habittracker.domain.fake.aBinaryEntry
import kubisp.habittracker.domain.fake.aDurationEntry
import kubisp.habittracker.domain.fake.aGoal
import kubisp.habittracker.domain.fake.aHabit
import kubisp.habittracker.domain.fake.aNumericEntry
import kubisp.habittracker.domain.fake.aNumericMeasurement
import kubisp.habittracker.domain.fake.aRunningTimer
import kubisp.habittracker.domain.fake.decimal
import kubisp.habittracker.domain.goal.GoalArchiving
import kubisp.habittracker.domain.goal.GoalTarget
import kubisp.habittracker.domain.goal.PeriodLength
import kubisp.habittracker.domain.habit.HabitOperations
import kubisp.habittracker.domain.habit.Measurement
import kubisp.habittracker.domain.habit.NumericUnit
import kubisp.habittracker.domain.operation.DomainLock
import kubisp.habittracker.domain.undo.CurrentUndoOffer
import kubisp.habittracker.domain.undo.UndoOperations

/** Wed 11 Nov 2026, 21:00 in Warsaw. */
val NOW: Instant = Instant.parse("2026-11-11T20:00:00Z")

/** The Domain of the backup tests: one storage, one lock and one undo offer shared by all operations, as in App. */
class BackupTestDomain(scope: CoroutineScope) {
    val storage = FakeStorage()
    val clock = FakeClock(NOW, ZoneId.of("Europe/Warsaw"))
    val files = FakeBackupFile()
    val lock = DomainLock()
    private val currentUndoOffer = CurrentUndoOffer(lock, clock, scope)
    val backup = BackupOperations(lock, storage, storage, files, clock, currentUndoOffer)
    val habits = HabitOperations(lock, storage, clock)
    val entries = EntryOperations(lock, storage, storage, clock, currentUndoOffer)
    val undo = UndoOperations(lock, storage, currentUndoOffer)

    suspend fun storedData(): DataSnapshot = storage.readExportSnapshot()

    suspend fun givenStoredData(data: DataSnapshot) {
        storage.importReplacingAll(data)
    }

    /** A valid backup in [file], read as the user picks it; the candidate of the import. */
    suspend fun candidateFrom(file: BackupFileId, data: DataSnapshot): ImportCandidate {
        files.putBackup(file, BackupContent(Instant.parse("2026-11-09T18:00:00Z"), data))
        val result = backup.readImportFile(file)
        check(result is ImportFileResult.Valid) { "$result" }
        return result.candidate
    }
}

/** Habits of all three types, goals (active and archived), entries (one after today) and a running timer. */
fun dataOfAllKinds(): DataSnapshot {
    val water = aHabit(name = "Water", measurement = aNumericMeasurement())
    val walk = aHabit(name = "Walk", measurement = Measurement.Duration)
    val noSweets = aHabit(name = "No sweets", measurement = Measurement.Binary)
    return DataSnapshot(
        habits = listOf(water, walk, noSweets),
        goals = listOf(
            aGoal(water.id, archiving = GoalArchiving(LocalDate.of(2026, 11, 5), isWithHabit = false)),
            aGoal(water.id, firstDay = LocalDate.of(2026, 11, 6)),
            aGoal(noSweets.id, target = GoalTarget.Binary(3), periodLength = PeriodLength.WEEK)
        ),
        entries = listOf(
            aNumericEntry(water.id, value = decimal("0.75"), dateTime = LocalDateTime.of(2026, 11, 13, 8, 0)),
            aDurationEntry(walk.id, start = Instant.parse("2026-11-10T16:00:00Z"), length = Duration.ofMinutes(45)),
            aBinaryEntry(noSweets.id, date = LocalDate.of(2026, 11, 10))
        ),
        runningTimers = listOf(aRunningTimer(walk.id))
    )
}

/** Names and a unit label in Polish, as a user types them (BHV-LANG-R3). */
fun dataInPolish(): DataSnapshot {
    val reading = aHabit(name = "Czytanie książek", measurement = aNumericMeasurement(NumericUnit.Custom("stron")))
    return DataSnapshot(listOf(reading), emptyList(), listOf(aNumericEntry(reading.id)), emptyList())
}
