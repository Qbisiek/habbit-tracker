package kubisp.habittracker.persistence.goal

import java.time.Duration
import java.time.LocalDate
import java.util.UUID
import kubisp.habittracker.domain.goal.Goal
import kubisp.habittracker.domain.goal.GoalArchiving
import kubisp.habittracker.domain.goal.GoalId
import kubisp.habittracker.domain.goal.GoalMode
import kubisp.habittracker.domain.goal.GoalTarget
import kubisp.habittracker.domain.goal.PeriodLength
import kubisp.habittracker.domain.habit.HabitId
import kubisp.habittracker.persistence.NOT_YET_ADDED
import kubisp.habittracker.persistence.exactDecimalFromStored
import kubisp.habittracker.persistence.toStored

// Stored codes are fixed strings, not class or enum names, so renaming a Kotlin name does not change stored data.
private const val BINARY = "binary"
private const val NUMERIC = "numeric"
private const val DURATION = "duration"

private val periodLengthCodes = mapOf(
    PeriodLength.DAY to "day",
    PeriodLength.WEEK to "week",
    PeriodLength.MONTH to "month",
    PeriodLength.QUARTER to "quarter",
    PeriodLength.YEAR to "year"
)

fun Goal.toRow(addedOrder: Long = NOT_YET_ADDED): GoalRow = GoalRow(
    addedOrder = addedOrder,
    id = id.value.toString(),
    habitId = habitId.value.toString(),
    targetType = target.typeToStored(),
    target = target.valueToStored(),
    periodLength = periodLengthCodes.getValue(periodLength),
    firstDay = firstDay.toString(),
    periodCount = (mode as? GoalMode.ForPeriods)?.count,
    archivedOn = archiving?.day?.toString(),
    isArchivedWithHabit = archiving?.isWithHabit ?: false,
    createdOn = createdOn.toString()
)

fun GoalRow.toDomain(): Goal = Goal(
    id = GoalId(UUID.fromString(id)),
    habitId = HabitId(UUID.fromString(habitId)),
    target = target(),
    periodLength = periodLengthFromStored(periodLength),
    firstDay = LocalDate.parse(firstDay),
    mode = periodCount?.let(GoalMode::ForPeriods) ?: GoalMode.Repeat,
    archiving = archivedOn?.let { GoalArchiving(LocalDate.parse(it), isArchivedWithHabit) },
    createdOn = LocalDate.parse(createdOn)
)

private fun GoalTarget.typeToStored(): String = when (this) {
    is GoalTarget.Binary -> BINARY
    is GoalTarget.Numeric -> NUMERIC
    is GoalTarget.Duration -> DURATION
}

private fun GoalTarget.valueToStored(): String = when (this) {
    is GoalTarget.Binary -> days.toString()
    is GoalTarget.Numeric -> value.toStored()
    is GoalTarget.Duration -> length.seconds.toString()
}

private fun GoalRow.target(): GoalTarget = when (targetType) {
    BINARY -> GoalTarget.Binary(target.toInt())
    NUMERIC -> GoalTarget.Numeric(exactDecimalFromStored(target))
    DURATION -> GoalTarget.Duration(Duration.ofSeconds(target.toLong()))
    else -> error("Unknown stored goal target type: $targetType")
}

private fun periodLengthFromStored(stored: String): PeriodLength =
    periodLengthCodes.entries.find { it.value == stored }?.key ?: error("Unknown stored period length: $stored")
