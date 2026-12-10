package kubisp.habittracker.persistence

import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import kubisp.habittracker.domain.backup.DataSnapshot
import kubisp.habittracker.domain.fake.aHabit
import kubisp.habittracker.domain.fake.aNumericEntry
import kubisp.habittracker.domain.fake.aRunningTimer
import kubisp.habittracker.persistence.entry.RoomEntries
import kubisp.habittracker.persistence.habit.RoomHabits
import kubisp.habittracker.persistence.operation.RoomDataOperations
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomDataOperationsTest {
    private val database = anInMemoryDatabase()
    private val dataOperations = RoomDataOperations(database)
    private val entries = RoomEntries(database)
    private val empty = DataSnapshot(emptyList(), emptyList(), emptyList(), emptyList())

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun `the export snapshot of an empty database is empty`() = runTest {
        val snapshot = dataOperations.readExportSnapshot()

        assertEquals(empty, snapshot)
    }

    @Test
    fun `the export snapshot holds the data written by the single writes in the order of addition`() = runTest {
        val water = aHabit(name = "Water")
        val walk = aHabit(name = "Walk")
        val first = aNumericEntry(walk.id)
        val second = aNumericEntry(water.id)
        dataOperations.saveHabit(water)
        dataOperations.saveHabit(walk)
        entries.add(first)
        entries.add(second)

        val snapshot = dataOperations.readExportSnapshot()

        assertEquals(DataSnapshot(listOf(water, walk), emptyList(), listOf(first, second), emptyList()), snapshot)
    }

    @Test
    fun `Replace all stores every shape unchanged and the snapshot reads it back in the order of the content`() =
        runTest {
            val content = aContentOfEveryShape()

            dataOperations.importReplacingAll(content)

            assertEquals(content, dataOperations.readExportSnapshot())
        }

    @Test
    fun `Replace all deletes all stored habits goals entries and running timers`() = runTest {
        dataOperations.importReplacingAll(aContentOfEveryShape())
        val content = aContentOfEveryShape()

        dataOperations.importReplacingAll(content)

        assertEquals(content, dataOperations.readExportSnapshot())
    }

    @Test
    fun `Replace all with the identities of the stored data replaces them`() = runTest {
        val content = aContentOfEveryShape()
        dataOperations.importReplacingAll(content)

        dataOperations.importReplacingAll(content)

        assertEquals(content, dataOperations.readExportSnapshot())
    }

    @Test
    fun `Add to existing adds the content after the stored data and keeps them unchanged`() = runTest {
        val stored = aContentOfEveryShape()
        dataOperations.importReplacingAll(stored)
        val content = aContentOfEveryShape()

        dataOperations.importAddingToExisting(content)

        val expected = DataSnapshot(
            habits = stored.habits + content.habits,
            goals = stored.goals + content.goals,
            entries = stored.entries + content.entries,
            runningTimers = stored.runningTimers + content.runningTimers
        )
        assertEquals(expected, dataOperations.readExportSnapshot())
    }

    @Test
    fun `an entry added after an import comes after the imported entries`() = runTest {
        val content = aContentOfEveryShape()
        dataOperations.importReplacingAll(content)
        val added = aNumericEntry(content.habits.first().id)

        entries.add(added)

        assertEquals(content.entries + added, dataOperations.readExportSnapshot().entries)
    }

    @Test
    fun `BHV-IMPORT-R3 a Replace all that fails while writing leaves the data unchanged`() = runTest {
        val stored = aContentOfEveryShape()
        dataOperations.importReplacingAll(stored)
        val content = aContentOfEveryShape().let { it.copy(entries = it.entries + aNumericEntry(aHabit().id)) }

        val failure = runCatching { dataOperations.importReplacingAll(content) }.exceptionOrNull()

        assertTrue("$failure", failure is SQLiteConstraintException)
        assertEquals(stored, dataOperations.readExportSnapshot())
    }

    @Test
    fun `BHV-IMPORT-R3 an Add to existing that fails in its last write leaves the data unchanged`() = runTest {
        val stored = aContentOfEveryShape()
        dataOperations.importReplacingAll(stored)
        val content = aContentOfEveryShape().let {
            it.copy(runningTimers = it.runningTimers + aRunningTimer(it.runningTimers.single().habitId))
        }

        val failure = runCatching { dataOperations.importAddingToExisting(content) }.exceptionOrNull()

        assertTrue("$failure", failure is SQLiteConstraintException)
        assertEquals(stored, dataOperations.readExportSnapshot())
    }

    @Test
    fun `a read of habits follows an import`() = runTest {
        val habits = RoomHabits(database.habitDao())
        val content = aContentOfEveryShape()

        habits.habits().test {
            assertEquals(emptyList<Any>(), awaitItem())
            dataOperations.importReplacingAll(content)
            assertEquals(content.habits, awaitItem())
        }
    }
}
