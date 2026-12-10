package kubisp.habittracker.persistence.operation

import androidx.room.withTransaction
import kubisp.habittracker.domain.backup.DataSnapshot
import kubisp.habittracker.domain.habit.Habit
import kubisp.habittracker.domain.port.DataOperations
import kubisp.habittracker.persistence.HabitTrackerDatabase
import kubisp.habittracker.persistence.entry.toDomain
import kubisp.habittracker.persistence.entry.toRow
import kubisp.habittracker.persistence.goal.toDomain
import kubisp.habittracker.persistence.goal.toRow
import kubisp.habittracker.persistence.habit.toDomain
import kubisp.habittracker.persistence.habit.toRow
import kubisp.habittracker.persistence.timer.toDomain
import kubisp.habittracker.persistence.timer.toRow

/**
 * Each method runs in one database transaction, so it is all-or-nothing (Decision 59): a failed write rolls the
 * transaction back and the exception reaches the caller (BHV-IMPORT-R3).
 */
class RoomDataOperations(private val database: HabitTrackerDatabase) : DataOperations {
    private val habitDao = database.habitDao()
    private val goalDao = database.goalDao()
    private val entryDao = database.entryDao()
    private val runningTimerDao = database.runningTimerDao()

    override suspend fun saveHabit(habit: Habit) = database.withTransaction {
        val addedOrder = habitDao.addedOrderOf(habit.id.value.toString())
        if (addedOrder == null) {
            habitDao.insert(habit.toRow())
        } else {
            habitDao.update(habit.toRow(addedOrder))
        }
    }

    // One transaction, so no write falls between the reads of the four tables (Decision 95).
    override suspend fun readExportSnapshot(): DataSnapshot = database.withTransaction {
        DataSnapshot(
            habits = habitDao.all().map { it.toDomain() },
            goals = goalDao.all().map { it.toDomain() },
            entries = entryDao.all().map { it.toDomain() },
            runningTimers = runningTimerDao.all().map { it.toDomain() }
        )
    }

    override suspend fun importReplacingAll(content: DataSnapshot) = database.withTransaction {
        habitDao.deleteAll()
        add(content)
    }

    override suspend fun importAddingToExisting(content: DataSnapshot) = database.withTransaction {
        add(content)
    }

    // The habits first, so the goals, entries and running timers find the habits their foreign keys refer to.
    private suspend fun add(content: DataSnapshot) {
        habitDao.insertAll(content.habits.map { it.toRow() })
        goalDao.insertAll(content.goals.map { it.toRow() })
        entryDao.insertAll(content.entries.map { it.toRow() })
        runningTimerDao.insertAll(content.runningTimers.map { it.toRow() })
    }
}
