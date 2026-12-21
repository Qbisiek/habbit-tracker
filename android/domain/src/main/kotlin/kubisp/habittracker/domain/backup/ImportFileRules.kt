package kubisp.habittracker.domain.backup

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
import kubisp.habittracker.domain.decimal.ExactDecimal
import kubisp.habittracker.domain.entry.Entry
import kubisp.habittracker.domain.goal.Goal
import kubisp.habittracker.domain.goal.GoalTarget
import kubisp.habittracker.domain.habit.Habit
import kubisp.habittracker.domain.habit.HabitId
import kubisp.habittracker.domain.habit.Measurement
import kubisp.habittracker.domain.habit.NumericUnit
import kubisp.habittracker.domain.timer.RunningTimer

/**
 * The rules that the content of a backup file breaks (BHV-IMPORT-R4, unique identities; `docs/DESIGN.md` section 7).
 * No rule "not in the future" applies to an import (BHV-ENTRY-R5), so the check needs no clock. The validity of
 * goals (BHV-GOALVAL-R1, first and last days, one active goal) is added in M5 (T5.5); here only the kind of a target
 * is checked against its habit.
 */
internal fun importFileProblems(data: DataSnapshot): Set<ImportFileProblem> {
    val habits = data.habits.associateBy { it.id }
    return identityProblems(data) +
        data.habits.flatMap(::habitProblems) +
        data.entries.flatMap { entryProblems(it, habits[it.habitId]) } +
        binaryDayProblems(data.entries) +
        data.goals.mapNotNull { goalProblem(it, habits[it.habitId]) } +
        timerProblems(data.runningTimers, habits)
}

private fun identityProblems(data: DataSnapshot): Set<ImportFileProblem> = setOfNotNull(
    DUPLICATE_HABIT_ID.takeIf { hasDuplicates(data.habits.map { it.id }) },
    DUPLICATE_GOAL_ID.takeIf { hasDuplicates(data.goals.map { it.id }) },
    DUPLICATE_ENTRY_ID.takeIf { hasDuplicates(data.entries.map { it.id }) }
)

private fun hasDuplicates(ids: List<Any>): Boolean = ids.size != ids.toSet().size

// BHV-HABIT-R1.
private fun habitProblems(habit: Habit): Set<ImportFileProblem> {
    val nameProblem = HABIT_NAME_EMPTY.takeIf { habit.name.isBlank() }
    val measurement = habit.measurement as? Measurement.Numeric ?: return setOfNotNull(nameProblem)
    val unit = measurement.unit
    val stepSetByUser = measurement.plusStepSetByUser
    return setOfNotNull(
        nameProblem,
        CUSTOM_UNIT_EMPTY.takeIf { unit is NumericUnit.Custom && unit.label.isBlank() },
        PLUS_STEP_NOT_ABOVE_ZERO.takeIf { stepSetByUser != null && !isAboveZero(stepSetByUser) }
    )
}

private fun entryProblems(entry: Entry, habit: Habit?): Set<ImportFileProblem> =
    setOfNotNull(entryReferenceProblem(entry, habit), entryValueProblem(entry))

private fun entryReferenceProblem(entry: Entry, habit: Habit?): ImportFileProblem? = when {
    habit == null -> ENTRY_OF_MISSING_HABIT
    !isEntryShapeOf(entry, habit.measurement) -> ENTRY_NOT_MATCHING_HABIT
    else -> null
}

private fun isEntryShapeOf(entry: Entry, measurement: Measurement): Boolean = when (entry) {
    is Entry.Binary -> measurement is Measurement.Binary
    is Entry.Numeric -> measurement is Measurement.Numeric
    is Entry.Duration -> measurement is Measurement.Duration
}

// BHV-ENTRY-R5 without the rules "not in the future", which do not apply to an import (BHV-IMPORT-16, 18).
private fun entryValueProblem(entry: Entry): ImportFileProblem? = when (entry) {
    is Entry.Binary -> null
    is Entry.Numeric -> NUMERIC_VALUE_NOT_ABOVE_ZERO.takeIf { !isAboveZero(entry.value) }
    is Entry.Duration -> DURATION_LENGTH_NOT_ABOVE_ZERO.takeIf { entry.length.isNegative || entry.length.isZero }
}

// BHV-ENTRY-R1: at most one binary entry per habit and day.
private fun binaryDayProblems(entries: List<Entry>): Set<ImportFileProblem> {
    val binaryEntries = entries.filterIsInstance<Entry.Binary>()
    val entriesPerHabitAndDay = binaryEntries.groupingBy { it.habitId to it.date }.eachCount()
    return setOfNotNull(BINARY_ENTRIES_ON_SAME_DAY.takeIf { entriesPerHabitAndDay.values.any { it > 1 } })
}

private fun goalProblem(goal: Goal, habit: Habit?): ImportFileProblem? = when {
    habit == null -> GOAL_OF_MISSING_HABIT
    !isTargetKindOf(goal.target, habit.measurement) -> GOAL_TARGET_NOT_MATCHING_HABIT
    else -> null
}

private fun isTargetKindOf(target: GoalTarget, measurement: Measurement): Boolean = when (target) {
    is GoalTarget.Binary -> measurement is Measurement.Binary
    is GoalTarget.Numeric -> measurement is Measurement.Numeric
    is GoalTarget.Duration -> measurement is Measurement.Duration
}

// A running timer belongs to a duration habit that is not archived; at most one per habit (Decision 18).
private fun timerProblems(timers: List<RunningTimer>, habits: Map<HabitId, Habit>): Set<ImportFileProblem> {
    val timersPerHabit = timers.groupingBy { it.habitId }.eachCount()
    val severalProblem = SEVERAL_TIMERS_OF_HABIT.takeIf { timersPerHabit.values.any { it > 1 } }
    return setOfNotNull(severalProblem) + timers.mapNotNull { timerProblem(habits[it.habitId]) }
}

private fun timerProblem(habit: Habit?): ImportFileProblem? = when {
    habit == null -> TIMER_OF_MISSING_HABIT
    habit.measurement !is Measurement.Duration -> TIMER_OF_NOT_DURATION_HABIT
    habit.archivedOn != null -> TIMER_OF_ARCHIVED_HABIT
    else -> null
}

private fun isAboveZero(value: ExactDecimal): Boolean = value.toBigDecimal().signum() > 0
