package kubisp.habittracker.gui.habits

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.UUID
import kubisp.habittracker.R
import kubisp.habittracker.gui.backup.ExportMessageEffect
import kubisp.habittracker.gui.backup.ImportRejectedDialog
import kubisp.habittracker.gui.backup.ImportSummaryScreen
import kubisp.habittracker.gui.backup.rememberExportAndReplaceDialog
import kubisp.habittracker.gui.backup.rememberExportDialog
import kubisp.habittracker.gui.backup.rememberImportDialog
import kubisp.habittracker.gui.unit.unitText
import kubisp.habittracker.presentation.backup.ExportAction
import kubisp.habittracker.presentation.backup.ImportAction
import kubisp.habittracker.presentation.backup.ImportState
import kubisp.habittracker.presentation.habits.HabitListRow
import kubisp.habittracker.presentation.habits.HabitsState
import kubisp.habittracker.presentation.unit.UnitLabel

/**
 * The Habits screen with the export and import of its menu. While a valid import file waits for the choice of the
 * mode, the import summary is shown in place of the screen (`docs/UX.md` section 5).
 */
@Composable
fun HabitsScreen(holder: HabitsViewModel, onAddHabit: () -> Unit) {
    val state by holder.presenter.state.collectAsStateWithLifecycle()
    val exportState by holder.export.state.collectAsStateWithLifecycle()
    val importState by holder.import.state.collectAsStateWithLifecycle()
    val openExportDialog = rememberExportDialog(holder.export)
    val openImportDialog = rememberImportDialog(holder.import)
    val openExportAndReplaceDialog = rememberExportAndReplaceDialog(holder.import)
    val snackbarHostState = remember { SnackbarHostState() }

    when (val shownImport = importState) {
        is ImportState.Summary -> {
            ImportSummaryScreen(shownImport, holder.import::onAction, onExportAndReplace = openExportAndReplaceDialog)
            return
        }

        is ImportState.Rejected -> ImportRejectedDialog(shownImport.reason) {
            holder.import.onAction(ImportAction.RejectionConfirmed)
        }

        ImportState.Idle, ImportState.Reading -> Unit
    }
    ExportMessageEffect(exportState.message, snackbarHostState) {
        holder.export.onAction(ExportAction.MessageShown(it))
    }
    val menu = HabitsMenu(
        isExportEnabled = !exportState.isExporting,
        isImportEnabled = importState == ImportState.Idle,
        onExport = openExportDialog,
        onImport = openImportDialog
    )
    HabitsContent(state = state, menu = menu, snackbarHostState = snackbarHostState, onAddHabit = onAddHabit)
}

/** The items of UI-HABITS-MENU; an item is disabled while its operation runs. */
data class HabitsMenu(
    val isExportEnabled: Boolean,
    val isImportEnabled: Boolean,
    val onExport: () -> Unit,
    val onImport: () -> Unit
)

/** The Habits screen (`docs/UX.md` section 5): UI-HABITS-LIST, UI-HABITS-ADD, UI-HABITS-EMPTY and UI-HABITS-MENU. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsContent(state: HabitsState, menu: HabitsMenu, snackbarHostState: SnackbarHostState, onAddHabit: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ui_habits_title)) },
                actions = { HabitsMenuButton(menu) }
            )
        },
        floatingActionButton = { AddHabitButton(onAddHabit) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { contentPadding ->
        when (state) {
            HabitsState.Loading -> Unit
            is HabitsState.Shown -> HabitList(state.habits, contentPadding)
        }
    }
}

@Composable
private fun HabitsMenuButton(menu: HabitsMenu) {
    var isExpanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { isExpanded = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.ui_habits_menu)
            )
        }
        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_habits_menu_export)) },
                enabled = menu.isExportEnabled,
                onClick = {
                    isExpanded = false
                    menu.onExport()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_habits_menu_import)) },
                enabled = menu.isImportEnabled,
                onClick = {
                    isExpanded = false
                    menu.onImport()
                }
            )
        }
    }
}

@Composable
private fun AddHabitButton(onClick: () -> Unit) {
    FloatingActionButton(onClick = onClick) {
        Icon(painter = painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.ui_habits_add))
    }
}

@Composable
private fun HabitList(habits: List<HabitListRow>, contentPadding: PaddingValues) {
    if (habits.isEmpty()) {
        NoHabits(contentPadding)
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
        items(habits, key = { it.id }) { habit ->
            ListItem(supportingContent = { Text(unitText(habit.unit)) }) { Text(habit.name) }
        }
    }
}

@Composable
private fun NoHabits(contentPadding: PaddingValues) {
    Box(modifier = Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
        Text(text = stringResource(R.string.ui_habits_empty), style = MaterialTheme.typography.bodyLarge)
    }
}

private val previewMenu = HabitsMenu(isExportEnabled = true, isImportEnabled = true, onExport = {}, onImport = {})

@Preview
@Composable
private fun HabitsContentPreview() {
    val habits = listOf(
        HabitListRow(UUID.randomUUID(), "Reading", UnitLabel.BuiltIn("pages")),
        HabitListRow(UUID.randomUUID(), "Water", UnitLabel.BuiltIn("l"))
    )
    MaterialTheme {
        HabitsContent(HabitsState.Shown(habits), previewMenu, SnackbarHostState(), onAddHabit = {})
    }
}

@Preview
@Composable
private fun HabitsContentEmptyPreview() {
    MaterialTheme {
        HabitsContent(HabitsState.Shown(emptyList()), previewMenu, SnackbarHostState(), onAddHabit = {})
    }
}
