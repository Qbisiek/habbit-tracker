package kubisp.habittracker.domain.backup

/**
 * A rule that the content of a backup file breaks: BHV-IMPORT-R4 or the uniqueness of the identities
 * (`docs/DESIGN.md` section 7). Any of them makes the file "damaged" (BHV-IMPORT-R1, UI-DIALOG-IMPORT-REJECTED).
 */
internal enum class ImportFileProblem {
    DUPLICATE_HABIT_ID,
    DUPLICATE_GOAL_ID,
    DUPLICATE_ENTRY_ID,

    /** BHV-HABIT-R1. */
    HABIT_NAME_EMPTY,
    CUSTOM_UNIT_EMPTY,
    PLUS_STEP_NOT_ABOVE_ZERO,

    ENTRY_OF_MISSING_HABIT,

    /** The shape of the entry is not the one of the measurement of its habit. */
    ENTRY_NOT_MATCHING_HABIT,

    /** BHV-ENTRY-R5, also a value that is 0 after rounding to 3 decimal places. */
    NUMERIC_VALUE_NOT_ABOVE_ZERO,

    /** BHV-ENTRY-R5. */
    DURATION_LENGTH_NOT_ABOVE_ZERO,

    /** BHV-ENTRY-R1. */
    BINARY_ENTRIES_ON_SAME_DAY,

    GOAL_OF_MISSING_HABIT,

    /** The kind of the target is not the one of the measurement of its habit (BHV-GOALVAL-R1). */
    GOAL_TARGET_NOT_MATCHING_HABIT,

    TIMER_OF_MISSING_HABIT,
    TIMER_OF_NOT_DURATION_HABIT,
    TIMER_OF_ARCHIVED_HABIT,
    SEVERAL_TIMERS_OF_HABIT
}
