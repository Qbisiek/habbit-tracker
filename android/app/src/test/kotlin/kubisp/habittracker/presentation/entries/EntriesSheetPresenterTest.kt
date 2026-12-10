package kubisp.habittracker.presentation.entries

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
import kubisp.habittracker.domain.undo.UndoOffer
import kubisp.habittracker.domain.undo.UndoOperations
import kubisp.habittracker.presentation.entryform.NumericEntryFormPresenter
import kubisp.habittracker.presentation.entryform.NumericValueField
import kubisp.habittracker.presentation.unit.UnitLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EntriesSheetPresenterTest {
    private val storage = FakeStorage()
    private val lock = DomainLock()

    // 11 Nov 2026, 10:00 in Europe/Warsaw (UTC+1).
    private val clock = FakeClock(start = Instant.parse("2026-11-11T09:00:00Z"))
    private val today = LocalDate.of(2026, 11, 11)
    private val water = aHabit(name = "Water")
    private val litres = UnitLabel.BuiltIn("l")

    @Test
    fun `the sheet is closed until it is opened`() = runTest {
        val sheet = givenSheet()

        assertNull(sheet.presenter.state.value)
    }

    @Test
    fun `REQ-M5 the sheet lists the entries of the habit on the selected date by time, to the minute`() = runTest {
        val sheet = givenSheet()
        val late = givenEntry("0.3", LocalDateTime.of(2026, 11, 10, 13, 30, 20))
        val early = givenEntry("0.25", LocalDateTime.of(2026, 11, 10, 8, 0))
        givenEntry("1", LocalDateTime.of(2026, 11, 9, 8, 0))
        givenOtherHabitEntry(LocalDateTime.of(2026, 11, 10, 9, 0))

        sheet.open(LocalDate.of(2026, 11, 10))

        assertEquals(
            EntriesSheetState(
                habitName = "Water",
                date = LocalDate.of(2026, 11, 10),
                unit = litres,
                entries = listOf(
                    EntryItem(early.id.value, LocalTime.of(8, 0), decimal("0.25").toBigDecimal()),
                    EntryItem(late.id.value, LocalTime.of(13, 30), decimal("0.3").toBigDecimal())
                ),
                canAddEntries = true
            ),
            sheet.presenter.state.value
        )
    }

    @Test
    fun `a new entry of the date appears in the open sheet`() = runTest {
        val sheet = givenSheet()
        sheet.open(today)

        val entry = givenEntry("1", LocalDateTime.of(2026, 11, 11, 9, 0))
        runCurrent()

        assertEquals(listOf(entry.id.value), shownIds(sheet))
    }

    @Test
    fun `Add opens the form of a new entry on the date of the sheet`() = runTest {
        val sheet = givenSheet()
        sheet.open(LocalDate.of(2026, 11, 5))

        sheet.presenter.onAction(EntriesSheetAction.Add)

        val form = sheet.form.state.value
        assertEquals(NumericValueField.Typed(""), form?.value)
        assertEquals(LocalDate.of(2026, 11, 5) to LocalTime.NOON, form?.let { it.date to it.time })
    }

    @Test
    fun `BHV-ENTRY-18 on a date after today the sheet has no Add and Add opens no form`() = runTest {
        val sheet = givenSheet()
        sheet.open(LocalDate.of(2026, 11, 12))

        sheet.presenter.onAction(EntriesSheetAction.Add)

        assertFalse(sheet.presenter.state.value?.canAddEntries ?: true)
        assertNull(sheet.form.state.value)
    }

    @Test
    fun `a sheet of tomorrow gets Add when tomorrow becomes today`() = runTest {
        val sheet = givenSheet()
        sheet.open(LocalDate.of(2026, 11, 12))

        clock.setNow(Instant.parse("2026-11-11T23:00:01Z"))
        runCurrent()

        assertTrue(sheet.presenter.state.value?.canAddEntries ?: false)
    }

    @Test
    fun `BHV-ENTRY-R6 tapping an entry opens the form filled with its values`() = runTest {
        val sheet = givenSheet()
        val entry = givenEntry("0.25", LocalDateTime.of(2026, 11, 10, 8, 30))
        sheet.open(LocalDate.of(2026, 11, 10))

        sheet.presenter.onAction(EntriesSheetAction.Edit(entry.id.value))

        val form = sheet.form.state.value
        assertEquals(NumericValueField.Stored(entry.value.toBigDecimal()), form?.value)
        assertEquals(LocalDate.of(2026, 11, 10) to LocalTime.of(8, 30), form?.let { it.date to it.time })
    }

    @Test
    fun `BHV-ENTRY-22a deleting an entry removes it from the list at once and offers its undo`() = runTest {
        val sheet = givenSheet()
        val kept = givenEntry("0.5", LocalDateTime.of(2026, 11, 11, 8, 0))
        val deleted = givenEntry("0.75", LocalDateTime.of(2026, 11, 11, 9, 0))
        sheet.open(today)

        sheet.presenter.onAction(EntriesSheetAction.Delete(deleted.id.value))
        runCurrent()

        assertEquals(listOf(kept.id.value), shownIds(sheet))
        assertEquals(UndoOffer.DeletedEntry(deleted), sheet.undo.offer.value)
    }

    @Test
    fun `BHV-ENTRY-22b Undo brings the deleted entry back into the open sheet`() = runTest {
        val sheet = givenSheet()
        val deleted = givenEntry("0.75", LocalDateTime.of(2026, 11, 11, 9, 0))
        sheet.open(today)
        sheet.presenter.onAction(EntriesSheetAction.Delete(deleted.id.value))
        runCurrent()

        sheet.undo.undo()
        runCurrent()

        assertEquals(listOf(deleted.id.value), shownIds(sheet))
    }

    @Test
    fun `BHV-ENTRY-21c an entry on a date after today can be deleted`() = runTest {
        val sheet = givenSheet()
        val entry = givenEntry("0.25", LocalDateTime.of(2026, 11, 12, 8, 30))
        sheet.open(LocalDate.of(2026, 11, 12))

        sheet.presenter.onAction(EntriesSheetAction.Delete(entry.id.value))
        runCurrent()

        assertEquals(emptyList<Any>(), shownIds(sheet))
    }

    @Test
    fun `Close closes the sheet`() = runTest {
        val sheet = givenSheet()
        sheet.open(today)

        sheet.presenter.onAction(EntriesSheetAction.Close)
        runCurrent()

        assertNull(sheet.presenter.state.value)
    }

    private suspend fun TestScope.givenSheet(): Sheet {
        storage.saveHabit(water)
        return Sheet(this)
    }

    private inner class Sheet(private val testScope: TestScope) {
        private val currentUndoOffer = CurrentUndoOffer(lock, clock, testScope.backgroundScope)
        private val operations = EntryOperations(lock, storage, storage, clock, currentUndoOffer)
        val undo = UndoOperations(lock, storage, currentUndoOffer)
        val form = NumericEntryFormPresenter(operations, clock, testScope.backgroundScope)
        val presenter = EntriesSheetPresenter(storage, operations, clock, form, testScope.backgroundScope)

        init {
            testScope.backgroundScope.launch(UnconfinedTestDispatcher(testScope.testScheduler)) {
                presenter.state.collect {}
            }
        }

        fun open(date: LocalDate) {
            presenter.open(water.id, water.name, litres, date)
            testScope.runCurrent()
        }
    }

    private suspend fun givenEntry(value: String, dateTime: LocalDateTime, habit: Habit = water): Entry.Numeric =
        aNumericEntry(habit.id, value = decimal(value), dateTime = dateTime).also { storage.add(it) }

    private suspend fun givenOtherHabitEntry(dateTime: LocalDateTime) {
        val other = aHabit(name = "Reading").also { storage.saveHabit(it) }
        givenEntry("5", dateTime, other)
    }

    private fun shownIds(sheet: Sheet) = sheet.presenter.state.value?.entries?.map { it.entryId }
}
