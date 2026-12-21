package kubisp.habittracker.platform.backup

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kubisp.habittracker.domain.backup.DataSnapshot
import kubisp.habittracker.domain.entry.EntryId
import kubisp.habittracker.domain.fake.aBinaryEntry
import kubisp.habittracker.domain.fake.aDurationEntry
import kubisp.habittracker.domain.fake.aGoal
import kubisp.habittracker.domain.fake.aHabit
import kubisp.habittracker.domain.fake.aNumericEntry
import kubisp.habittracker.domain.fake.aNumericMeasurement
import kubisp.habittracker.domain.fake.decimal
import kubisp.habittracker.domain.goal.GoalArchiving
import kubisp.habittracker.domain.goal.GoalId
import kubisp.habittracker.domain.goal.GoalMode
import kubisp.habittracker.domain.goal.GoalTarget
import kubisp.habittracker.domain.goal.PeriodLength
import kubisp.habittracker.domain.habit.BuiltInUnit
import kubisp.habittracker.domain.habit.Direction
import kubisp.habittracker.domain.habit.HabitId
import kubisp.habittracker.domain.habit.Measurement
import kubisp.habittracker.domain.habit.NumericUnit
import kubisp.habittracker.domain.timer.RunningTimer

/** Wed 11 Nov 2026, 21:00 in Warsaw: the time of the sample export. */
val SAMPLE_EXPORTED_AT: Instant = Instant.parse("2026-11-11T20:00:00Z")

/**
 * The data of the sample backup files (`src/test/resources/backup/`), with fixed identities so a file can be compared
 * with them: habits of all three types (one archived), goals of every period length (active, archived, archived with
 * their habit, and for N periods, one of them ended), entries (one after [SAMPLE_EXPORTED_AT]) and a running timer
 * (BHV-EXPORT-1).
 */
fun sampleData(): DataSnapshot {
    val water = aHabit(
        id = habitId(1),
        name = "Water",
        measurement = aNumericMeasurement(NumericUnit.BuiltIn(BuiltInUnit.LITRES), plusStepSetByUser = decimal("0.5")),
        createdAt = LocalDateTime.of(2026, 10, 1, 7, 30, 15)
    )
    val reading = aHabit(
        id = habitId(2),
        name = "Czytanie książek",
        measurement = aNumericMeasurement(NumericUnit.Custom("stron")),
        createdAt = LocalDateTime.of(2026, 10, 5, 20, 0)
    )
    val walk = aHabit(
        id = habitId(3),
        name = "Walk",
        measurement = Measurement.Duration,
        createdAt = LocalDateTime.of(2026, 10, 1, 8, 0)
    )
    val smoking = aHabit(
        id = habitId(4),
        name = "No smoking",
        direction = Direction.QUIT,
        measurement = Measurement.Binary,
        createdAt = LocalDateTime.of(2026, 10, 10, 9, 0)
    )
    val guitar = aHabit(
        id = habitId(5),
        name = "Guitar",
        measurement = Measurement.Duration,
        createdAt = LocalDateTime.of(2026, 9, 1, 18, 0),
        archivedOn = LocalDate.of(2026, 11, 9)
    )
    val steps = aHabit(
        id = habitId(6),
        name = "Steps",
        measurement = aNumericMeasurement(NumericUnit.BuiltIn(BuiltInUnit.STEPS)),
        createdAt = LocalDateTime.of(2026, 10, 15, 6, 45)
    )
    return DataSnapshot(
        habits = listOf(water, reading, walk, smoking, guitar, steps),
        goals = listOf(
            aGoal(
                water.id,
                id = goalId(1),
                target = GoalTarget.Numeric(decimal("2")),
                firstDay = LocalDate.of(2026, 10, 1),
                archiving = GoalArchiving(LocalDate.of(2026, 10, 31), isWithHabit = false),
                createdOn = LocalDate.of(2026, 10, 1)
            ),
            aGoal(
                water.id,
                id = goalId(2),
                target = GoalTarget.Numeric(decimal("2.5")),
                firstDay = LocalDate.of(2026, 11, 1),
                createdOn = LocalDate.of(2026, 11, 1)
            ),
            // Two weeks from Mon 12 Oct: ended on 25 Oct, before the export, and not archived (`docs/DESIGN.md` 4.3).
            aGoal(
                reading.id,
                id = goalId(3),
                target = GoalTarget.Numeric(decimal("50")),
                periodLength = PeriodLength.WEEK,
                firstDay = LocalDate.of(2026, 10, 12),
                mode = GoalMode.ForPeriods(2),
                createdOn = LocalDate.of(2026, 10, 12)
            ),
            aGoal(
                reading.id,
                id = goalId(4),
                target = GoalTarget.Numeric(decimal("200")),
                periodLength = PeriodLength.MONTH,
                firstDay = LocalDate.of(2026, 11, 1),
                mode = GoalMode.ForPeriods(3),
                createdOn = LocalDate.of(2026, 10, 30)
            ),
            aGoal(
                walk.id,
                id = goalId(5),
                target = GoalTarget.Duration(Duration.ofHours(5)),
                periodLength = PeriodLength.MONTH,
                firstDay = LocalDate.of(2026, 10, 1),
                createdOn = LocalDate.of(2026, 10, 1)
            ),
            aGoal(
                smoking.id,
                id = goalId(6),
                target = GoalTarget.Binary(3),
                periodLength = PeriodLength.WEEK,
                firstDay = LocalDate.of(2026, 11, 2),
                createdOn = LocalDate.of(2026, 11, 2)
            ),
            aGoal(
                guitar.id,
                id = goalId(7),
                target = GoalTarget.Duration(Duration.ofMinutes(90)),
                periodLength = PeriodLength.QUARTER,
                firstDay = LocalDate.of(2026, 10, 1),
                archiving = GoalArchiving(LocalDate.of(2026, 11, 9), isWithHabit = true),
                createdOn = LocalDate.of(2026, 9, 1)
            ),
            aGoal(
                steps.id,
                id = goalId(8),
                target = GoalTarget.Numeric(decimal("3000000")),
                periodLength = PeriodLength.YEAR,
                firstDay = LocalDate.of(2026, 1, 1),
                createdOn = LocalDate.of(2026, 10, 15)
            )
        ),
        entries = listOf(
            aNumericEntry(water.id, entryId(1), decimal("0.25"), LocalDateTime.of(2026, 11, 10, 8, 5)),
            aNumericEntry(reading.id, entryId(2), decimal("12"), LocalDateTime.of(2026, 11, 10, 21, 30)),
            aDurationEntry(walk.id, entryId(3), Instant.parse("2026-11-09T22:40:00Z"), Duration.ofMinutes(50)),
            aBinaryEntry(smoking.id, entryId(4), LocalDate.of(2026, 11, 10)),
            aDurationEntry(guitar.id, entryId(5), Instant.parse("2026-11-08T17:00:00Z"), Duration.ofMinutes(30)),
            // After the day of the export (BHV-ENTRY-R3).
            aNumericEntry(water.id, entryId(6), decimal("1.5"), LocalDateTime.of(2026, 11, 13, 9, 0)),
            aNumericEntry(steps.id, entryId(7), decimal("8250"), LocalDateTime.of(2026, 11, 11, 20, 15))
        ),
        runningTimers = listOf(RunningTimer(walk.id, Instant.parse("2026-11-11T19:45:12.345678901Z")))
    )
}

private fun habitId(number: Int) = HabitId(sampleUuid(prefix = "1", number))

private fun goalId(number: Int) = GoalId(sampleUuid(prefix = "2", number))

private fun entryId(number: Int) = EntryId(sampleUuid(prefix = "3", number))

private fun sampleUuid(prefix: String, number: Int): UUID =
    UUID.fromString("${prefix.repeat(8)}-0000-4000-8000-${number.toString().padStart(12, '0')}")
