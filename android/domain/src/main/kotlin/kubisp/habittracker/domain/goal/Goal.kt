package kubisp.habittracker.domain.goal

import java.time.LocalDate
import kubisp.habittracker.domain.habit.HabitId

/**
 * A goal is a definition only; its progress, last day and status are computed, never stored (Decision 54,
 * `docs/DESIGN.md` section 4.3). It belongs to one habit for its whole life.
 *
 * [firstDay] is the stored date; the rules use the computed start of the period that contains it (BHV-GOAL-R1).
 * [archiving] is null for a goal that is not archived. [createdOn] is also the day of a replacement in place
 * (BHV-GOAL-R4a) or of a copy made by a restore.
 */
data class Goal(
    val id: GoalId,
    val habitId: HabitId,
    val target: GoalTarget,
    val periodLength: PeriodLength,
    val firstDay: LocalDate,
    val mode: GoalMode,
    val archiving: GoalArchiving?,
    val createdOn: LocalDate
)
