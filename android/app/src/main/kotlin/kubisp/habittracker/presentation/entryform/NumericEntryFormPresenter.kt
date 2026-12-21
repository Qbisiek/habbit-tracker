package kubisp.habittracker.presentation.entryform

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kubisp.habittracker.domain.decimal.isAllowedDecimalInput
import kubisp.habittracker.domain.decimal.parseDecimalInput
import kubisp.habittracker.domain.entry.Entry
import kubisp.habittracker.domain.entry.EntryOperations
import kubisp.habittracker.domain.entry.NumericEntryDraft
import kubisp.habittracker.domain.entry.NumericEntryProblem
import kubisp.habittracker.domain.entry.NumericEntryResult
import kubisp.habittracker.domain.entry.defaultMomentOfNewEntry
import kubisp.habittracker.domain.entry.numericEntryProblems
import kubisp.habittracker.domain.habit.HabitId
import kubisp.habittracker.domain.port.Clock
import kubisp.habittracker.presentation.unit.UnitLabel

/**
 * UI-ENTRYFORM-NUMERIC (`docs/UX.md` section 4) of a new entry, opened from the Day row or the entries sheet, or of
 * an entry edited from the sheet. A new entry gets the default moment of the selected date, taken when the form opens
 * (`docs/DESIGN.md` section 5.8), so a form saved after midnight keeps the date it was opened on with its time. The
 * rules come from the Domain validation of the draft, also for the OK of the time picker; this object only tracks
 * which fields are touched, so a message appears only after a field of its rule was changed (`docs/UX.md` section 1,
 * "Rejected"). [scope] is the scope of its holder.
 */
class NumericEntryFormPresenter(
    private val entryOperations: EntryOperations,
    private val clock: Clock,
    private val scope: CoroutineScope
) {
    private var input: FormInput? = null
    private val mutableState = MutableStateFlow<NumericEntryFormState?>(null)

    /** Null while the form is closed. */
    val state: StateFlow<NumericEntryFormState?> = mutableState.asStateFlow()

    /** Opens an empty form of a new entry of the habit on [date]. */
    fun openNew(habitId: HabitId, habitName: String, unit: UnitLabel, date: LocalDate) {
        val moment = defaultMomentOfNewEntry(date, clock.now(), clock.timeZone())
        replaceInput(
            FormInput(habitId, habitName, unit, stored = null, openedAt = moment, value = NumericValueField.Typed(""))
        )
    }

    /** Opens the form filled with the values of [entry] (BHV-ENTRY-R6). */
    fun openEdit(entry: Entry.Numeric, habitName: String, unit: UnitLabel) {
        val value = NumericValueField.Stored(entry.value.toBigDecimal())
        replaceInput(
            FormInput(entry.habitId, habitName, unit, stored = entry, openedAt = entry.dateTime, value = value)
        )
    }

    fun onAction(action: NumericEntryFormAction) {
        when (action) {
            is NumericEntryFormAction.ValueChanged -> changeValue(action.text)
            is NumericEntryFormAction.DateChanged -> updateInput { copy(date = action.date).touchingMoment() }
            NumericEntryFormAction.OpenTimePicker -> updateInput { copy(timePickerTime = time) }
            is NumericEntryFormAction.TimePickerChanged -> changeTimePickerTime(action.time)
            NumericEntryFormAction.ConfirmTimePicker -> confirmTimePicker()
            NumericEntryFormAction.CloseTimePicker -> updateInput { copy(timePickerTime = null) }
            NumericEntryFormAction.Save -> save()
            NumericEntryFormAction.Close -> replaceInput(null)
        }
    }

    private fun changeValue(text: String) {
        if (!isAllowedDecimalInput(text)) return
        updateInput {
            copy(value = NumericValueField.Typed(text), isValueTouched = isValueTouched || !hasOpeningValue(text))
        }
    }

    private fun changeTimePickerTime(time: LocalTime) {
        updateInput { if (timePickerTime == null) this else copy(timePickerTime = time) }
    }

    private fun confirmTimePicker() {
        val current = input ?: return
        val chosen = current.timePickerTime ?: return
        if (!isTimeAllowed(current, chosen)) return
        updateInput { copy(time = chosen, timePickerTime = null).touchingMoment() }
    }

    private fun save() {
        val current = input ?: return
        if (mutableState.value?.isSaveEnabled != true) return
        updateInput { copy(isSaving = true) }
        val draft = draftOf(current)
        scope.launch {
            // The user may leave the screen while the entry is written; the write is finished all the same.
            val result = withContext(NonCancellable) { write(current, draft) }
            afterSave(result)
        }
    }

    private suspend fun write(input: FormInput, draft: NumericEntryDraft): NumericEntryResult = when (input.stored) {
        null -> entryOperations.addNumericEntry(input.habitId, draft)
        else -> entryOperations.editNumericEntry(input.stored, draft)
    }

    // Save is enabled only for a valid draft, so a rejection (the moment passed now) keeps the form open with its
    // messages shown at once.
    private fun afterSave(result: NumericEntryResult) {
        when (result) {
            is NumericEntryResult.Saved -> replaceInput(null)

            is NumericEntryResult.Rejected -> updateInput {
                copy(isSaving = false, isValueTouched = true, isMomentTouched = true)
            }
        }
    }

    private fun updateInput(change: FormInput.() -> FormInput) {
        val current = input ?: return
        replaceInput(current.change())
    }

    private fun replaceInput(newInput: FormInput?) {
        input = newInput
        mutableState.value = newInput?.let { stateOf(it) }
    }

    private fun stateOf(input: FormInput): NumericEntryFormState {
        val problems = problemsOf(draftOf(input), input)
        return NumericEntryFormState(
            habitName = input.habitName,
            unit = input.unit,
            value = input.value,
            date = input.date,
            time = input.time.truncatedTo(ChronoUnit.MINUTES),
            latestDate = latestDateOf(input),
            timePicker = input.timePickerTime?.let { FormTimePicker(it, isOkEnabled = isTimeAllowed(input, it)) },
            messages = problems.mapNotNull { messageOf(it, input) }.toSet(),
            isSaveEnabled = problems.isEmpty() && !input.isSaving
        )
    }

    // Days after today are greyed out; the stored date of an entry after today stays selectable, since a date set back
    // to its stored value is not changed (BHV-ENTRY-R5, BHV-ENTRY-21d). Domain still checks a changed moment.
    private fun latestDateOf(input: FormInput): LocalDate {
        val today = clock.now().atZone(clock.timeZone()).toLocalDate()
        val storedDate = input.stored?.dateTime?.toLocalDate() ?: return today
        return maxOf(today, storedDate)
    }

    private fun isTimeAllowed(input: FormInput, time: LocalTime): Boolean =
        NumericEntryProblem.MOMENT_AFTER_NOW !in problemsOf(draftOf(input).copy(time = time), input)

    private fun problemsOf(draft: NumericEntryDraft, input: FormInput): Set<NumericEntryProblem> =
        numericEntryProblems(draft, input.stored, clock.now(), clock.timeZone())
}

/**
 * [stored]: the edited entry, or null for a new one. [openedAt]: the moment the form opened with, so a field is
 * touched once it has differed from it. [time] keeps the stored seconds until the user chooses a time.
 */
private data class FormInput(
    val habitId: HabitId,
    val habitName: String,
    val unit: UnitLabel,
    val stored: Entry.Numeric?,
    val openedAt: LocalDateTime,
    val value: NumericValueField,
    val date: LocalDate = openedAt.toLocalDate(),
    val time: LocalTime = openedAt.toLocalTime(),
    val timePickerTime: LocalTime? = null,
    val isValueTouched: Boolean = false,
    val isMomentTouched: Boolean = false,
    val isSaving: Boolean = false
) {
    // The value the field opened with, also when typed again in another form ("2" and "2,0").
    fun hasOpeningValue(text: String): Boolean {
        val storedValue = stored?.value?.toBigDecimal() ?: return text.isEmpty()
        return parseDecimalInput(text)?.compareTo(storedValue) == 0
    }

    // The date and time are the fields of one rule (`docs/UX.md` section 1, a rule on two fields).
    fun touchingMoment(): FormInput {
        val isAtOpening = date == openedAt.toLocalDate() &&
            time.truncatedTo(ChronoUnit.MINUTES) == openedAt.toLocalTime().truncatedTo(ChronoUnit.MINUTES)
        return copy(isMomentTouched = isMomentTouched || !isAtOpening)
    }
}

private fun draftOf(input: FormInput): NumericEntryDraft = NumericEntryDraft(
    value = when (val value = input.value) {
        is NumericValueField.Stored -> value.value.toPlainString()
        is NumericValueField.Typed -> value.text
    },
    date = input.date,
    time = input.time
)

private fun messageOf(problem: NumericEntryProblem, input: FormInput): NumericEntryFormMessage? = when (problem) {
    NumericEntryProblem.VALUE_NOT_ABOVE_ZERO ->
        NumericEntryFormMessage.VALUE_NOT_ABOVE_ZERO.takeIf { input.isValueTouched }

    NumericEntryProblem.VALUE_BELOW_SMALLEST ->
        NumericEntryFormMessage.VALUE_BELOW_SMALLEST.takeIf { input.isValueTouched }

    NumericEntryProblem.MOMENT_AFTER_NOW -> NumericEntryFormMessage.TIME_AFTER_NOW.takeIf { input.isMomentTouched }
}
