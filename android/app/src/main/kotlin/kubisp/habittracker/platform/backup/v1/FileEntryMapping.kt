package kubisp.habittracker.platform.backup.v1

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import kubisp.habittracker.domain.entry.Entry
import kubisp.habittracker.domain.entry.EntryId

internal fun Entry.toFile(): FileEntry = when (this) {
    is Entry.Binary -> FileEntry.Binary(id = id.toFile(), habitId = habitId.toFile(), date = date.toString())

    is Entry.Numeric -> FileEntry.Numeric(
        id = id.toFile(),
        habitId = habitId.toFile(),
        value = value.toFile(),
        dateTime = dateTime.toString()
    )

    is Entry.Duration -> FileEntry.Duration(
        id = id.toFile(),
        habitId = habitId.toFile(),
        start = start.toString(),
        lengthSeconds = length.seconds
    )
}

// A start with a fraction of a second is refused by Entry.Duration (BHV-TIMER-R2): the file is damaged.
internal fun FileEntry.toDomain(): Entry = when (this) {
    is FileEntry.Binary -> Entry.Binary(
        id = entryIdFromFile(id),
        habitId = habitIdFromFile(habitId),
        date = LocalDate.parse(date)
    )

    is FileEntry.Numeric -> Entry.Numeric(
        id = entryIdFromFile(id),
        habitId = habitIdFromFile(habitId),
        value = exactDecimalFromFile(value),
        dateTime = LocalDateTime.parse(dateTime)
    )

    is FileEntry.Duration -> Entry.Duration(
        id = entryIdFromFile(id),
        habitId = habitIdFromFile(habitId),
        start = Instant.parse(start),
        length = Duration.ofSeconds(lengthSeconds)
    )
}

private fun EntryId.toFile(): String = value.toString()

private fun entryIdFromFile(text: String): EntryId = EntryId(uuidFromFile(text))
