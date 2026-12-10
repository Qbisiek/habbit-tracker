package kubisp.habittracker.domain.goal

/** A separate attribute of a goal, so a goal without a period can be added later (Decision 7). */
enum class PeriodLength {
    DAY,
    WEEK,
    MONTH,
    QUARTER,
    YEAR
}
