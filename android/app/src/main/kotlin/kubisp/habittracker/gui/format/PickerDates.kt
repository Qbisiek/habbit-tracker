package kubisp.habittracker.gui.format

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// The Material3 date picker works with the start of the day in UTC, whatever the device time zone.
fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun Long.toPickerDate(): LocalDate = Instant.ofEpochMilli(this).atOffset(ZoneOffset.UTC).toLocalDate()
