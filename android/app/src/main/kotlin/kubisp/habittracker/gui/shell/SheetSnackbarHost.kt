package kubisp.habittracker.gui.shell

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import kubisp.habittracker.presentation.shell.AppShellAction

/**
 * The second snackbar host of the App shell, handed by the shell to the screen that opens the entries sheet
 * (`docs/DESIGN.md` section 3, Decision 101). The shell stays the only owner of the snackbar state.
 */
@Stable
class SheetSnackbarSlot internal constructor(
    internal val hostState: SnackbarHostState,
    internal val onAction: (AppShellAction) -> Unit
)

/**
 * Placed inside the entries sheet, whose window lies above the screen. While it is composed, the App shell shows its
 * snackbar here instead of on the host of the screen.
 */
@Composable
fun SheetSnackbarHost(slot: SheetSnackbarSlot, modifier: Modifier = Modifier) {
    DisposableEffect(slot) {
        slot.onAction(AppShellAction.EntriesSheetShown)
        onDispose { slot.onAction(AppShellAction.EntriesSheetHidden) }
    }
    SnackbarHost(slot.hostState, modifier)
}
