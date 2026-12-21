package kubisp.habittracker.domain.backup

import java.time.Instant
import kubisp.habittracker.domain.entry.nov
import kubisp.habittracker.domain.fake.aHabit
import kubisp.habittracker.domain.fake.aNumericEntry
import kubisp.habittracker.domain.fake.aRunningTimer
import kubisp.habittracker.domain.habit.Habit
import kubisp.habittracker.domain.habit.Measurement
import org.junit.Assert.assertEquals
import org.junit.Test

class ImportSummaryTest {
    private val exportedAt = Instant.parse("2026-11-10T19:30:00Z")

    @Test
    fun `BHV-IMPORT-R2 the summary has the export date and the number of habits and entries`() {
        val water = aHabit(name = "Water")
        val reading = aHabit(name = "Reading", measurement = Measurement.Duration)
        val data = DataSnapshot(
            habits = listOf(water, reading),
            goals = emptyList(),
            entries = listOf(aNumericEntry(water.id), aNumericEntry(water.id), aNumericEntry(water.id)),
            runningTimers = listOf(aRunningTimer(reading.id))
        )

        val summary = importSummaryOf(exportedAt, data, existingHabits = emptyList())

        assertEquals(ImportSummary(exportedAt, habitCount = 2, entryCount = 3, sameNameHabitCount = 0), summary)
    }

    @Test
    fun `BHV-IMPORT-15 habits with the same name are counted ignoring case and spaces at the ends`() {
        val existing = listOf(aHabit(name = "Reading"), aHabit(name = "Water"))
        val data = fileWith(aHabit(name = "reading "), aHabit(name = "Sport"), aHabit(name = "Water"))

        val summary = importSummaryOf(exportedAt, data, existing)

        assertEquals(2, summary.sameNameHabitCount)
    }

    @Test
    fun `BHV-IMPORT-R2 an archived habit of the app counts as an existing name`() {
        val existing = listOf(aHabit(name = "Piano", archivedOn = nov(9)))
        val data = fileWith(aHabit(name = "Piano"))

        val summary = importSummaryOf(exportedAt, data, existing)

        assertEquals(1, summary.sameNameHabitCount)
    }

    @Test
    fun `BHV-IMPORT-R2 every habit of the file with an existing name is counted`() {
        val existing = listOf(aHabit(name = "Water"))
        val data = fileWith(aHabit(name = "Water"), aHabit(name = "WATER"))

        val summary = importSummaryOf(exportedAt, data, existing)

        assertEquals(2, summary.sameNameHabitCount)
    }

    private fun fileWith(vararg habits: Habit): DataSnapshot =
        DataSnapshot(habits = habits.toList(), goals = emptyList(), entries = emptyList(), runningTimers = emptyList())
}
