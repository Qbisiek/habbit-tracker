package kubisp.habittracker.domain.fake

import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kubisp.habittracker.domain.decimal.ExactDecimal
import kubisp.habittracker.domain.entry.Entry
import kubisp.habittracker.domain.entry.EntryId
import kubisp.habittracker.domain.goal.Goal
import kubisp.habittracker.domain.goal.GoalArchiving
import kubisp.habittracker.domain.goal.GoalId
import kubisp.habittracker.domain.goal.GoalMode
import kubisp.habittracker.domain.goal.GoalTarget
import kubisp.habittracker.domain.goal.PeriodLength
import kubisp.habittracker.domain.habit.BuiltInUnit
import kubisp.habittracker.domain.habit.Direction
import kubisp.habittracker.domain.habit.Habit
import kubisp.habittracker.domain.habit.HabitId
import kubisp.habittracker.domain.habit.Measurement
import kubisp.habittracker.domain.habit.NumericUnit
import kubisp.habittracker.domain.timer.RunningTimer

fun decimal(value: String): ExactDecimal = ExactDecimal.of(BigDecimal(value))

fun aNumericMeasurement(
    unit: NumericUnit = NumericUnit.BuiltIn(BuiltInUnit.LITRES),
    plusStepSetByUser: ExactDecimal? = null
): Measurement.Numeric = Measurement.Numeric(unit = unit, plusStepSetByUser = plusStepSetByUser)

fun aHabit(
    id: HabitId = HabitId(UUID.randomUUID()),
    name: String = "Water",
    direction: Direction = Direction.BUILD,
    measurement: Measurement = aNumericMeasurement(),
    createdAt: LocalDateTime = LocalDateTime.of(2026, 11, 1, 8, 0),
    archivedOn: LocalDate? = null
): Habit = Habit(
    id = id,
    name = name,
    direction = direction,
    measurement = measurement,
    createdAt = createdAt,
    archivedOn = archivedOn
)

fun aNumericEntry(
    habitId: HabitId,
    id: EntryId = EntryId(UUID.randomUUID()),
    value: ExactDecimal = decimal("1"),
    dateTime: LocalDateTime = LocalDateTime.of(2026, 11, 10, 12, 0)
): Entry.Numeric = Entry.Numeric(id = id, habitId = habitId, value = value, dateTime = dateTime)

fun aBinaryEntry(
    habitId: HabitId,
    id: EntryId = EntryId(UUID.randomUUID()),
    date: LocalDate = LocalDate.of(2026, 11, 10)
): Entry.Binary = Entry.Binary(id = id, habitId = habitId, date = date)

fun aDurationEntry(
    habitId: HabitId,
    id: EntryId = EntryId(UUID.randomUUID()),
    start: Instant = Instant.parse("2026-11-10T11:00:00Z"),
    length: Duration = Duration.ofMinutes(30)
): Entry.Duration = Entry.Duration(id = id, habitId = habitId, start = start, length = length)

fun aGoal(
    habitId: HabitId,
    id: GoalId = GoalId(UUID.randomUUID()),
    target: GoalTarget = GoalTarget.Numeric(decimal("2")),
    periodLength: PeriodLength = PeriodLength.DAY,
    firstDay: LocalDate = LocalDate.of(2026, 11, 1),
    mode: GoalMode = GoalMode.Repeat,
    archiving: GoalArchiving? = null,
    createdOn: LocalDate = LocalDate.of(2026, 11, 1)
): Goal = Goal(
    id = id,
    habitId = habitId,
    target = target,
    periodLength = periodLength,
    firstDay = firstDay,
    mode = mode,
    archiving = archiving,
    createdOn = createdOn
)

fun aRunningTimer(habitId: HabitId, start: Instant = Instant.parse("2026-11-10T18:00:00.123456789Z")): RunningTimer =
    RunningTimer(habitId = habitId, start = start)
