package kubisp.habittracker.domain.entry

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import kubisp.habittracker.domain.decimal.ExactDecimal
import kubisp.habittracker.domain.habit.HabitId

/** The shape of an entry follows the measurement of its habit (Decision 92, `docs/DESIGN.md` section 4.4). */
sealed interface Entry {
    val id: EntryId
    val habitId: HabitId

    /** A local date, not an instant (Decision 44); at most one per habit and day (BHV-ENTRY-R1). */
    data class Binary(override val id: EntryId, override val habitId: HabitId, val date: LocalDate) : Entry

    /** [dateTime]: wall-clock date and time, kept as entered after a time zone change (BHV-ENTRY-R2, Decision 80). */
    data class Numeric(
        override val id: EntryId,
        override val habitId: HabitId,
        val value: ExactDecimal,
        val dateTime: LocalDateTime
    ) : Entry

    /**
     * [start] is kept to the second and [length] is whole seconds (BHV-TIMER-R2). The entry may span midnight; its
     * parts per day are computed, not stored (Decision 12, `docs/DESIGN.md` section 5.3).
     */
    data class Duration(
        override val id: EntryId,
        override val habitId: HabitId,
        val start: Instant,
        val length: java.time.Duration
    ) : Entry {
        init {
            require(start.nano == 0) { "The start of a Duration entry is to the second: $start" }
            require(length.nano == 0) { "The length of a Duration entry is whole seconds: $length" }
        }
    }
}
