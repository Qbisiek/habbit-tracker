package kubisp.habittracker.domain.habit

import kubisp.habittracker.domain.decimal.ExactDecimal

/** How a habit is measured: a closed set of variants, exactly one per habit (Decision 10). */
sealed interface Measurement {
    /** A day happened or not; its entries are dates (Decision 44). */
    data object Binary : Measurement

    data class Numeric(val unit: NumericUnit, val plusStepSetByUser: ExactDecimal?) : Measurement {
        // BHV-HABIT-R1: a step the user did not set follows the unit, also after a change of the unit.
        val plusStep: ExactDecimal get() = plusStepSetByUser ?: unit.defaultStep
    }

    /** Time spent; not a unit of Numeric (`docs/DESIGN.md` section 4.2). */
    data object Duration : Measurement
}
