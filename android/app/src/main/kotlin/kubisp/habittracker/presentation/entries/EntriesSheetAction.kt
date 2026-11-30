package kubisp.habittracker.presentation.entries

import java.util.UUID

sealed interface EntriesSheetAction {
    /** UI-ENTRIES-ADD: opens the form of a new entry on the date of the sheet. */
    data object Add : EntriesSheetAction

    /** A tap on an entry: opens the form filled with its values. */
    data class Edit(val entryId: UUID) : EntriesSheetAction

    /** The delete icon of an entry: deletes it at once, with an undo offer (BHV-ENTRY-R6a). */
    data class Delete(val entryId: UUID) : EntriesSheetAction

    data object Close : EntriesSheetAction
}
