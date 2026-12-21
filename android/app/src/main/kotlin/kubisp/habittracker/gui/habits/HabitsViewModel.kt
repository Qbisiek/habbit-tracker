package kubisp.habittracker.gui.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kubisp.habittracker.gui.PresenterFactories

/**
 * Scoped to the destination of the Habits list. It also holds the export and the import of its menu, so the import
 * candidate and the import summary survive a rotation.
 */
class HabitsViewModel(factories: PresenterFactories, languageTag: String) : ViewModel() {
    val presenter = factories.habitsPresenter(viewModelScope, languageTag)
    val export = factories.exportPresenter(viewModelScope)
    val import = factories.importPresenter(viewModelScope)
}
