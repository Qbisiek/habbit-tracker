package kubisp.habittracker.gui.entries

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kubisp.habittracker.R
import kubisp.habittracker.gui.format.dateWithWeekdayText
import kubisp.habittracker.gui.format.is24HourFormat
import kubisp.habittracker.gui.format.timeText
import kubisp.habittracker.gui.shell.SheetSnackbarHost
import kubisp.habittracker.gui.shell.SheetSnackbarSlot
import kubisp.habittracker.gui.unit.valueWithUnitText
import kubisp.habittracker.presentation.entries.EntriesSheetAction
import kubisp.habittracker.presentation.entries.EntriesSheetState
import kubisp.habittracker.presentation.entries.EntryItem
import kubisp.habittracker.presentation.unit.UnitLabel

/**
 * UI-ENTRIES-SHEET (`docs/UX.md` section 4): a modal bottom sheet with the entries of one habit on one date. The undo
 * snackbar of the App shell is shown at its bottom while it is open (Decision 101).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntriesSheet(
    state: EntriesSheetState,
    onAction: (EntriesSheetAction) -> Unit,
    sheetSnackbarSlot: SheetSnackbarSlot
) {
    // Without a partially expanded state: the sheet is short, and while it has one, Back only settles the sheet to it
    // instead of closing it, which the user does not see (Back seemed lost after a deletion or a closed form).
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    ModalBottomSheet(onDismissRequest = { onAction(EntriesSheetAction.Close) }, sheetState = sheetState) {
        EntriesSheetContent(state, onAction, modifier = Modifier.weight(1f, fill = false))
        SheetSnackbarHost(sheetSnackbarSlot)
    }
}

/** The header with UI-ENTRIES-ADD and the entries; the list scrolls when it does not fit. */
@Composable
fun EntriesSheetContent(
    state: EntriesSheetState,
    onAction: (EntriesSheetAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SheetHeader(state, onAction)
        HorizontalDivider()
        LazyColumn {
            items(state.entries, key = { it.entryId }) { entry ->
                EntryRow(entry, state.unit, onAction)
            }
        }
    }
}

@Composable
private fun SheetHeader(state: EntriesSheetState, onAction: (EntriesSheetAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = state.habitName, style = MaterialTheme.typography.titleMedium)
            Text(
                text = dateWithWeekdayText(state.date, LocalConfiguration.current.locales[0]),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (state.canAddEntries) AddButton { onAction(EntriesSheetAction.Add) }
    }
}

/** UI-ENTRIES-ADD: opens the manual entry form; absent on a date after today (BHV-ENTRY-R3). */
@Composable
private fun AddButton(onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize)
        )
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.ui_entries_add))
    }
}

/** One entry: a tap opens its form; the delete icon deletes it at once, then "Undo" (`docs/UX.md` section 4). */
@Composable
private fun EntryRow(entry: EntryItem, unit: UnitLabel, onAction: (EntriesSheetAction) -> Unit) {
    val time = timeText(entry.time, LocalConfiguration.current.locales[0], is24HourFormat())
    val value = valueWithUnitText(entry.value, unit)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.ui_entries_edit)) {
                onAction(EntriesSheetAction.Edit(entry.entryId))
            }
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = time, style = MaterialTheme.typography.bodyLarge)
        Text(text = value, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        IconButton(onClick = { onAction(EntriesSheetAction.Delete(entry.entryId)) }) {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = stringResource(R.string.ui_entries_delete, time, value)
            )
        }
    }
}

@Preview
@Composable
private fun EntriesSheetContentPreview() {
    val entries = listOf(
        EntryItem(UUID.randomUUID(), LocalTime.of(8, 0), BigDecimal("0.25")),
        EntryItem(UUID.randomUUID(), LocalTime.of(13, 30), BigDecimal("0.3"))
    )
    MaterialTheme {
        Surface {
            EntriesSheetContent(
                state = EntriesSheetState("Water", LocalDate.of(2026, 11, 11), UnitLabel.BuiltIn("l"), entries, true),
                onAction = {}
            )
        }
    }
}
