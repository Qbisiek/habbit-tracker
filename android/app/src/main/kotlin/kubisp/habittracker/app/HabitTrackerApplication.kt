package kubisp.habittracker.app

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kubisp.habittracker.gui.PresenterFactories
import kubisp.habittracker.presentation.day.DayPresenter
import kubisp.habittracker.presentation.entries.EntriesSheetPresenter
import kubisp.habittracker.presentation.entryform.NumericEntryFormPresenter
import kubisp.habittracker.presentation.habitform.HabitFormPresenter
import kubisp.habittracker.presentation.habits.HabitsPresenter
import kubisp.habittracker.presentation.shell.AppShellPresenter

/** Gives the objects that Android creates what their components need (Decision 71). */
class HabitTrackerApplication :
    Application(),
    PresenterFactories {
    private val container by lazy { AppContainer(this) }

    override fun appShellPresenter(scope: CoroutineScope): AppShellPresenter =
        AppShellPresenter(container.undoOperations, scope)

    override fun habitsPresenter(scope: CoroutineScope, languageTag: String): HabitsPresenter =
        HabitsPresenter(container.habits, languageTag, scope)

    override fun habitFormPresenter(scope: CoroutineScope): HabitFormPresenter =
        HabitFormPresenter(container.habitOperations, scope)

    override fun dayPresenter(scope: CoroutineScope, languageTag: String): DayPresenter {
        val numericEntryForm = NumericEntryFormPresenter(container.entryOperations, container.clock, scope)
        return DayPresenter(
            habits = container.habits,
            entries = container.entries,
            entryOperations = container.entryOperations,
            clock = container.clock,
            numericEntryForm = numericEntryForm,
            entriesSheet = EntriesSheetPresenter(
                container.entries,
                container.entryOperations,
                container.clock,
                numericEntryForm,
                scope
            ),
            languageTag = languageTag,
            scope = scope
        )
    }
}
