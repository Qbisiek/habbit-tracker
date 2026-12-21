package kubisp.habittracker.platform.backup.v1

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import kubisp.habittracker.domain.backup.BackupContent
import kubisp.habittracker.domain.backup.CURRENT_FORMAT_VERSION
import kubisp.habittracker.domain.backup.DataSnapshot
import kubisp.habittracker.domain.decimal.ExactDecimal
import kubisp.habittracker.domain.habit.HabitId
import kubisp.habittracker.domain.timer.RunningTimer
import kubisp.habittracker.platform.backup.APP_MARKER

// File to domain: text that cannot be parsed and values the domain entities refuse throw IllegalArgumentException or
// DateTimeException; the adapter reports both as a damaged file (BHV-IMPORT-9a).

// Domain owns the format version that is written (Decision 49); this model is the one of that version.
internal fun BackupContent.toFile(): BackupFileV1 = BackupFileV1(
    app = APP_MARKER,
    formatVersion = CURRENT_FORMAT_VERSION,
    exportedAt = exportedAt.toString(),
    habits = data.habits.map { it.toFile() },
    goals = data.goals.map { it.toFile() },
    entries = data.entries.map { it.toFile() },
    runningTimers = data.runningTimers.map { it.toFile() }
)

internal fun BackupFileV1.toDomain(): BackupContent = BackupContent(
    exportedAt = Instant.parse(exportedAt),
    data = DataSnapshot(
        habits = habits.map { it.toDomain() },
        goals = goals.map { it.toDomain() },
        entries = entries.map { it.toDomain() },
        runningTimers = runningTimers.map { it.toDomain() }
    )
)

private fun RunningTimer.toFile(): FileRunningTimer =
    FileRunningTimer(habitId = habitId.toFile(), start = start.toString())

private fun FileRunningTimer.toDomain(): RunningTimer =
    RunningTimer(habitId = habitIdFromFile(habitId), start = Instant.parse(start))

internal fun HabitId.toFile(): String = value.toString()

internal fun habitIdFromFile(text: String): HabitId = HabitId(uuidFromFile(text))

internal fun uuidFromFile(text: String): UUID = UUID.fromString(text)

/** The plain text of the exact decimal with its 3 places, e.g. "0.250": lossless, without floating point. */
internal fun ExactDecimal.toFile(): String = toBigDecimal().toPlainString()

internal fun exactDecimalFromFile(text: String): ExactDecimal = ExactDecimal.of(BigDecimal(text))
