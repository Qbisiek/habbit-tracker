package kubisp.habittracker.domain.backup

import java.time.Duration
import java.time.Instant
import java.util.UUID
import kubisp.habittracker.domain.backup.ImportFileProblem.BINARY_ENTRIES_ON_SAME_DAY
import kubisp.habittracker.domain.backup.ImportFileProblem.CUSTOM_UNIT_EMPTY
import kubisp.habittracker.domain.backup.ImportFileProblem.DUPLICATE_ENTRY_ID
import kubisp.habittracker.domain.backup.ImportFileProblem.DUPLICATE_GOAL_ID
import kubisp.habittracker.domain.backup.ImportFileProblem.DUPLICATE_HABIT_ID
import kubisp.habittracker.domain.backup.ImportFileProblem.DURATION_LENGTH_NOT_ABOVE_ZERO
import kubisp.habittracker.domain.backup.ImportFileProblem.ENTRY_NOT_MATCHING_HABIT
import kubisp.habittracker.domain.backup.ImportFileProblem.ENTRY_OF_MISSING_HABIT
import kubisp.habittracker.domain.backup.ImportFileProblem.GOAL_OF_MISSING_HABIT
import kubisp.habittracker.domain.backup.ImportFileProblem.GOAL_TARGET_NOT_MATCHING_HABIT
import kubisp.habittracker.domain.backup.ImportFileProblem.HABIT_NAME_EMPTY
import kubisp.habittracker.domain.backup.ImportFileProblem.NUMERIC_VALUE_NOT_ABOVE_ZERO
import kubisp.habittracker.domain.backup.ImportFileProblem.PLUS_STEP_NOT_ABOVE_ZERO
import kubisp.habittracker.domain.backup.ImportFileProblem.SEVERAL_TIMERS_OF_HABIT
import kubisp.habittracker.domain.backup.ImportFileProblem.TIMER_OF_ARCHIVED_HABIT
import kubisp.habittracker.domain.backup.ImportFileProblem.TIMER_OF_MISSING_HABIT
import kubisp.habittracker.domain.backup.ImportFileProblem.TIMER_OF_NOT_DURATION_HABIT
import kubisp.habittracker.domain.entry.Entry
import kubisp.habittracker.domain.entry.EntryId
import kubisp.habittracker.domain.entry.WARSAW
import kubisp.habittracker.domain.entry.nov
import kubisp.habittracker.domain.fake.aBinaryEntry
import kubisp.habittracker.domain.fake.aDurationEntry
import kubisp.habittracker.domain.fake.aGoal
import kubisp.habittracker.domain.fake.aHabit
import kubisp.habittracker.domain.fake.aNumericEntry
import kubisp.habittracker.domain.fake.aNumericMeasurement
import kubisp.habittracker.domain.fake.aRunningTimer
import kubisp.habittracker.domain.fake.decimal
import kubisp.habittracker.domain.goal.Goal
import kubisp.habittracker.domain.goal.GoalArchiving
import kubisp.habittracker.domain.goal.GoalId
import kubisp.habittracker.domain.goal.GoalTarget
import kubisp.habittracker.domain.habit.Habit
import kubisp.habittracker.domain.habit.HabitId
import kubisp.habittracker.domain.habit.Measurement
import kubisp.habittracker.domain.habit.NumericUnit
import kubisp.habittracker.domain.timer.RunningTimer
import org.junit.Assert.assertEquals
import org.junit.Test

class ImportFileRulesTest {
    private val water = aHabit(name = "Water", measurement = aNumericMeasurement())
    private val meditation = aHabit(name = "Meditation", measurement = Measurement.Binary)
    private val reading = aHabit(name = "Reading", measurement = Measurement.Duration)

    @Test
    fun `BHV-IMPORT-R4 a file with habits of all three types, their entries, goals and a running timer is valid`() {
        val data = DataSnapshot(
            habits = listOf(water, meditation, reading),
            goals = listOf(
                aGoal(water.id, target = GoalTarget.Numeric(decimal("2"))),
                aGoal(meditation.id, target = GoalTarget.Binary(3), archiving = GoalArchiving(nov(9), false)),
                aGoal(reading.id, target = GoalTarget.Duration(Duration.ofMinutes(30)))
            ),
            entries = listOf(
                aNumericEntry(water.id, value = decimal("0.001")),
                aNumericEntry(water.id, dateTime = nov(10, 12, 0)),
                aBinaryEntry(meditation.id, date = nov(9)),
                aBinaryEntry(meditation.id, date = nov(10)),
                aDurationEntry(reading.id, length = Duration.ofSeconds(1))
            ),
            runningTimers = listOf(aRunningTimer(reading.id))
        )

        val problems = importFileProblems(data)

        assertEquals(emptySet<ImportFileProblem>(), problems)
    }

    @Test
    fun `BHV-IMPORT-1 a numeric entry of a binary habit is rejected`() {
        val data = snapshot(entries = listOf(aNumericEntry(meditation.id, value = decimal("3"))))

        val problems = importFileProblems(data)

        assertEquals(setOf(ENTRY_NOT_MATCHING_HABIT), problems)
    }

    @Test
    fun `BHV-IMPORT-R4 a binary or a duration entry of a numeric habit is rejected`() {
        val binary = snapshot(entries = listOf(aBinaryEntry(water.id)))
        val duration = snapshot(entries = listOf(aDurationEntry(water.id)))

        assertEquals(setOf(ENTRY_NOT_MATCHING_HABIT), importFileProblems(binary))
        assertEquals(setOf(ENTRY_NOT_MATCHING_HABIT), importFileProblems(duration))
    }

    @Test
    fun `BHV-IMPORT-2a a negative numeric value is rejected`() {
        val data = snapshot(entries = listOf(aNumericEntry(water.id, value = decimal("-1"))))

        val problems = importFileProblems(data)

        assertEquals(setOf(NUMERIC_VALUE_NOT_ABOVE_ZERO), problems)
    }

    @Test
    fun `BHV-IMPORT-R4 a numeric value that is 0 after rounding to 3 decimal places is rejected`() {
        val data = snapshot(entries = listOf(aNumericEntry(water.id, value = decimal("0.0004"))))

        val problems = importFileProblems(data)

        assertEquals(setOf(NUMERIC_VALUE_NOT_ABOVE_ZERO), problems)
    }

    @Test
    fun `BHV-IMPORT-13 a duration entry whose length is not above 0 is rejected`() {
        val zero = snapshot(entries = listOf(aDurationEntry(reading.id, length = Duration.ZERO)))
        val negative = snapshot(entries = listOf(aDurationEntry(reading.id, length = Duration.ofSeconds(-60))))

        assertEquals(setOf(DURATION_LENGTH_NOT_ABOVE_ZERO), importFileProblems(zero))
        assertEquals(setOf(DURATION_LENGTH_NOT_ABOVE_ZERO), importFileProblems(negative))
    }

    @Test
    fun `BHV-IMPORT-3a a running timer of a numeric habit is rejected`() {
        val data = snapshot(runningTimers = listOf(aRunningTimer(water.id)))

        val problems = importFileProblems(data)

        assertEquals(setOf(TIMER_OF_NOT_DURATION_HABIT), problems)
    }

    @Test
    fun `BHV-IMPORT-3b a running timer of an archived duration habit is rejected`() {
        val archived = aHabit(name = "Piano", measurement = Measurement.Duration, archivedOn = nov(9))
        val data = snapshot(habits = listOf(archived), runningTimers = listOf(aRunningTimer(archived.id)))

        val problems = importFileProblems(data)

        assertEquals(setOf(TIMER_OF_ARCHIVED_HABIT), problems)
    }

    @Test
    fun `BHV-IMPORT-R4 two running timers of one habit are rejected`() {
        val data = snapshot(
            runningTimers = listOf(
                aRunningTimer(reading.id, start = Instant.parse("2026-11-10T18:00:00Z")),
                aRunningTimer(reading.id, start = Instant.parse("2026-11-10T19:00:00Z"))
            )
        )

        val problems = importFileProblems(data)

        assertEquals(setOf(SEVERAL_TIMERS_OF_HABIT), problems)
    }

    @Test
    fun `BHV-IMPORT-4a an entry of a habit that is not in the file is rejected`() {
        val data = snapshot(entries = listOf(aNumericEntry(HabitId(UUID.randomUUID()))))

        val problems = importFileProblems(data)

        assertEquals(setOf(ENTRY_OF_MISSING_HABIT), problems)
    }

    @Test
    fun `BHV-IMPORT-4b a goal of a habit that is not in the file is rejected`() {
        val data = snapshot(goals = listOf(aGoal(HabitId(UUID.randomUUID()))))

        val problems = importFileProblems(data)

        assertEquals(setOf(GOAL_OF_MISSING_HABIT), problems)
    }

    @Test
    fun `BHV-IMPORT-4b a running timer of a habit that is not in the file is rejected`() {
        val data = snapshot(runningTimers = listOf(aRunningTimer(HabitId(UUID.randomUUID()))))

        val problems = importFileProblems(data)

        assertEquals(setOf(TIMER_OF_MISSING_HABIT), problems)
    }

    @Test
    fun `BHV-IMPORT-7 two entries of one binary habit on the same day are rejected`() {
        val data = snapshot(
            entries = listOf(aBinaryEntry(meditation.id, date = nov(10)), aBinaryEntry(meditation.id, date = nov(10)))
        )

        val problems = importFileProblems(data)

        assertEquals(setOf(BINARY_ENTRIES_ON_SAME_DAY), problems)
    }

    @Test
    fun `BHV-IMPORT-R4 entries of two binary habits on the same day are valid`() {
        val yoga = aHabit(name = "Yoga", measurement = Measurement.Binary)
        val data = snapshot(
            habits = listOf(meditation, yoga),
            entries = listOf(aBinaryEntry(meditation.id, date = nov(10)), aBinaryEntry(yoga.id, date = nov(10)))
        )

        val problems = importFileProblems(data)

        assertEquals(emptySet<ImportFileProblem>(), problems)
    }

    @Test
    fun `BHV-IMPORT-16 a numeric entry later than now is accepted`() {
        val data = snapshot(entries = listOf(aNumericEntry(water.id, dateTime = nov(12, 8, 30))))

        val problems = importFileProblems(data)

        assertEquals(emptySet<ImportFileProblem>(), problems)
    }

    @Test
    fun `BHV-IMPORT-18 a duration entry whose start is later than now is accepted`() {
        val start = nov(11, 22, 0).atZone(WARSAW).toInstant()
        val data = snapshot(entries = listOf(aDurationEntry(reading.id, start = start)))

        val problems = importFileProblems(data)

        assertEquals(emptySet<ImportFileProblem>(), problems)
    }

    @Test
    fun `BHV-IMPORT-R4 a habit with a blank name is rejected`() {
        val data = snapshot(habits = listOf(aHabit(name = "  ")))

        val problems = importFileProblems(data)

        assertEquals(setOf(HABIT_NAME_EMPTY), problems)
    }

    @Test
    fun `BHV-IMPORT-R4 a numeric habit with a blank custom unit is rejected`() {
        val habit = aHabit(measurement = aNumericMeasurement(unit = NumericUnit.Custom(" ")))
        val data = snapshot(habits = listOf(habit))

        val problems = importFileProblems(data)

        assertEquals(setOf(CUSTOM_UNIT_EMPTY), problems)
    }

    @Test
    fun `BHV-IMPORT-R4 a numeric habit with a step that is not above 0 is rejected`() {
        val zero = aHabit(measurement = aNumericMeasurement(plusStepSetByUser = decimal("0.0004")))
        val negative = aHabit(measurement = aNumericMeasurement(plusStepSetByUser = decimal("-1")))

        assertEquals(setOf(PLUS_STEP_NOT_ABOVE_ZERO), importFileProblems(snapshot(habits = listOf(zero))))
        assertEquals(setOf(PLUS_STEP_NOT_ABOVE_ZERO), importFileProblems(snapshot(habits = listOf(negative))))
    }

    @Test
    fun `BHV-IMPORT-R4 a goal whose target does not match the measurement of its habit is rejected`() {
        val data = snapshot(goals = listOf(aGoal(meditation.id, target = GoalTarget.Numeric(decimal("8")))))

        val problems = importFileProblems(data)

        assertEquals(setOf(GOAL_TARGET_NOT_MATCHING_HABIT), problems)
    }

    @Test
    fun `two habits with the same identity are rejected`() {
        val copy = aHabit(id = water.id, name = "Water again")
        val data = snapshot(habits = listOf(water, copy))

        val problems = importFileProblems(data)

        assertEquals(setOf(DUPLICATE_HABIT_ID), problems)
    }

    @Test
    fun `two goals with the same identity are rejected`() {
        val id = GoalId(UUID.randomUUID())
        val data = snapshot(
            goals = listOf(
                aGoal(water.id, id = id, archiving = GoalArchiving(nov(5), false)),
                aGoal(water.id, id = id)
            )
        )

        val problems = importFileProblems(data)

        assertEquals(setOf(DUPLICATE_GOAL_ID), problems)
    }

    @Test
    fun `two entries with the same identity are rejected, also of different habits`() {
        val id = EntryId(UUID.randomUUID())
        val data = snapshot(entries = listOf(aNumericEntry(water.id, id = id), aBinaryEntry(meditation.id, id = id)))

        val problems = importFileProblems(data)

        assertEquals(setOf(DUPLICATE_ENTRY_ID), problems)
    }

    @Test
    fun `every broken rule is reported`() {
        val data = snapshot(
            entries = listOf(aNumericEntry(meditation.id), aNumericEntry(water.id, value = decimal("0"))),
            runningTimers = listOf(aRunningTimer(water.id))
        )

        val problems = importFileProblems(data)

        assertEquals(
            setOf(ENTRY_NOT_MATCHING_HABIT, NUMERIC_VALUE_NOT_ABOVE_ZERO, TIMER_OF_NOT_DURATION_HABIT),
            problems
        )
    }

    private fun snapshot(
        habits: List<Habit> = listOf(water, meditation, reading),
        goals: List<Goal> = emptyList(),
        entries: List<Entry> = emptyList(),
        runningTimers: List<RunningTimer> = emptyList()
    ): DataSnapshot = DataSnapshot(habits = habits, goals = goals, entries = entries, runningTimers = runningTimers)
}
