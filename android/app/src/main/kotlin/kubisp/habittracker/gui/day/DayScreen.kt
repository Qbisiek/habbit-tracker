package kubisp.habittracker.gui.day

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import kubisp.habittracker.R
import kubisp.habittracker.gui.entries.EntriesSheet
import kubisp.habittracker.gui.entryform.NumericEntryFormDialog
import kubisp.habittracker.gui.shell.SheetSnackbarSlot
import kubisp.habittracker.gui.unit.valueWithUnitText
import kubisp.habittracker.presentation.day.DayAction
import kubisp.habittracker.presentation.day.DayHabits
import kubisp.habittracker.presentation.day.DayRow
import kubisp.habittracker.presentation.day.DayState
import kubisp.habittracker.presentation.unit.UnitLabel

@Composable
fun DayScreen(
    holder: DayViewModel,
    sheetSnackbarSlot: SheetSnackbarSlot,
    onCreateHabit: () -> Unit,
    onGoToHabits: () -> Unit
) {
    val state by holder.presenter.state.collectAsStateWithLifecycle()
    val entriesSheet by holder.presenter.entriesSheet.state.collectAsStateWithLifecycle()
    val numericEntryForm by holder.presenter.numericEntryForm.state.collectAsStateWithLifecycle()
    DayContent(
        state = state,
        onAction = holder.presenter::onAction,
        onCreateHabit = onCreateHabit,
        onGoToHabits = onGoToHabits
    )
    // The form comes after the sheet, so its window opens above the sheet when it is opened from there.
    entriesSheet?.let { EntriesSheet(it, holder.presenter.entriesSheet::onAction, sheetSnackbarSlot) }
    numericEntryForm?.let { NumericEntryFormDialog(it, holder.presenter.numericEntryForm::onAction) }
}

/** The Day screen (`docs/UX.md` section 3): UI-DAY-HEADER above UI-DAY-ROW of each habit, or an empty state. */
@Composable
fun DayContent(state: DayState, onAction: (DayAction) -> Unit, onCreateHabit: () -> Unit, onGoToHabits: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize()) {
        when (state) {
            DayState.Loading -> Unit

            is DayState.Shown -> Column {
                DayHeader(state.date, onAction)
                HorizontalDivider()
                DayHabitsContent(state.habits, onAction, onCreateHabit, onGoToHabits)
            }
        }
    }
}

@Composable
private fun DayHabitsContent(
    habits: DayHabits,
    onAction: (DayAction) -> Unit,
    onCreateHabit: () -> Unit,
    onGoToHabits: () -> Unit
) {
    when (habits) {
        DayHabits.NoHabits -> EmptyState(R.string.ui_day_empty_none, R.string.ui_day_empty_none_button, onCreateHabit)

        DayHabits.AllArchived ->
            EmptyState(R.string.ui_day_empty_archived, R.string.ui_day_empty_archived_button, onGoToHabits)

        is DayHabits.Rows -> LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(habits.rows, key = { it.habitId }) { row ->
                HabitRow(row, onAction)
                HorizontalDivider()
            }
        }
    }
}

/**
 * UI-DAY-ROW (Decision 105): the name, the value of the day and the action controls in three lines; the line of the
 * controls wraps when it does not fit and is left out on a date without them (a date after today). A tap outside the
 * action controls opens UI-ENTRIES-SHEET, also on a date after today. The progress indicator beside the value comes
 * with the goals (T5.9).
 */
@Composable
private fun HabitRow(row: DayRow, onAction: (DayAction) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.ui_day_row_open_entries)) {
                onAction(DayAction.OpenEntries(row.habitId))
            }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(text = row.name, style = MaterialTheme.typography.titleMedium)
        Text(text = valueWithUnitText(row.value, row.unit), style = MaterialTheme.typography.bodyLarge)
        if (row.canAddEntries) NumericActions(row, onAction)
    }
}

/**
 * UI-DAY-ACTION of a numeric habit (Decisions 104, 105): from the left, the "+" icon in a filled circle opens
 * UI-ENTRYFORM-NUMERIC, the step button "+ <step> <unit>" adds one step. The step button keeps one line; its content
 * description has the text an ellipsis cuts.
 */
@Composable
private fun NumericActions(row: DayRow, onAction: (DayAction) -> Unit) {
    val step = valueWithUnitText(row.plusStep, row.unit)
    val stepDescription = stringResource(R.string.ui_day_action_step_description, step, row.name)
    val addStep = { onAction(DayAction.AddPlusStep(row.habitId)) }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalIconButton(onClick = { onAction(DayAction.TypeValue(row.habitId)) }) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.ui_day_action_add_entry, row.name)
            )
        }
        // The description replaces the semantics of the button and its text, so a screen reader reads it once.
        FilledTonalButton(
            onClick = addStep,
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = stepDescription
                role = Role.Button
                onClick {
                    addStep()
                    true
                }
            }
        ) {
            Text(
                text = stringResource(R.string.ui_day_action_step, step),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyState(@StringRes text: Int, @StringRes button: Int, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = stringResource(text), style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onClick) { Text(stringResource(button)) }
    }
}

@Preview
@Composable
private fun DayContentPreview() {
    val rows = listOf(
        previewRow("Reading", value = "12", UnitLabel.BuiltIn("pages"), plusStep = "1"),
        previewRow("Water", value = "1.25", UnitLabel.BuiltIn("l"), plusStep = "0.25"),
        previewRow("Sets", value = "0", UnitLabel.Custom("powtórzenia"), plusStep = "12.345")
    )
    MaterialTheme {
        DayContent(
            state = DayState.Shown(LocalDate.of(2026, 11, 11), DayHabits.Rows(rows)),
            onAction = {},
            onCreateHabit = {},
            onGoToHabits = {}
        )
    }
}

@Preview
@Composable
private fun DayContentEmptyPreview() {
    MaterialTheme {
        DayContent(
            state = DayState.Shown(LocalDate.of(2026, 11, 11), DayHabits.NoHabits),
            onAction = {},
            onCreateHabit = {},
            onGoToHabits = {}
        )
    }
}

private fun previewRow(name: String, value: String, unit: UnitLabel, plusStep: String) = DayRow(
    habitId = UUID.randomUUID(),
    name = name,
    value = BigDecimal(value),
    unit = unit,
    plusStep = BigDecimal(plusStep),
    canAddEntries = true
)
