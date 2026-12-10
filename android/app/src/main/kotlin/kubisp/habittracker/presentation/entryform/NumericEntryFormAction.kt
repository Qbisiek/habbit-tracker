package kubisp.habittracker.presentation.entryform

import java.time.LocalDate
import java.time.LocalTime

sealed interface NumericEntryFormAction {
    /** The text of the value field after an edit; an edit that the input filter does not allow is not taken. */
    data class ValueChanged(val text: String) : NumericEntryFormAction

    /** A date chosen in the date picker of the form. */
    data class DateChanged(val date: LocalDate) : NumericEntryFormAction

    /** The time field was tapped: opens the time picker. */
    data object OpenTimePicker : NumericEntryFormAction

    /** The hour or minute shown in the open time picker changed; it is not the time of the form until OK. */
    data class TimePickerChanged(val time: LocalTime) : NumericEntryFormAction

    /** OK of the time picker (UI-ENTRYFORM-TIME-OK): the chosen time becomes the time of the form. */
    data object ConfirmTimePicker : NumericEntryFormAction

    /** The time picker is closed without its OK. */
    data object CloseTimePicker : NumericEntryFormAction

    data object Save : NumericEntryFormAction

    /** The form is closed without saving. */
    data object Close : NumericEntryFormAction
}
