package kubisp.habittracker.persistence.entry

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID
import kubisp.habittracker.domain.entry.Entry
import kubisp.habittracker.domain.entry.EntryId
import kubisp.habittracker.domain.habit.HabitId
import kubisp.habittracker.persistence.NOT_YET_ADDED
import kubisp.habittracker.persistence.exactDecimalFromStored
import kubisp.habittracker.persistence.toStored

// Stored codes are fixed strings, not class names, so renaming a Kotlin class does not change stored data.
private const val BINARY = "binary"
private const val NUMERIC = "numeric"
private const val DURATION = "duration"

fun Entry.toRow(addedOrder: Long = NOT_YET_ADDED): EntryRow {
    val id = id.value.toString()
    val habitId = habitId.value.toString()
    return when (this) {
        is Entry.Binary -> EntryRow(addedOrder, id, habitId, type = BINARY, date = date.toString())

        is Entry.Numeric -> EntryRow(
            addedOrder,
            id,
            habitId,
            type = NUMERIC,
            date = dateTime.toLocalDate().toString(),
            time = dateTime.toLocalTime().toString(),
            value = value.toStored()
        )

        is Entry.Duration -> EntryRow(
            addedOrder,
            id,
            habitId,
            type = DURATION,
            startSecond = start.epochSecond,
            lengthSeconds = length.seconds
        )
    }
}

fun EntryRow.toDomain(): Entry {
    val id = EntryId(UUID.fromString(id))
    val habitId = HabitId(UUID.fromString(habitId))
    return when (type) {
        BINARY -> Entry.Binary(id, habitId, LocalDate.parse(column(date, "date")))

        NUMERIC -> Entry.Numeric(
            id,
            habitId,
            value = exactDecimalFromStored(column(value, "value")),
            dateTime = LocalDateTime.of(LocalDate.parse(column(date, "date")), LocalTime.parse(column(time, "time")))
        )

        DURATION -> Entry.Duration(
            id,
            habitId,
            start = Instant.ofEpochSecond(column(startSecond, "start_second")),
            length = Duration.ofSeconds(column(lengthSeconds, "length_seconds"))
        )

        else -> error("Unknown stored entry type: $type")
    }
}

private fun <T : Any> EntryRow.column(stored: T?, name: String): T =
    checkNotNull(stored) { "Entry $id of type $type has no $name" }
