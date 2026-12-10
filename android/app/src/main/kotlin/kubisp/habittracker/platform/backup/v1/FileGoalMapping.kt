package kubisp.habittracker.platform.backup.v1

import java.time.Duration
import java.time.LocalDate
import kubisp.habittracker.domain.goal.Goal
import kubisp.habittracker.domain.goal.GoalArchiving
import kubisp.habittracker.domain.goal.GoalId
import kubisp.habittracker.domain.goal.GoalMode
import kubisp.habittracker.domain.goal.GoalTarget
import kubisp.habittracker.domain.goal.PeriodLength

internal fun Goal.toFile(): FileGoal = FileGoal(
    id = id.value.toString(),
    habitId = habitId.toFile(),
    target = target.toFile(),
    periodLength = periodLength.toFile(),
    firstDay = firstDay.toString(),
    mode = mode.toFile(),
    archiving = archiving?.let { FileGoalArchiving(day = it.day.toString(), isWithHabit = it.isWithHabit) },
    createdOn = createdOn.toString()
)

internal fun FileGoal.toDomain(): Goal = Goal(
    id = GoalId(uuidFromFile(id)),
    habitId = habitIdFromFile(habitId),
    target = target.toDomain(),
    periodLength = periodLength.toDomain(),
    firstDay = LocalDate.parse(firstDay),
    mode = mode.toDomain(),
    archiving = archiving?.let { GoalArchiving(day = LocalDate.parse(it.day), isWithHabit = it.isWithHabit) },
    createdOn = LocalDate.parse(createdOn)
)

private fun GoalTarget.toFile(): FileGoalTarget = when (this) {
    is GoalTarget.Binary -> FileGoalTarget.Binary(days = days)
    is GoalTarget.Numeric -> FileGoalTarget.Numeric(value = value.toFile())
    is GoalTarget.Duration -> FileGoalTarget.Duration(lengthSeconds = length.seconds)
}

private fun FileGoalTarget.toDomain(): GoalTarget = when (this) {
    is FileGoalTarget.Binary -> GoalTarget.Binary(days)
    is FileGoalTarget.Numeric -> GoalTarget.Numeric(exactDecimalFromFile(value))
    is FileGoalTarget.Duration -> GoalTarget.Duration(Duration.ofSeconds(lengthSeconds))
}

private fun PeriodLength.toFile(): FilePeriodLength = when (this) {
    PeriodLength.DAY -> FilePeriodLength.DAY
    PeriodLength.WEEK -> FilePeriodLength.WEEK
    PeriodLength.MONTH -> FilePeriodLength.MONTH
    PeriodLength.QUARTER -> FilePeriodLength.QUARTER
    PeriodLength.YEAR -> FilePeriodLength.YEAR
}

private fun FilePeriodLength.toDomain(): PeriodLength = when (this) {
    FilePeriodLength.DAY -> PeriodLength.DAY
    FilePeriodLength.WEEK -> PeriodLength.WEEK
    FilePeriodLength.MONTH -> PeriodLength.MONTH
    FilePeriodLength.QUARTER -> PeriodLength.QUARTER
    FilePeriodLength.YEAR -> PeriodLength.YEAR
}

private fun GoalMode.toFile(): FileGoalMode = when (this) {
    GoalMode.Repeat -> FileGoalMode.Repeat
    is GoalMode.ForPeriods -> FileGoalMode.ForPeriods(count = count)
}

private fun FileGoalMode.toDomain(): GoalMode = when (this) {
    FileGoalMode.Repeat -> GoalMode.Repeat
    is FileGoalMode.ForPeriods -> GoalMode.ForPeriods(count)
}
