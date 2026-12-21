package kubisp.habittracker.domain.fake

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kubisp.habittracker.domain.backup.DataSnapshot
import kubisp.habittracker.domain.entry.Entry
import kubisp.habittracker.domain.entry.EntryId
import kubisp.habittracker.domain.goal.Goal
import kubisp.habittracker.domain.habit.Habit
import kubisp.habittracker.domain.habit.HabitId
import kubisp.habittracker.domain.port.DataOperations
import kubisp.habittracker.domain.port.Entries
import kubisp.habittracker.domain.port.Habits
import kubisp.habittracker.domain.timer.RunningTimer

/**
 * One in-memory store behind all storage ports, like the one database of Persistence; lists keep the order of addition.
 * A test can make the storage fail: a failing [DataOperations] method throws and changes nothing, like a rolled back
 * transaction (BHV-IMPORT-R3).
 */
class FakeStorage :
    Habits,
    Entries,
    DataOperations {
    private val storedHabits = MutableStateFlow<List<Habit>>(emptyList())
    private val storedEntries = MutableStateFlow<List<Entry>>(emptyList())
    private val storedGoals = MutableStateFlow<List<Goal>>(emptyList())
    private val storedRunningTimers = MutableStateFlow<List<RunningTimer>>(emptyList())

    /** The composite writes of [DataOperations] fail. */
    var failsWriting = false

    /** The read of the export snapshot fails. */
    var failsReadingSnapshot = false

    override fun habits(): Flow<List<Habit>> = storedHabits

    override fun habit(id: HabitId): Flow<Habit?> =
        storedHabits.map { habits -> habits.find { it.id == id } }.distinctUntilChanged()

    override fun entriesOverlapping(
        habitId: HabitId,
        days: ClosedRange<LocalDate>,
        timeZone: ZoneId
    ): Flow<List<Entry>> = storedEntries
        .map { entries -> entries.filter { it.habitId == habitId && it.overlaps(days, timeZone) } }
        .distinctUntilChanged()

    override suspend fun add(entry: Entry) {
        require(storedHabits.value.any { it.id == entry.habitId }) { "No habit ${entry.habitId}" }
        require(storedEntries.value.none { it.id == entry.id }) { "Entry ${entry.id} is already stored" }
        storedEntries.update { it + entry }
    }

    override suspend fun edit(entry: Entry) {
        storedEntries.update { entries -> entries.map { if (it.id == entry.id) entry else it } }
    }

    override suspend fun delete(id: EntryId) {
        storedEntries.update { entries -> entries.filterNot { it.id == id } }
    }

    override suspend fun saveHabit(habit: Habit) {
        failIfWritingFails()
        storedHabits.update { habits -> habits.withSaved(habit) }
    }

    override suspend fun readExportSnapshot(): DataSnapshot {
        if (failsReadingSnapshot) throw StorageFailure()
        return storedSnapshot()
    }

    override suspend fun importReplacingAll(content: DataSnapshot) {
        failIfWritingFails()
        store(content)
    }

    override suspend fun importAddingToExisting(content: DataSnapshot) {
        failIfWritingFails()
        val stored = storedSnapshot()
        store(
            DataSnapshot(
                habits = stored.habits + content.habits,
                goals = stored.goals + content.goals,
                entries = stored.entries + content.entries,
                runningTimers = stored.runningTimers + content.runningTimers
            )
        )
    }

    private fun storedSnapshot() = DataSnapshot(
        habits = storedHabits.value,
        goals = storedGoals.value,
        entries = storedEntries.value,
        runningTimers = storedRunningTimers.value
    )

    private fun failIfWritingFails() {
        if (failsWriting) throw StorageFailure()
    }

    // Checks the constraints of the database first, so a broken one fails the whole import and nothing is stored.
    private fun store(data: DataSnapshot) {
        requireDatabaseConstraints(data)
        storedHabits.value = data.habits
        storedGoals.value = data.goals
        storedEntries.value = data.entries
        storedRunningTimers.value = data.runningTimers
    }

    private fun requireDatabaseConstraints(data: DataSnapshot) {
        val habitIds = data.habits.map { it.id }
        requireUnique(habitIds, "habit")
        requireUnique(data.goals.map { it.id }, "goal")
        requireUnique(data.entries.map { it.id }, "entry")
        requireUnique(data.runningTimers.map { it.habitId }, "running timer")
        val referencedHabitIds = data.goals.map { it.habitId } +
            data.entries.map { it.habitId } +
            data.runningTimers.map { it.habitId }
        require(habitIds.containsAll(referencedHabitIds)) { "A goal, an entry or a running timer of an unknown habit" }
    }

    private fun requireUnique(identities: List<Any>, kind: String) {
        require(identities.toSet().size == identities.size) { "A $kind identity is not unique" }
    }

    private fun List<Habit>.withSaved(habit: Habit): List<Habit> =
        if (any { it.id == habit.id }) map { if (it.id == habit.id) habit else it } else this + habit

    // The day of a Binary or a Numeric entry is its date, in every time zone (BHV-ENTRY-R2).
    private fun Entry.overlaps(days: ClosedRange<LocalDate>, timeZone: ZoneId): Boolean = when (this) {
        is Entry.Binary -> date in days
        is Entry.Numeric -> dateTime.toLocalDate() in days
        is Entry.Duration -> spanOverlaps(start, start + length, days, timeZone)
    }

    // The span ends before its end instant, so an entry that ends at midnight is not on the next day.
    private fun spanOverlaps(start: Instant, end: Instant, days: ClosedRange<LocalDate>, timeZone: ZoneId): Boolean {
        val rangeStart = days.start.atStartOfDay(timeZone).toInstant()
        val rangeEnd = days.endInclusive.plusDays(1).atStartOfDay(timeZone).toInstant()
        return start < rangeEnd && end > rangeStart
    }
}
