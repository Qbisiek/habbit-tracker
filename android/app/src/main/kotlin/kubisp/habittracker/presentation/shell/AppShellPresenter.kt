package kubisp.habittracker.presentation.shell

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kubisp.habittracker.domain.undo.UndoOffer
import kubisp.habittracker.domain.undo.UndoOperations

/**
 * The app-level Presentation object (`docs/DESIGN.md` section 3, App shell; Decision 94). It alone follows the undo
 * offer of Domain, so its snackbar is shown once, whichever screens are open, and it alone chooses the host of the
 * snackbar (Decision 101). It also shows the messages the screens hand over through [shellMessages]. [scope] is the
 * scope of its holder.
 */
class AppShellPresenter(
    private val undoOperations: UndoOperations,
    private val shellMessages: ShellMessages,
    private val scope: CoroutineScope
) {
    private var shownOffer: UndoOffer? = null
    private var offersShown = 0L

    // Counted, not a flag: on a recreation the host of the new sheet can be shown before the old one is hidden.
    private val sheetHostsShown = MutableStateFlow(0)

    // The snackbar follows the offer stream exactly, with no timeout of its own (`docs/DESIGN.md` section 5.7).
    val state: StateFlow<AppShellState> = combine(
        undoOperations.offer,
        sheetHostsShown,
        shellMessages.message
    ) { offer, sheetHosts, message ->
        AppShellState(snackbar = snackbarOf(offer), snackbarPlace = placeOf(sheetHosts), message = message)
    }.stateIn(scope, SharingStarted.Eagerly, initialState())

    fun onAction(action: AppShellAction) {
        when (action) {
            AppShellAction.Undo -> scope.launch { undoOperations.undo() }
            AppShellAction.DismissSnackbar -> scope.launch { undoOperations.dropOffer() }
            AppShellAction.EntriesSheetShown -> sheetHostsShown.update { it + 1 }
            AppShellAction.EntriesSheetHidden -> sheetHostsShown.update { (it - 1).coerceAtLeast(0) }
            is AppShellAction.MessageShown -> shellMessages.shown(action.message)
        }
    }

    private fun initialState() =
        AppShellState(snackbar = snackbarOf(undoOperations.offer.value), message = shellMessages.message.value)

    // Numbers each new offer; the same offer seen again (the first value of the stream, a change of the host) keeps
    // its number.
    private fun snackbarOf(offer: UndoOffer?): ShellSnackbar? {
        if (offer != shownOffer) {
            shownOffer = offer
            if (offer != null) offersShown++
        }
        return when (offer) {
            is UndoOffer.DeletedEntry -> ShellSnackbar.UndoDeletedEntry(offerNumber = offersShown)
            null -> null
        }
    }

    private fun placeOf(sheetHostsShown: Int): SnackbarPlace =
        if (sheetHostsShown > 0) SnackbarPlace.ENTRIES_SHEET else SnackbarPlace.SCREEN
}
