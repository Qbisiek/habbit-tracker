package kubisp.habittracker.gui.entryform

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import kubisp.habittracker.R
import kubisp.habittracker.gui.format.dateText
import kubisp.habittracker.gui.format.decimalInputText
import kubisp.habittracker.gui.format.is24HourFormat
import kubisp.habittracker.gui.format.timeText
import kubisp.habittracker.gui.unit.unitText
import kubisp.habittracker.presentation.entryform.NumericEntryFormAction
import kubisp.habittracker.presentation.entryform.NumericEntryFormMessage
import kubisp.habittracker.presentation.entryform.NumericEntryFormState
import kubisp.habittracker.presentation.entryform.NumericValueField
import kubisp.habittracker.presentation.unit.UnitLabel

/**
 * UI-ENTRYFORM-NUMERIC (`docs/UX.md` section 4): the value and one moment (date and time). The value field opens with
 * the keyboard, so a value is one line of typing; the messages stand at their fields (`docs/UX.md` section 5).
 */
@Composable
fun NumericEntryFormDialog(state: NumericEntryFormState, onAction: (NumericEntryFormAction) -> Unit) {
    val save = { onAction(NumericEntryFormAction.Save) }
    AlertDialog(
        onDismissRequest = { onAction(NumericEntryFormAction.Close) },
        title = { Text(state.habitName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ValueField(state, onAction, onDone = save)
                MomentFields(state, onAction)
            }
        },
        confirmButton = {
            TextButton(onClick = save, enabled = state.isSaveEnabled) {
                Text(stringResource(R.string.ui_entryform_save))
            }
        },
        dismissButton = {
            TextButton(onClick = { onAction(NumericEntryFormAction.Close) }) {
                Text(stringResource(R.string.ui_entryform_cancel))
            }
        }
    )
    state.timePicker?.let { EntryTimePickerDialog(it, onAction) }
}

// The text is held here with its selection, so a stored value opens selected and typing replaces it; the shown text
// always comes from the state, so an edit that the input filter does not take is not shown.
@Composable
private fun ValueField(state: NumericEntryFormState, onAction: (NumericEntryFormAction) -> Unit, onDone: () -> Unit) {
    val text = valueText(state.value)
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(text, TextRange(0, text.length)))
    }
    val shown = if (field.text == text) field else TextFieldValue(text, TextRange(text.length))
    val message = valueMessageOf(state.messages)
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    OutlinedTextField(
        value = shown,
        onValueChange = { edited ->
            field = edited
            onAction(NumericEntryFormAction.ValueChanged(edited.text))
        },
        label = { Text(stringResource(R.string.ui_entryform_numeric_value)) },
        suffix = { Text(unitText(state.unit)) },
        isError = message != null,
        supportingText = message?.let { { Text(stringResource(it)) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
    )
}

@Composable
private fun valueText(value: NumericValueField): String = when (value) {
    is NumericValueField.Stored -> decimalInputText(value.value, LocalConfiguration.current.locales[0])
    is NumericValueField.Typed -> value.text
}

@StringRes
private fun valueMessageOf(messages: Set<NumericEntryFormMessage>): Int? = when {
    NumericEntryFormMessage.VALUE_NOT_ABOVE_ZERO in messages -> R.string.ui_entryform_value_not_above_zero
    NumericEntryFormMessage.VALUE_BELOW_SMALLEST in messages -> R.string.ui_entryform_value_below_smallest
    else -> null
}

/** The date and the time of the entry, each opening its picker; "Time cannot be after now" stands under them. */
@Composable
private fun MomentFields(state: NumericEntryFormState, onAction: (NumericEntryFormAction) -> Unit) {
    var isDatePickerOpen by rememberSaveable { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val isTimeAfterNow = NumericEntryFormMessage.TIME_AFTER_NOW in state.messages
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PickerField(
                label = R.string.ui_entryform_date,
                text = dateText(state.date, locale),
                clickLabel = R.string.ui_entryform_date_choose,
                isError = false,
                onClick = { isDatePickerOpen = true },
                modifier = Modifier.weight(3f)
            )
            PickerField(
                label = R.string.ui_entryform_time,
                text = timeText(state.time, locale, is24HourFormat()),
                clickLabel = R.string.ui_entryform_time_choose,
                isError = isTimeAfterNow,
                onClick = { onAction(NumericEntryFormAction.OpenTimePicker) },
                modifier = Modifier.weight(2f)
            )
        }
        if (isTimeAfterNow) TimeAfterNowText(Modifier.padding(start = 16.dp, top = 4.dp))
    }
    if (isDatePickerOpen) {
        EntryDatePickerDialog(
            date = state.date,
            latestDate = state.latestDate,
            onPicked = { picked ->
                isDatePickerOpen = false
                onAction(NumericEntryFormAction.DateChanged(picked))
            },
            onDismiss = { isDatePickerOpen = false }
        )
    }
}

// A read-only field that opens a picker: the field shows the label and the value, the layer above it takes the tap.
@Composable
private fun PickerField(
    @StringRes label: Int,
    text: String,
    @StringRes clickLabel: Int,
    isError: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val description = "${stringResource(label)}: $text"
    Box(modifier = modifier) {
        OutlinedTextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(label)) },
            isError = isError,
            singleLine = true,
            modifier = Modifier.clearAndSetSemantics {}
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClickLabel = stringResource(clickLabel), role = Role.Button, onClick = onClick)
                .semantics { contentDescription = description }
        )
    }
}

@Composable
internal fun TimeAfterNowText(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.ui_entryform_time_after_now),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        modifier = modifier
    )
}

@Preview
@Composable
private fun NumericEntryFormDialogPreview() {
    MaterialTheme {
        NumericEntryFormDialog(
            state = NumericEntryFormState(
                habitName = "Water",
                unit = UnitLabel.BuiltIn("l"),
                value = NumericValueField.Stored(BigDecimal("0.5")),
                date = LocalDate.of(2026, 11, 11),
                time = LocalTime.of(14, 0),
                latestDate = LocalDate.of(2026, 11, 11),
                timePicker = null,
                messages = setOf(NumericEntryFormMessage.TIME_AFTER_NOW),
                isSaveEnabled = false
            ),
            onAction = {}
        )
    }
}
