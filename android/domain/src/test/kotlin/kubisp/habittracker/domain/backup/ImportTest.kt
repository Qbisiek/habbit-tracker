package kubisp.habittracker.domain.backup

import java.time.LocalDateTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kubisp.habittracker.domain.entry.Entry
import kubisp.habittracker.domain.entry.EntryId
import kubisp.habittracker.domain.fake.aGoal
import kubisp.habittracker.domain.fake.aHabit
import kubisp.habittracker.domain.fake.aNumericEntry
import kubisp.habittracker.domain.fake.aNumericMeasurement
import kubisp.habittracker.domain.fake.decimal
import kubisp.habittracker.domain.goal.GoalTarget
import kubisp.habittracker.domain.goal.PeriodLength
import kubisp.habittracker.domain.habit.BuiltInUnit
import kubisp.habittracker.domain.habit.Habit
import kubisp.habittracker.domain.habit.HabitId
import kubisp.habittracker.domain.habit.NumericUnit
import kubisp.habittracker.domain.undo.UndoOffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ImportTest {
    private val file = BackupFileId("content://documents/backup.json")

    @Test
    fun `BHV-IMPORT-5a Replace all replaces the data of the app by the file's, with the identities of the file`() =
        runTest {
            val domain = BackupTestDomain(backgroundScope)
            domain.givenStoredData(dataInPolish())
            val fileData = dataOfAllKinds()
            val candidate = domain.candidateFrom(file, fileData)

            val result = domain.backup.importReplacingAll(candidate)

            assertEquals(ImportResult.Imported, result)
            assertEquals(fileData, domain.storedData())
        }

    @Test
    fun `BHV-IMPORT-R3 Replace all whose write fails leaves the data unchanged`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val stored = dataInPolish()
        domain.givenStoredData(stored)
        val candidate = domain.candidateFrom(file, dataOfAllKinds())
        domain.storage.failsWriting = true

        val result = domain.backup.importReplacingAll(candidate)

        assertEquals(ImportResult.Failed, result)
        assertEquals(stored, domain.storedData())
    }

    @Test
    fun `Replace all withdraws the undo offer, as it replaces all data`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val stored = dataInPolish()
        domain.givenStoredData(stored)
        domain.entries.deleteEntry(stored.entries.single())
        val candidate = domain.candidateFrom(file, dataOfAllKinds())

        domain.backup.importReplacingAll(candidate)

        assertNull(domain.undo.offer.value)
    }

    @Test
    fun `BHV-IMPORT-11 Add to existing adds the habit of the file next to the one with the same name`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val pages = aNumericMeasurement(NumericUnit.BuiltIn(BuiltInUnit.PAGES))
        val existing = aHabit(name = "Reading", measurement = pages, createdAt = LocalDateTime.of(2026, 11, 9, 7, 0))
        val existingEntries = (1..5).map {
            aNumericEntry(existing.id, dateTime = LocalDateTime.of(2026, 11, it, 20, 0))
        }
        val existingData = DataSnapshot(listOf(existing), emptyList(), existingEntries, emptyList())
        domain.givenStoredData(existingData)
        val fromFile = aHabit(name = "Reading", measurement = pages, createdAt = LocalDateTime.of(2026, 11, 10, 7, 0))
        val fileEntries = (1..3).map { aNumericEntry(fromFile.id, value = decimal("$it")) }
        val weekly = aGoal(fromFile.id, target = GoalTarget.Numeric(decimal("50")), periodLength = PeriodLength.WEEK)
        val candidate = domain.candidateFrom(
            file,
            DataSnapshot(listOf(fromFile), listOf(weekly), fileEntries, emptyList())
        )

        val result = domain.backup.importAddingToExisting(candidate)

        val stored = domain.storedData()
        val imported = stored.habits.last()
        assertEquals(ImportResult.Imported, result)
        assertEquals(listOf(existing, imported), stored.habits)
        assertEquals(fromFile.copy(id = imported.id), imported)
        assertEquals(existingEntries, stored.entries.filter { it.habitId == existing.id })
        assertEquals(fileEntries.map { it.value }, stored.entries.ofHabit(imported).map { (it as Entry.Numeric).value })
        assertEquals(listOf(weekly.copy(id = stored.goals.single().id, habitId = imported.id)), stored.goals)
    }

    @Test
    fun `Add to existing gives every habit, goal and entry a new identity and keeps what refers to what`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val fileData = dataOfAllKinds()
        val candidate = domain.candidateFrom(file, fileData)

        val result = domain.backup.importAddingToExisting(candidate)

        val stored = domain.storedData()
        assertEquals(ImportResult.Imported, result)
        assertTrue(stored.habits.map { it.id }.none { id -> fileData.habits.any { it.id == id } })
        assertTrue(stored.goals.map { it.id }.none { id -> fileData.goals.any { it.id == id } })
        assertTrue(stored.entries.map { it.id }.none { id -> fileData.entries.any { it.id == id } })
        assertEquals(fileData, stored.withIdentitiesOf(fileData))
    }

    @Test
    fun `BHV-IMPORT-14 after two imports with Add to existing every habit of the file exists three times`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val fileData = dataOfAllKinds()
        domain.givenStoredData(fileData)
        val candidate = domain.candidateFrom(file, fileData)

        domain.backup.importAddingToExisting(candidate)
        domain.backup.importAddingToExisting(candidate)

        val stored = domain.storedData()
        assertEquals(fileData.habits.map { it.name }.let { it + it + it }, stored.habits.map { it.name })
        assertEquals(9, stored.habits.map { it.id }.toSet().size)
        assertEquals(3 * fileData.entries.size, stored.entries.map { it.id }.toSet().size)
        assertEquals(3 * fileData.goals.size, stored.goals.map { it.id }.toSet().size)
        assertEquals(3, stored.runningTimers.size)
    }

    @Test
    fun `BHV-IMPORT-20 Add to existing whose write fails leaves the data unchanged`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val stored = dataInPolish()
        domain.givenStoredData(stored)
        val candidate = domain.candidateFrom(file, dataOfAllKinds())
        domain.storage.failsWriting = true

        val result = domain.backup.importAddingToExisting(candidate)

        assertEquals(ImportResult.Failed, result)
        assertEquals(stored, domain.storedData())
    }

    @Test
    fun `Add to existing keeps the undo offer, as it changes nothing that exists`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val stored = dataInPolish()
        domain.givenStoredData(stored)
        val deleted = stored.entries.single()
        domain.entries.deleteEntry(deleted)
        val candidate = domain.candidateFrom(file, dataOfAllKinds())

        domain.backup.importAddingToExisting(candidate)

        assertEquals(UndoOffer.DeletedEntry(deleted), domain.undo.offer.value)
    }

    @Test
    fun `BHV-LANG-R3 an import brings the names and unit labels of the file unchanged`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val fileData = dataInPolish()
        val candidate = domain.candidateFrom(file, fileData)

        domain.backup.importReplacingAll(candidate)

        assertEquals(fileData, domain.storedData())
    }

    @Test
    fun `a failed Replace all keeps the undo offer, as the data are unchanged`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val stored = dataInPolish()
        domain.givenStoredData(stored)
        val deleted = stored.entries.single()
        domain.entries.deleteEntry(deleted)
        val candidate = domain.candidateFrom(file, dataOfAllKinds())
        domain.storage.failsWriting = true

        domain.backup.importReplacingAll(candidate)

        assertEquals(UndoOffer.DeletedEntry(deleted), domain.undo.offer.value)
    }

    @Test
    fun `Replace all waits until the running Domain operation has finished`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val candidate = domain.candidateFrom(file, dataOfAllKinds())

        val storedWhileLocked = importWhileLocked(domain) { domain.backup.importReplacingAll(candidate) }

        assertTrue(storedWhileLocked.habits.isEmpty())
        assertEquals(dataOfAllKinds().habits.size, domain.storedData().habits.size)
    }

    @Test
    fun `Add to existing waits until the running Domain operation has finished`() = runTest {
        val domain = BackupTestDomain(backgroundScope)
        val candidate = domain.candidateFrom(file, dataOfAllKinds())

        val storedWhileLocked = importWhileLocked(domain) { domain.backup.importAddingToExisting(candidate) }

        assertTrue(storedWhileLocked.habits.isEmpty())
        assertEquals(dataOfAllKinds().habits.size, domain.storedData().habits.size)
    }

    /** Runs [runImport] while another operation holds the Domain lock; returns the data stored before the lock is free. */
    private suspend fun TestScope.importWhileLocked(
        domain: BackupTestDomain,
        runImport: suspend () -> ImportResult
    ): DataSnapshot {
        val otherOperationMayFinish = CompletableDeferred<Unit>()
        launch { domain.lock.withLock { otherOperationMayFinish.await() } }
        runCurrent()
        val importing = async { runImport() }
        runCurrent()
        val storedWhileLocked = domain.storedData()
        otherOperationMayFinish.complete(Unit)
        importing.await()
        return storedWhileLocked
    }

    private fun List<Entry>.ofHabit(habit: Habit): List<Entry> = filter { it.habitId == habit.id }
}

/** This data with the identities of [original], matched by position in the order of addition. */
private fun DataSnapshot.withIdentitiesOf(original: DataSnapshot): DataSnapshot {
    val habitIds = habits.map { it.id }.zip(original.habits.map { it.id }).toMap()
    return DataSnapshot(
        habits = habits.zip(original.habits) { habit, old -> habit.copy(id = old.id) },
        goals = goals.zip(original.goals) { goal, old ->
            goal.copy(id = old.id, habitId = habitIds.getValue(goal.habitId))
        },
        entries = entries.zip(original.entries) { entry, old ->
            entry.withIds(old.id, habitIds.getValue(entry.habitId))
        },
        runningTimers = runningTimers.map { it.copy(habitId = habitIds.getValue(it.habitId)) }
    )
}

private fun Entry.withIds(id: EntryId, habitId: HabitId): Entry = when (this) {
    is Entry.Binary -> copy(id = id, habitId = habitId)
    is Entry.Numeric -> copy(id = id, habitId = habitId)
    is Entry.Duration -> copy(id = id, habitId = habitId)
}
