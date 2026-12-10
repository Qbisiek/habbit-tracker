package kubisp.habittracker.domain.goal

import kubisp.habittracker.domain.decimal.ExactDecimal

/**
 * The target of a goal in the terms of its habit's measurement (BHV-GOALVAL-R1). "At least" or "at most" comes from
 * the direction of the habit, not from the goal (Decision 5).
 */
sealed interface GoalTarget {
    /** A whole number of days in a period. */
    data class Binary(val days: Int) : GoalTarget

    /** An exact decimal (Decision 46). */
    data class Numeric(val value: ExactDecimal) : GoalTarget

    data class Duration(val length: java.time.Duration) : GoalTarget {
        init {
            require(length.nano == 0) { "The target of a Duration goal is whole seconds: $length" }
        }
    }
}
