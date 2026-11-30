package kubisp.habittracker.gui.entryform

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.res.stringResource
import java.time.LocalDate
import java.time.LocalTime
import kubisp.habittracker.R
import kubisp.habittracker.gui.format.is24HourFormat
import kubisp.habittracker.gui.format.toPickerDate
import kubisp.habittracker.gui.format.toPickerMillis
import kubisp.habittracker.presentation.entryform.FormTimePicker
import kubisp.habittracker.presentation.entryform.NumericEntryFormAction

/** The date picker of the entry forms: the days after [latestDate] are greyed out (`docs/UX.md` section 4). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntryDatePickerDialog(
    date: LocalDate,
    latestDate: LocalDate,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val selectableDates = remember(latestDate) { UpToDate(latestDate) }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = date.toPickerMillis(),
        selectableDates = selectableDates
    )
    val confirm = {
        val pickedMillis = pickerState.selectedDateMillis
        if (pickedMillis == null) onDismiss() else onPicked(pickedMillis.toPickerDate())
    }
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = confirm) { Text(stringResource(R.string.ui_entryform_picker_ok)) } },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_entryform_picker_cancel)) }
        }
    ) {
        DatePicker(state = pickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private class UpToDate(private val latestDate: LocalDate) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean = !utcTimeMillis.toPickerDate().isAfter(latestDate)

    override fun isSelectableYear(year: Int): Boolean = year <= latestDate.year
}

/**
 * The time picker of the form. Every change of the shown time goes to Presentation, which decides whether its OK
 * (UI-ENTRYFORM-TIME-OK) is enabled; the time picker cannot disable hours (`docs/UX.md` section 4).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntryTimePickerDialog(picker: FormTimePicker, onAction: (NumericEntryFormAction) -> Unit) {
    val pickerState = rememberTimePickerState(picker.time.hour, picker.time.minute, is24HourFormat())
    val currentOnAction by rememberUpdatedState(onAction)
    LaunchedEffect(pickerState) {
        snapshotFlow { LocalTime.of(pickerState.hour, pickerState.minute) }
            .collect { currentOnAction(NumericEntryFormAction.TimePickerChanged(it)) }
    }
    TimePickerDialog(
        onDismissRequest = { onAction(NumericEntryFormAction.CloseTimePicker) },
        confirmButton = {
            TextButton(onClick = { onAction(NumericEntryFormAction.ConfirmTimePicker) }, enabled = picker.isOkEnabled) {
                Text(stringResource(R.string.ui_entryform_picker_ok))
            }
        },
        title = { Text(stringResource(R.string.ui_entryform_time)) },
        dismissButton = {
            TextButton(onClick = { onAction(NumericEntryFormAction.CloseTimePicker) }) {
                Text(stringResource(R.string.ui_entryform_picker_cancel))
            }
        }
    ) {
        TimePicker(state = pickerState)
        if (!picker.isOkEnabled) TimeAfterNowText()
    }
}
