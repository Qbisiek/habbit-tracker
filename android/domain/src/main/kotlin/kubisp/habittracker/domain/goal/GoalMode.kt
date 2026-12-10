package kubisp.habittracker.domain.goal

/** BHV-GOAL-R2: a goal repeats, or ends after N periods. */
sealed interface GoalMode {
    data object Repeat : GoalMode

    /** [count] is N, at least 1 (`docs/DESIGN.md` section 4.3, invariant 2). */
    data class ForPeriods(val count: Int) : GoalMode
}
