package kubisp.habittracker.presentation.entryform

import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import kubisp.habittracker.presentation.unit.UnitLabel

/**
 * UI-ENTRYFORM-NUMERIC (`docs/UX.md` section 4): the value and one moment. [time] is to the minute. [latestDate]: the
 * date picker greys out the days after it: today (BHV-ENTRY-R3), or the stored date of an edited entry after today.
 * [timePicker]: the open time picker, or null. [messages] are shown at their fields.
 */
data class NumericEntryFormState(
    val habitName: String,
    val unit: UnitLabel,
    val value: NumericValueField,
    val date: LocalDate,
    val time: LocalTime,
    val latestDate: LocalDate,
    val timePicker: FormTimePicker?,
    val messages: Set<NumericEntryFormMessage>,
    val isSaveEnabled: Boolean
)

sealed interface NumericValueField {
    /** The value of the edited entry, not edited yet; the GUI writes it with the decimal separator of the locale. */
    data class Stored(val value: BigDecimal) : NumericValueField

    /** The text the user typed. */
    data class Typed(val text: String) : NumericValueField
}

/**
 * The time picker of the form at [time], the time it shows. Its OK (UI-ENTRYFORM-TIME-OK) is disabled while [time]
 * would put a changed moment after now, and then the message "Time cannot be after now" stands in the picker
 * (`docs/UX.md` section 4).
 */
data class FormTimePicker(val time: LocalTime, val isOkEnabled: Boolean)

/** The messages at the fields (`docs/UX.md` section 5, validations of the forms). */
enum class NumericEntryFormMessage {
    /** "Value must be above 0" (BHV-ENTRY-R5, BHV-ENTRY-9a). */
    VALUE_NOT_ABOVE_ZERO,

    /** "The smallest value is 0.001" (BHV-ENTRY-9c). */
    VALUE_BELOW_SMALLEST,

    /** "Time cannot be after now", at the time field (BHV-ENTRY-R5, BHV-ENTRY-17, 21b). */
    TIME_AFTER_NOW
}
