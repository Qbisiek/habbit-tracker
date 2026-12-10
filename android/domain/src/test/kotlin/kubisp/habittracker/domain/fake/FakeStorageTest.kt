package kubisp.habittracker.domain.fake

import app.cash.turbine.test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kubisp.habittracker.domain.backup.DataSnapshot
import kubisp.habittracker.domain.goal.GoalArchiving
import kubisp.habittracker.domain.habit.Measurement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeStorageTest {
    private val storage = FakeStorage()
    private val warsaw = ZoneId.of("Europe/Warsaw")
    private val london = ZoneId.of("Europe/London")

    @Test
    fun `habits come in the order of addition, archived ones too`() = runTest {
        val water = aHabit(name = "Water")
        val archived = aHabit(name = "Apples", archivedOn = LocalDate.of(2026, 11, 5))
        storage.saveHabit(water)
        storage.saveHabit(archived)

        val habits = storage.habits().first()

        assertEquals(listOf(water, archived), habits)
    }

    @Test
    fun `saving a stored habit replaces it and keeps its place in the order`() = runTest {
        val water = aHabit(name = "Water")
        val walk = aHabit(name = "Walk")
        storage.saveHabit(water)
        storage.saveHabit(walk)

        storage.saveHabit(water.copy(name = "Tea"))

        assertEquals(listOf(water.copy(name = "Tea"), walk), storage.habits().first())
    }

    @Test
    fun `a habit is read by its identity and is null before it is saved`() = runTest {
        val water = aHabit()

        storage.habit(water.id).test {
            assertNull(awaitItem())
            storage.saveHabit(water)
            assertEquals(water, awaitItem())
        }
    }

    @Test
    fun `entries are read by the days of a range, only of the given habit`() = runTest {
        val water = aHabit()
        val walk = aHabit()
        storage.saveHabit(water)
        storage.saveHabit(walk)
        val beforeRange = aNumericEntry(water.id, dateTime = LocalDateTime.of(2026, 11, 9, 23, 59, 59))
        val firstDay = aNumericEntry(water.id, dateTime = LocalDateTime.of(2026, 11, 10, 0, 0))
        val lastDay = aNumericEntry(water.id, dateTime = LocalDateTime.of(2026, 11, 11, 23, 59, 59))
        val afterRange = aNumericEntry(water.id, dateTime = LocalDateTime.of(2026, 11, 12, 0, 0))
        val otherHabit = aNumericEntry(walk.id, dateTime = LocalDateTime.of(2026, 11, 10, 12, 0))
        listOf(beforeRange, firstDay, lastDay, afterRange, otherHabit).forEach { storage.add(it) }

        val entries = storage.entriesOverlapping(water.id, days(10, 11), warsaw).first()

        assertEquals(listOf(firstDay, lastDay), entries)
    }

    @Test
    fun `a Binary entry is read on its date`() = runTest {
        val walk = aHabit(measurement = Measurement.Binary)
        storage.saveHabit(walk)
        val before = aBinaryEntry(walk.id, date = LocalDate.of(2026, 11, 9))
        val inRange = aBinaryEntry(walk.id, date = LocalDate.of(2026, 11, 10))
        listOf(before, inRange).forEach { storage.add(it) }

        val entries = storage.entriesOverlapping(walk.id, days(10, 11), warsaw).first()

        assertEquals(listOf(inRange), entries)
    }

    @Test
    fun `a Duration entry across midnight is read on both days of the given time zone`() = runTest {
        val reading = aHabit(measurement = Measurement.Duration)
        storage.saveHabit(reading)
        val acrossMidnight = aDurationEntry(
            reading.id,
            start = ZonedDateTime.of(2026, 11, 10, 23, 30, 0, 0, warsaw).toInstant(),
            length = Duration.ofMinutes(50)
        )
        storage.add(acrossMidnight)

        val onFirstDay = storage.entriesOverlapping(reading.id, days(10, 10), warsaw).first()
        val onSecondDay = storage.entriesOverlapping(reading.id, days(11, 11), warsaw).first()
        val onDayBefore = storage.entriesOverlapping(reading.id, days(9, 9), warsaw).first()
        val onSecondDayInLondon = storage.entriesOverlapping(reading.id, days(11, 11), london).first()

        assertEquals(listOf(acrossMidnight), onFirstDay)
        assertEquals(listOf(acrossMidnight), onSecondDay)
        assertEquals(emptyList<Any>(), onDayBefore)
        assertEquals(emptyList<Any>(), onSecondDayInLondon)
    }

    @Test
    fun `a Duration entry that ends at midnight is not read on the next day`() = runTest {
        val reading = aHabit(measurement = Measurement.Duration)
        storage.saveHabit(reading)
        val endsAtMidnight = aDurationEntry(
            reading.id,
            start = ZonedDateTime.of(2026, 11, 10, 23, 0, 0, 0, warsaw).toInstant(),
            length = Duration.ofHours(1)
        )
        storage.add(endsAtMidnight)

        val entries = storage.entriesOverlapping(reading.id, days(11, 11), warsaw).first()

        assertEquals(emptyList<Any>(), entries)
    }

    @Test
    fun `a read of entries emits again after a write`() = runTest {
        val water = aHabit()
        storage.saveHabit(water)
        val entry = aNumericEntry(water.id)

        storage.entriesOverlapping(water.id, days(10, 10), warsaw).test {
            assertEquals(emptyList<Any>(), awaitItem())
            storage.add(entry)
            assertEquals(listOf(entry), awaitItem())
        }
    }

    @Test
    fun `an edit replaces the entry with the same identity, a delete removes it`() = runTest {
        val water = aHabit()
        storage.saveHabit(water)
        val edited = aNumericEntry(water.id)
        val deleted = aNumericEntry(water.id)
        storage.add(edited)
        storage.add(deleted)

        storage.edit(edited.copy(value = decimal("2.5")))
        storage.delete(deleted.id)

        assertEquals(
            listOf(edited.copy(value = decimal("2.5"))),
            storage.entriesOverlapping(water.id, days(10, 10), warsaw).first()
        )
    }

    @Test
    fun `an edit or a delete of an unknown entry changes nothing`() = runTest {
        val water = aHabit()
        storage.saveHabit(water)
        val stored = aNumericEntry(water.id)
        storage.add(stored)

        storage.edit(aNumericEntry(water.id, value = decimal("5")))
        storage.delete(aNumericEntry(water.id).id)

        assertEquals(listOf(stored), storage.entriesOverlapping(water.id, days(10, 10), warsaw).first())
    }

    @Test
    fun `an entry of an unknown habit or with a stored identity is rejected`() = runTest {
        val water = aHabit()
        storage.saveHabit(water)
        val stored = aNumericEntry(water.id)
        storage.add(stored)

        val unknownHabit = runCatching { storage.add(aNumericEntry(aHabit().id)) }.exceptionOrNull()
        val storedIdentity = runCatching { storage.add(stored.copy(value = decimal("3"))) }.exceptionOrNull()

        assertTrue("$unknownHabit", unknownHabit is IllegalArgumentException)
        assertTrue("$storedIdentity", storedIdentity is IllegalArgumentException)
    }

    @Test
    fun `the export snapshot of an empty storage is empty`() = runTest {
        val snapshot = storage.readExportSnapshot()

        assertEquals(DataSnapshot(emptyList(), emptyList(), emptyList(), emptyList()), snapshot)
    }

    @Test
    fun `Replace all deletes the stored data and the snapshot then holds the content in its order`() = runTest {
        val old = aHabit(name = "Old")
        storage.saveHabit(old)
        storage.add(aNumericEntry(old.id))
        val content = aContent()

        storage.importReplacingAll(content)

        assertEquals(content, storage.readExportSnapshot())
        assertEquals(content.habits, storage.habits().first())
    }

    @Test
    fun `Add to existing adds the content after the stored data and keeps them`() = runTest {
        val stored = aHabit(name = "Stored")
        val storedEntry = aNumericEntry(stored.id)
        storage.saveHabit(stored)
        storage.add(storedEntry)
        val content = aContent()

        storage.importAddingToExisting(content)

        val snapshot = storage.readExportSnapshot()
        assertEquals(listOf(stored) + content.habits, snapshot.habits)
        assertEquals(content.goals, snapshot.goals)
        assertEquals(listOf(storedEntry) + content.entries, snapshot.entries)
        assertEquals(content.runningTimers, snapshot.runningTimers)
    }

    @Test
    fun `BHV-IMPORT-R3 an import with an identity that is already stored changes nothing`() = runTest {
        val stored = aHabit(name = "Stored")
        storage.saveHabit(stored)
        val before = storage.readExportSnapshot()
        val content = aContent().let { it.copy(habits = it.habits + stored) }

        val failure = runCatching { storage.importAddingToExisting(content) }.exceptionOrNull()

        assertTrue("$failure", failure is IllegalArgumentException)
        assertEquals(before, storage.readExportSnapshot())
    }

    @Test
    fun `BHV-IMPORT-R3 an import with an entry of an unknown habit changes nothing`() = runTest {
        val stored = aHabit(name = "Stored")
        storage.saveHabit(stored)
        val before = storage.readExportSnapshot()
        val content = aContent().let { it.copy(entries = it.entries + aNumericEntry(aHabit().id)) }

        val failure = runCatching { storage.importReplacingAll(content) }.exceptionOrNull()

        assertTrue("$failure", failure is IllegalArgumentException)
        assertEquals(before, storage.readExportSnapshot())
    }

    private fun aContent(): DataSnapshot {
        val water = aHabit(name = "Water")
        val reading = aHabit(name = "Reading", measurement = Measurement.Duration)
        val walk = aHabit(name = "Walk", measurement = Measurement.Binary)
        return DataSnapshot(
            habits = listOf(water, reading, walk),
            goals = listOf(
                aGoal(water.id, archiving = GoalArchiving(LocalDate.of(2026, 11, 5), isWithHabit = false)),
                aGoal(water.id)
            ),
            entries = listOf(aBinaryEntry(walk.id), aNumericEntry(water.id), aDurationEntry(reading.id)),
            runningTimers = listOf(aRunningTimer(reading.id))
        )
    }

    private fun days(first: Int, last: Int) = LocalDate.of(2026, 11, first)..LocalDate.of(2026, 11, last)
}
