package kubisp.habittracker.persistence

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import kubisp.habittracker.domain.backup.DataSnapshot
import kubisp.habittracker.domain.fake.aBinaryEntry
import kubisp.habittracker.domain.fake.aDurationEntry
import kubisp.habittracker.domain.fake.aGoal
import kubisp.habittracker.domain.fake.aHabit
import kubisp.habittracker.domain.fake.aNumericEntry
import kubisp.habittracker.domain.fake.aNumericMeasurement
import kubisp.habittracker.domain.fake.aRunningTimer
import kubisp.habittracker.domain.fake.decimal
import kubisp.habittracker.domain.goal.GoalArchiving
import kubisp.habittracker.domain.goal.GoalMode
import kubisp.habittracker.domain.goal.GoalTarget
import kubisp.habittracker.domain.goal.PeriodLength
import kubisp.habittracker.domain.habit.Direction
import kubisp.habittracker.domain.habit.Measurement
import kubisp.habittracker.domain.habit.NumericUnit

/**
 * Data with every measurement type, goal target, goal mode, period length, archiving and entry shape, and a running
 * timer started at a fraction of a second; the entries of different habits are interleaved in the order of addition.
 */
fun aContentOfEveryShape(): DataSnapshot {
    val water = aHabit(name = "Water", measurement = aNumericMeasurement(plusStepSetByUser = decimal("0.125")))
    val reading = aHabit(name = "Reading", measurement = Measurement.Duration)
    val sweets = aHabit(
        name = "Sweets",
        direction = Direction.QUIT,
        measurement = Measurement.Binary,
        createdAt = LocalDateTime.of(2026, 10, 2, 21, 4, 59),
        archivedOn = LocalDate.of(2026, 11, 20)
    )
    val bars = aHabit(name = "Bars", measurement = aNumericMeasurement(unit = NumericUnit.Custom("bars")))
    return DataSnapshot(
        habits = listOf(water, reading, sweets, bars),
        goals = listOf(
            aGoal(
                water.id,
                target = GoalTarget.Numeric(decimal("1.5")),
                archiving = GoalArchiving(LocalDate.of(2026, 11, 3), isWithHabit = false)
            ),
            aGoal(
                reading.id,
                target = GoalTarget.Duration(Duration.ofMinutes(90)),
                periodLength = PeriodLength.WEEK,
                firstDay = LocalDate.of(2026, 11, 2),
                mode = GoalMode.ForPeriods(4)
            ),
            aGoal(
                sweets.id,
                target = GoalTarget.Binary(3),
                periodLength = PeriodLength.MONTH,
                archiving = GoalArchiving(LocalDate.of(2026, 11, 20), isWithHabit = true),
                createdOn = LocalDate.of(2026, 10, 2)
            ),
            aGoal(water.id, periodLength = PeriodLength.QUARTER, firstDay = LocalDate.of(2026, 10, 1)),
            aGoal(
                bars.id,
                periodLength = PeriodLength.YEAR,
                firstDay = LocalDate.of(2026, 1, 1),
                mode = GoalMode.ForPeriods(1)
            )
        ),
        entries = listOf(
            aNumericEntry(water.id, value = decimal("0.25"), dateTime = LocalDateTime.of(2026, 11, 10, 7, 5, 9)),
            aDurationEntry(
                reading.id,
                start = Instant.parse("2026-11-10T22:30:07Z"),
                length = Duration.ofSeconds(3001)
            ),
            aBinaryEntry(sweets.id, date = LocalDate.of(2026, 11, 9)),
            aNumericEntry(water.id, value = decimal("1234567.891"), dateTime = LocalDateTime.of(2027, 1, 1, 0, 0)),
            aNumericEntry(bars.id)
        ),
        runningTimers = listOf(aRunningTimer(reading.id, start = Instant.parse("2026-11-11T18:00:00.123456789Z")))
    )
}
