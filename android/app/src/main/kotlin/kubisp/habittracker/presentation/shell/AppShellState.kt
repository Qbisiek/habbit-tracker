package kubisp.habittracker.presentation.shell

/**
 * [snackbar]: the snackbar the App shell shows, or null when none is shown. [snackbarPlace]: the host it is shown on,
 * never both (Decision 101). [message]: a message handed over by a screen through [ShellMessages], shown on the same
 * host after the snackbar.
 */
data class AppShellState(
    val snackbar: ShellSnackbar?,
    val snackbarPlace: SnackbarPlace = SnackbarPlace.SCREEN,
    val message: ShellMessage? = null
)

/** The snackbars of the App shell; the GUI resolves their texts (`docs/UX.md` section 7). */
sealed interface ShellSnackbar {
    /**
     * UI-MSG-UNDO-ENTRY: "Entry deleted" with the action "Undo", shown exactly while the undo offer exists.
     * [offerNumber] differs for each new offer, so a new deletion replaces the snackbar visibly (`docs/UX.md` section 4).
     */
    data class UndoDeletedEntry(val offerNumber: Long) : ShellSnackbar
}

/**
 * The snackbar host of the App shell. A `ModalBottomSheet` has its own window above the screen, so while the entries
 * sheet is open the snackbar is shown on a second host inside it (`docs/DESIGN.md` section 3, Decision 101).
 */
enum class SnackbarPlace { SCREEN, ENTRIES_SHEET }
