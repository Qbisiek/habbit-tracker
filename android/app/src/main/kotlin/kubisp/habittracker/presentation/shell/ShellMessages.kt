package kubisp.habittracker.presentation.shell

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The one-way channel from the screens to the App shell (`docs/DESIGN.md` section 3, Decision 94): a screen's
 * Presentation object hands over a message that must outlive the screen; only the App shell shows it. One instance
 * lives as long as the process, so the message is not lost when its screen is closed.
 */
class ShellMessages {
    private val pending = MutableStateFlow<ShellMessage?>(null)

    /** The message the App shell shows, or null. */
    val message: StateFlow<ShellMessage?> = pending.asStateFlow()

    /** Called by a screen; a newer message replaces one that was not shown yet. */
    fun show(message: ShellMessage) {
        pending.value = message
    }

    /** Called by the App shell once [message] was shown; a newer message stays. */
    fun shown(message: ShellMessage) {
        pending.compareAndSet(message, null)
    }
}

/** The messages that reach the App shell through [ShellMessages]; the GUI resolves their texts. */
sealed interface ShellMessage {
    /** UI-MSG-IMPORT-DONE: "Imported N habits and M entries", after the import summary was closed. */
    data class ImportDone(val habitCount: Int, val entryCount: Int) : ShellMessage
}
