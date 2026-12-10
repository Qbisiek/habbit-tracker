package kubisp.habittracker.presentation.entries

import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kubisp.habittracker.presentation.unit.UnitLabel

/**
 * UI-ENTRIES-SHEET (`docs/UX.md` section 4): the entries of one habit on [date], listed by time. [canAddEntries]:
 * UI-ENTRIES-ADD is shown; not on a date after today (BHV-ENTRY-R3).
 */
data class EntriesSheetState(
    val habitName: String,
    val date: LocalDate,
    val unit: UnitLabel,
    val entries: List<EntryItem>,
    val canAddEntries: Boolean
)

/** One entry of the sheet: [time] to the minute and its [value]. */
data class EntryItem(val entryId: UUID, val time: LocalTime, val value: BigDecimal)
