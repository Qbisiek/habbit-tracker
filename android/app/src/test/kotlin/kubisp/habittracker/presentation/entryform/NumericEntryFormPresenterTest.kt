package kubisp.habittracker.presentation.entryform

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kubisp.habittracker.domain.entry.Entry
import kubisp.habittracker.domain.entry.EntryOperations
import kubisp.habittracker.domain.fake.FakeClock
import kubisp.habittracker.domain.fake.FakeStorage
import kubisp.habittracker.domain.fake.aHabit
import kubisp.habittracker.domain.fake.aNumericEntry
import kubisp.habittracker.domain.fake.decimal
import kubisp.habittracker.domain.habit.Habit
import kubisp.habittracker.domain.operation.DomainLock
import kubisp.habittracker.domain.undo.CurrentUndoOffer
import kubisp.habittracker.presentation.unit.UnitLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NumericEntryFormPresenterTest {
    private val storage = FakeStorage()

    // 11 Nov 2026, 10:00:42 in Europe/Warsaw (UTC+1).
    private val clock = FakeClock(start = Instant.parse("2026-11-11T09:00:42Z"))
    private val today = LocalDate.of(2026, 11, 11)
    private val water = aHabit(name = "Water")
    private val litres = UnitLabel.BuiltIn("l")

    @Test
    fun `the form is closed until it is opened`() = runTest {
        val form = givenForm()

        assertNull(form.state.value)
    }

    @Test
    fun `a new form opens with an empty value, the default moment, no message and Save disabled`() = runTest {
        val form = givenForm()

        form.openNew(water.id, "Water", litres, today)

        assertEquals(
            NumericEntryFormState(
                habitName = "Water",
                unit = litres,
                value = NumericValueField.Typed(""),
                date = today,
                time = LocalTime.of(10, 0),
                latestDate = today,
                timePicker = null,
                messages = emptySet(),
                isSaveEnabled = false
            ),
            form.state.value
        )
    }

    @Test
    fun `a new form on a past date opens at 12 00 of that date`() = runTest {
        val form = givenOpenForm(date = LocalDate.of(2026, 11, 5))

        assertEquals(LocalDate.of(2026, 11, 5) to LocalTime.NOON, form.state.value?.let { it.date to it.time })
    }

    @Test
    fun `BHV-ENTRY-R5 a value above 0 enables Save, with a comma or a dot`() = runTest {
        val form = givenOpenForm()

        form.onAction(NumericEntryFormAction.ValueChanged("0,5"))
        val withComma = form.state.value?.isSaveEnabled
        form.onAction(NumericEntryFormAction.ValueChanged("0.5"))
        val withDot = form.state.value?.isSaveEnabled

        assertEquals(listOf(true, true), listOf(withComma, withDot))
    }

    @Test
    fun `BHV-ENTRY-9a a value of 0 keeps Save disabled with the message at the value`() = runTest {
        val form = givenOpenForm()

        form.onAction(NumericEntryFormAction.ValueChanged("0"))

        assertFalse(form.state.value?.isSaveEnabled ?: true)
        assertEquals(setOf(NumericEntryFormMessage.VALUE_NOT_ABOVE_ZERO), form.state.value?.messages)
    }

    @Test
    fun `BHV-ENTRY-9c a value that rounds to 0 keeps Save disabled with the message of the smallest value`() = runTest {
        val form = givenOpenForm()

        form.onAction(NumericEntryFormAction.ValueChanged("0.0004"))

        assertFalse(form.state.value?.isSaveEnabled ?: true)
        assertEquals(setOf(NumericEntryFormMessage.VALUE_BELOW_SMALLEST), form.state.value?.messages)
    }

    @Test
    fun `a value typed and deleted again shows the message, because the field was touched`() = runTest {
        val form = givenOpenForm()

        form.onAction(NumericEntryFormAction.ValueChanged("1"))
        form.onAction(NumericEntryFormAction.ValueChanged(""))

        assertEquals(setOf(NumericEntryFormMessage.VALUE_NOT_ABOVE_ZERO), form.state.value?.messages)
    }

    @Test
    fun `an edit that the input filter does not allow is not taken`() = runTest {
        val form = givenOpenForm()
        form.onAction(NumericEntryFormAction.ValueChanged("1"))

        form.onAction(NumericEntryFormAction.ValueChanged("-1"))

        assertEquals(NumericValueField.Typed("1"), form.state.value?.value)
    }

    @Test
    fun `BHV-ENTRY-R8 Save adds one entry of the typed value at now cut to the minute on today's date`() = runTest {
        val form = givenOpenForm(date = today)
        form.onAction(NumericEntryFormAction.ValueChanged("1,5"))

        form.onAction(NumericEntryFormAction.Save)
        runCurrent()

        assertEquals(listOf(decimal("1.5") to LocalDateTime.of(2026, 11, 11, 10, 0)), storedEntries())
        assertNull(form.state.value)
    }

    @Test
    fun `REQ-M5 Save on a past date adds the entry on that date at 12 00`() = runTest {
        val form = givenOpenForm(date = LocalDate.of(2026, 11, 5))
        form.onAction(NumericEntryFormAction.ValueChanged("2"))

        form.onAction(NumericEntryFormAction.Save)
        runCurrent()

        assertEquals(listOf(decimal("2") to LocalDateTime.of(2026, 11, 5, 12, 0)), storedEntries())
    }

    @Test
    fun `REQ-M5 a date and a time chosen in the form are the moment of the new entry`() = runTest {
        val form = givenOpenForm(date = today)
        form.onAction(NumericEntryFormAction.ValueChanged("2"))

        form.onAction(NumericEntryFormAction.DateChanged(LocalDate.of(2026, 11, 3)))
        chooseTime(form, LocalTime.of(18, 45))
        form.onAction(NumericEntryFormAction.Save)
        runCurrent()

        assertEquals(listOf(decimal("2") to LocalDateTime.of(2026, 11, 3, 18, 45)), storedEntries())
    }

    @Test
    fun `the date picker greys out the days after today`() = runTest {
        val form = givenOpenForm(date = LocalDate.of(2026, 11, 5))

        assertEquals(today, form.state.value?.latestDate)
    }

    @Test
    fun `BHV-ENTRY-R5 the date picker of an entry after today keeps its stored date selectable`() = runTest {
        val form = givenEditForm(givenEntryAfterNow())

        assertEquals(LocalDate.of(2026, 11, 12), form.state.value?.latestDate)
    }

    @Test
    fun `BHV-ENTRY-17 the OK of the time picker is disabled while the chosen time is after now`() = runTest {
        val form = givenOpenForm(date = today)
        form.onAction(NumericEntryFormAction.OpenTimePicker)

        form.onAction(NumericEntryFormAction.TimePickerChanged(LocalTime.of(14, 0)))
        val atFourteen = form.state.value?.timePicker
        form.onAction(NumericEntryFormAction.ConfirmTimePicker)

        assertEquals(FormTimePicker(LocalTime.of(14, 0), isOkEnabled = false), atFourteen)
        assertEquals(LocalTime.of(10, 0), form.state.value?.time)
    }

    @Test
    fun `the time picker opens at the time of the form and Cancel keeps that time`() = runTest {
        val form = givenOpenForm(date = today)

        form.onAction(NumericEntryFormAction.OpenTimePicker)
        val opened = form.state.value?.timePicker
        form.onAction(NumericEntryFormAction.TimePickerChanged(LocalTime.of(9, 15)))
        form.onAction(NumericEntryFormAction.CloseTimePicker)

        assertEquals(FormTimePicker(LocalTime.of(10, 0), isOkEnabled = true), opened)
        assertNull(form.state.value?.timePicker)
        assertEquals(LocalTime.of(10, 0), form.state.value?.time)
    }

    @Test
    fun `BHV-ENTRY-17 only the date changed to today puts the moment after now - Save disabled, message at the time`() =
        runTest {
            val form = givenOpenForm(date = LocalDate.of(2026, 11, 10))
            form.onAction(NumericEntryFormAction.ValueChanged("1"))

            form.onAction(NumericEntryFormAction.DateChanged(today))

            assertFalse(form.state.value?.isSaveEnabled ?: true)
            assertEquals(setOf(NumericEntryFormMessage.TIME_AFTER_NOW), form.state.value?.messages)
        }

    @Test
    fun `an edited entry opens with its value, date and time and Save enabled`() = runTest {
        val entry = givenEntry("2", LocalDateTime.of(2026, 11, 10, 8, 30, 15))
        val form = givenForm()

        form.openEdit(entry, "Water", litres)

        assertEquals(
            NumericEntryFormState(
                habitName = "Water",
                unit = litres,
                value = NumericValueField.Stored(decimal("2").toBigDecimal()),
                date = LocalDate.of(2026, 11, 10),
                time = LocalTime.of(8, 30),
                latestDate = today,
                timePicker = null,
                messages = emptySet(),
                isSaveEnabled = true
            ),
            form.state.value
        )
    }

    @Test
    fun `BHV-ENTRY-12a an edit to 3 l replaces the value, the entry keeps its identity and moment`() = runTest {
        val entry = givenEntry("2", LocalDateTime.of(2026, 11, 10, 8, 30, 15))
        val form = givenEditForm(entry)

        form.onAction(NumericEntryFormAction.ValueChanged("3"))
        form.onAction(NumericEntryFormAction.Save)
        runCurrent()

        assertEquals(listOf(entry.copy(value = decimal("3"))), storedNumericEntries())
        assertNull(form.state.value)
    }

    @Test
    fun `BHV-ENTRY-12b an edit to 0 keeps Save disabled with the message and the entry stays 2 l`() = runTest {
        val entry = givenEntry("2", LocalDateTime.of(2026, 11, 10, 8, 30))
        val form = givenEditForm(entry)

        form.onAction(NumericEntryFormAction.ValueChanged("0"))
        form.onAction(NumericEntryFormAction.Save)
        runCurrent()

        assertFalse(form.state.value?.isSaveEnabled ?: true)
        assertEquals(setOf(NumericEntryFormMessage.VALUE_NOT_ABOVE_ZERO), form.state.value?.messages)
        assertEquals(listOf(entry), storedNumericEntries())
    }

    @Test
    fun `a stored value typed again with a comma does not touch the field`() = runTest {
        val form = givenEditForm(givenEntry("2", LocalDateTime.of(2026, 11, 10, 8, 30)))

        form.onAction(NumericEntryFormAction.ValueChanged("2,"))
        form.onAction(NumericEntryFormAction.ValueChanged("2,0"))

        assertTrue(form.state.value?.isSaveEnabled ?: false)
        assertEquals(emptySet<NumericEntryFormMessage>(), form.state.value?.messages)
    }

    @Test
    fun `BHV-ENTRY-21a an entry after now opens with Save enabled and its value can be edited`() = runTest {
        val entry = givenEntryAfterNow()
        val form = givenEditForm(entry)

        val isSaveEnabledAtOpening = form.state.value?.isSaveEnabled
        form.onAction(NumericEntryFormAction.ValueChanged("0.3"))
        form.onAction(NumericEntryFormAction.Save)
        runCurrent()

        assertEquals(true, isSaveEnabledAtOpening)
        assertEquals(listOf(entry.copy(value = decimal("0.3"))), storedNumericEntries())
    }

    @Test
    fun `BHV-ENTRY-21b the time of an entry after now cannot be changed to 08 45`() = runTest {
        val form = givenEditForm(givenEntryAfterNow())
        form.onAction(NumericEntryFormAction.OpenTimePicker)

        form.onAction(NumericEntryFormAction.TimePickerChanged(LocalTime.of(8, 45)))

        assertEquals(FormTimePicker(LocalTime.of(8, 45), isOkEnabled = false), form.state.value?.timePicker)
    }

    @Test
    fun `BHV-ENTRY-21d the time set back to 08 30 is not changed, so the edited value is saved`() = runTest {
        val entry = givenEntryAfterNow()
        val form = givenEditForm(entry)
        form.onAction(NumericEntryFormAction.OpenTimePicker)
        form.onAction(NumericEntryFormAction.TimePickerChanged(LocalTime.of(8, 45)))

        form.onAction(NumericEntryFormAction.TimePickerChanged(LocalTime.of(8, 30)))
        form.onAction(NumericEntryFormAction.ConfirmTimePicker)
        form.onAction(NumericEntryFormAction.ValueChanged("0.3"))
        form.onAction(NumericEntryFormAction.Save)
        runCurrent()

        assertEquals(listOf(entry.copy(value = decimal("0.3"))), storedNumericEntries())
    }

    @Test
    fun `REQ-M5 the date of an edited entry is moved to another past day and keeps its time with its seconds`() =
        runTest {
            val entry = givenEntry("2", LocalDateTime.of(2026, 11, 10, 8, 30, 15))
            val form = givenEditForm(entry)

            form.onAction(NumericEntryFormAction.DateChanged(LocalDate.of(2026, 11, 8)))
            form.onAction(NumericEntryFormAction.Save)
            runCurrent()

            assertEquals(
                listOf(entry.copy(dateTime = LocalDateTime.of(2026, 11, 8, 8, 30, 15))),
                storedNumericEntries()
            )
        }

    @Test
    fun `a form opened before midnight and saved after it adds the entry at the moment of opening`() = runTest {
        clock.setNow(Instant.parse("2026-11-11T22:59:30Z"))
        val form = givenOpenForm(date = today)
        form.onAction(NumericEntryFormAction.ValueChanged("1"))
        clock.setNow(Instant.parse("2026-11-11T23:01:00Z"))

        form.onAction(NumericEntryFormAction.Save)
        runCurrent()

        assertEquals(listOf(decimal("1") to LocalDateTime.of(2026, 11, 11, 23, 59)), storedEntries())
    }

    @Test
    fun `Save with Save disabled adds nothing and keeps the form open`() = runTest {
        val form = givenOpenForm()
        form.onAction(NumericEntryFormAction.ValueChanged("0"))

        form.onAction(NumericEntryFormAction.Save)
        runCurrent()

        assertEquals(emptyList<Any>(), storedEntries())
        assertTrue(form.state.value != null)
    }

    @Test
    fun `a double Save adds one entry`() = runTest {
        val form = givenOpenForm()
        form.onAction(NumericEntryFormAction.ValueChanged("1"))

        form.onAction(NumericEntryFormAction.Save)
        form.onAction(NumericEntryFormAction.Save)
        runCurrent()

        assertEquals(1, storedEntries().size)
    }

    @Test
    fun `Close closes the form without adding an entry`() = runTest {
        val form = givenOpenForm()
        form.onAction(NumericEntryFormAction.ValueChanged("1"))

        form.onAction(NumericEntryFormAction.Close)
        runCurrent()

        assertNull(form.state.value)
        assertEquals(emptyList<Any>(), storedEntries())
    }

    @Test
    fun `a form opened again starts with an empty value`() = runTest {
        val form = givenOpenForm()
        form.onAction(NumericEntryFormAction.ValueChanged("1"))
        form.onAction(NumericEntryFormAction.Close)

        form.openNew(water.id, "Water", litres, today)

        assertEquals(NumericValueField.Typed(""), form.state.value?.value)
    }

    private fun chooseTime(form: NumericEntryFormPresenter, time: LocalTime) {
        form.onAction(NumericEntryFormAction.OpenTimePicker)
        form.onAction(NumericEntryFormAction.TimePickerChanged(time))
        form.onAction(NumericEntryFormAction.ConfirmTimePicker)
    }

    private suspend fun TestScope.givenOpenForm(date: LocalDate = today): NumericEntryFormPresenter {
        storage.saveHabit(water)
        return givenForm().also { it.openNew(water.id, water.name, litres, date) }
    }

    private fun TestScope.givenEditForm(entry: Entry.Numeric): NumericEntryFormPresenter =
        givenForm().also { it.openEdit(entry, water.name, litres) }

    private fun TestScope.givenForm(): NumericEntryFormPresenter {
        val lock = DomainLock()
        val operations = EntryOperations(lock, storage, storage, clock, CurrentUndoOffer(lock, clock, backgroundScope))
        return NumericEntryFormPresenter(operations, clock, backgroundScope)
    }

    private suspend fun givenEntry(value: String, dateTime: LocalDateTime): Entry.Numeric {
        storage.saveHabit(water)
        return aNumericEntry(water.id, value = decimal(value), dateTime = dateTime).also { storage.add(it) }
    }

    // BHV-ENTRY-21a: made at 08:30 on 12 Nov in Pacific/Auckland; the device is now in Europe/Warsaw, 11 Nov 21:00.
    private suspend fun givenEntryAfterNow(): Entry.Numeric {
        clock.setNow(Instant.parse("2026-11-11T20:00:00Z"))
        return givenEntry("0.25", LocalDateTime.of(2026, 11, 12, 8, 30))
    }

    private suspend fun storedNumericEntries(habit: Habit = water): List<Entry.Numeric> = storage
        .entriesOverlapping(habit.id, LocalDate.of(2026, 1, 1)..LocalDate.of(2026, 12, 31), ZoneId.of("Europe/Warsaw"))
        .first()
        .filterIsInstance<Entry.Numeric>()

    private suspend fun storedEntries(habit: Habit = water) =
        storedNumericEntries(habit).map { it.value to it.dateTime }
}
