package kubisp.habittracker.presentation.shell

sealed interface AppShellAction {
    /** The user tapped the action of an undo snackbar. */
    data object Undo : AppShellAction

    /** The user dismissed the snackbar without its action. */
    data object DismissSnackbar : AppShellAction

    /** The snackbar host inside the entries sheet is shown (Decision 101). */
    data object EntriesSheetShown : AppShellAction

    /** The snackbar host inside the entries sheet is gone. */
    data object EntriesSheetHidden : AppShellAction

    /** A message handed over by a screen ([ShellMessages]) has been shown. */
    data class MessageShown(val message: ShellMessage) : AppShellAction
}
