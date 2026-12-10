package kubisp.habittracker.presentation.entries

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kubisp.habittracker.domain.entry.Entry
import kubisp.habittracker.domain.entry.EntryOperations
import kubisp.habittracker.domain.entry.canAddEntriesOn
import kubisp.habittracker.domain.entry.numericEntriesByTime
import kubisp.habittracker.domain.habit.HabitId
import kubisp.habittracker.domain.port.Clock
import kubisp.habittracker.domain.port.Entries
import kubisp.habittracker.presentation.entryform.NumericEntryFormPresenter
import kubisp.habittracker.presentation.unit.UnitLabel

/**
 * UI-ENTRIES-SHEET (`docs/UX.md` section 4, Decision 27): the entries of one habit on one date, opened from its Day
 * row. An entry opens [numericEntryForm] filled with its values; the delete icon deletes it at once with an undo
 * offer, which the App shell shows (`docs/DESIGN.md` section 5.7). [scope] is the scope of its holder.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EntriesSheetPresenter(
    private val entries: Entries,
    private val entryOperations: EntryOperations,
    private val clock: Clock,
    private val numericEntryForm: NumericEntryFormPresenter,
    private val scope: CoroutineScope
) {
    private val openSheet = MutableStateFlow<OpenSheet?>(null)

    // The entries as Domain gives them, so an edit or a deletion takes the entry the user sees.
    private val shownSheet: StateFlow<ShownSheet?> = openSheet
        .flatMapLatest { sheet -> if (sheet == null) flowOf(null) else shownSheetOf(sheet) }
        .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    /** Null while the sheet is closed. */
    val state: StateFlow<EntriesSheetState?> = shownSheet
        .map { shown -> shown?.toState() }
        .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    /** Opens the sheet of the habit on [date]; it keeps that date while it is open. */
    fun open(habitId: HabitId, habitName: String, unit: UnitLabel, date: LocalDate) {
        openSheet.value = OpenSheet(habitId, habitName, unit, date)
    }

    fun onAction(action: EntriesSheetAction) {
        when (action) {
            EntriesSheetAction.Add -> openNewEntryForm()
            is EntriesSheetAction.Edit -> openEntryForm(action.entryId)
            is EntriesSheetAction.Delete -> deleteEntry(action.entryId)
            EntriesSheetAction.Close -> openSheet.value = null
        }
    }

    private fun openNewEntryForm() {
        val shown = shownSheet.value ?: return
        if (!shown.canAddEntries) return
        numericEntryForm.openNew(shown.sheet.habitId, shown.sheet.habitName, shown.sheet.unit, shown.sheet.date)
    }

    private fun openEntryForm(entryId: UUID) {
        val shown = shownSheet.value ?: return
        val entry = shown.entryWith(entryId) ?: return
        numericEntryForm.openEdit(entry, shown.sheet.habitName, shown.sheet.unit)
    }

    private fun deleteEntry(entryId: UUID) {
        val entry = shownSheet.value?.entryWith(entryId) ?: return
        scope.launch {
            // The user may close the sheet right after the tap; the entry is deleted all the same.
            withContext(NonCancellable) { entryOperations.deleteEntry(entry) }
        }
    }

    private fun shownSheetOf(sheet: OpenSheet): Flow<ShownSheet> = combine(
        entries.entriesOverlapping(sheet.habitId, sheet.date..sheet.date, clock.timeZone()),
        todays()
    ) { habitEntries, today ->
        ShownSheet(sheet, numericEntriesByTime(habitEntries.map { it.asNumeric() }), canAddEntriesOn(sheet.date, today))
    }

    private fun todays(): Flow<LocalDate> = clock.dayOrTimeZoneChanges()
        .onStart { emit(Unit) }
        .map { clock.now().atZone(clock.timeZone()).toLocalDate() }
        .distinctUntilChanged()

    private companion object {
        // Long enough to keep the state over a rotation, as on the Day screen.
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

private data class OpenSheet(val habitId: HabitId, val habitName: String, val unit: UnitLabel, val date: LocalDate)

private data class ShownSheet(val sheet: OpenSheet, val entries: List<Entry.Numeric>, val canAddEntries: Boolean) {
    fun entryWith(id: UUID): Entry.Numeric? = entries.find { it.id.value == id }

    fun toState(): EntriesSheetState = EntriesSheetState(
        habitName = sheet.habitName,
        date = sheet.date,
        unit = sheet.unit,
        entries = entries.map { it.toItem() },
        canAddEntries = canAddEntries
    )
}

// The sheet is opened only from the row of a Numeric habit, so its entries are Numeric.
private fun Entry.asNumeric(): Entry.Numeric = when (this) {
    is Entry.Numeric -> this
    is Entry.Binary, is Entry.Duration -> TODO("T7.8 - Binary and Duration entries in the sheet")
}

private fun Entry.Numeric.toItem(): EntryItem = EntryItem(
    entryId = id.value,
    time = dateTime.toLocalTime().truncatedTo(ChronoUnit.MINUTES),
    value = value.toBigDecimal()
)
