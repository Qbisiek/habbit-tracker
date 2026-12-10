package kubisp.habittracker.persistence.entry

import androidx.room.withTransaction
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kubisp.habittracker.domain.entry.Entry
import kubisp.habittracker.domain.entry.EntryId
import kubisp.habittracker.domain.habit.HabitId
import kubisp.habittracker.domain.port.Entries
import kubisp.habittracker.persistence.HabitTrackerDatabase

class RoomEntries(private val database: HabitTrackerDatabase) : Entries {
    private val dao = database.entryDao()

    // Room emits again on every write of the table; distinctUntilChanged drops the repeats of an unchanged result.
    override fun entriesOverlapping(
        habitId: HabitId,
        days: ClosedRange<LocalDate>,
        timeZone: ZoneId
    ): Flow<List<Entry>> = dao.entriesOverlapping(
        habitId = habitId.value.toString(),
        firstDay = days.start.toString(),
        lastDay = days.endInclusive.toString(),
        rangeStartSecond = days.start.startInstantIn(timeZone).epochSecond,
        rangeEndSecond = days.endInclusive.plusDays(1).startInstantIn(timeZone).epochSecond
    )
        .map { rows -> rows.map { it.toDomain() } }
        .distinctUntilChanged()

    override suspend fun add(entry: Entry) {
        dao.insert(entry.toRow())
    }

    override suspend fun edit(entry: Entry) = database.withTransaction {
        val addedOrder = dao.addedOrderOf(entry.id.value.toString()) ?: return@withTransaction
        dao.update(entry.toRow(addedOrder))
    }

    override suspend fun delete(id: EntryId) {
        dao.delete(id.value.toString())
    }

    // atStartOfDay also gives the first valid time of a day whose midnight falls into a clock change gap.
    private fun LocalDate.startInstantIn(timeZone: ZoneId): Instant = atStartOfDay(timeZone).toInstant()
}
