package kubisp.habittracker.platform.backup.v1

import java.time.LocalDate
import java.time.LocalDateTime
import kubisp.habittracker.domain.habit.BuiltInUnit
import kubisp.habittracker.domain.habit.Direction
import kubisp.habittracker.domain.habit.Habit
import kubisp.habittracker.domain.habit.Measurement
import kubisp.habittracker.domain.habit.NumericUnit

internal fun Habit.toFile(): FileHabit = FileHabit(
    id = id.toFile(),
    name = name,
    direction = direction.toFile(),
    measurement = measurement.toFile(),
    createdAt = createdAt.toString(),
    archivedOn = archivedOn?.toString()
)

internal fun FileHabit.toDomain(): Habit = Habit(
    id = habitIdFromFile(id),
    name = name,
    direction = direction.toDomain(),
    measurement = measurement.toDomain(),
    createdAt = LocalDateTime.parse(createdAt),
    archivedOn = archivedOn?.let(LocalDate::parse)
)

private fun Direction.toFile(): FileDirection = when (this) {
    Direction.BUILD -> FileDirection.BUILD
    Direction.QUIT -> FileDirection.QUIT
}

private fun FileDirection.toDomain(): Direction = when (this) {
    FileDirection.BUILD -> Direction.BUILD
    FileDirection.QUIT -> Direction.QUIT
}

private fun Measurement.toFile(): FileMeasurement = when (this) {
    Measurement.Binary -> FileMeasurement.Binary

    is Measurement.Numeric -> FileMeasurement.Numeric(
        unit = unit.toFile(),
        plusStepSetByUser = plusStepSetByUser?.toFile()
    )

    Measurement.Duration -> FileMeasurement.Duration
}

private fun FileMeasurement.toDomain(): Measurement = when (this) {
    FileMeasurement.Binary -> Measurement.Binary

    is FileMeasurement.Numeric -> Measurement.Numeric(
        unit = unit.toDomain(),
        plusStepSetByUser = plusStepSetByUser?.let(::exactDecimalFromFile)
    )

    FileMeasurement.Duration -> Measurement.Duration
}

private fun NumericUnit.toFile(): FileNumericUnit = when (this) {
    is NumericUnit.BuiltIn -> FileNumericUnit.BuiltIn(id = unit.id)
    is NumericUnit.Custom -> FileNumericUnit.Custom(label = label)
}

private fun FileNumericUnit.toDomain(): NumericUnit = when (this) {
    is FileNumericUnit.BuiltIn -> NumericUnit.BuiltIn(builtInUnitFromFile(id))
    is FileNumericUnit.Custom -> NumericUnit.Custom(label)
}

private fun builtInUnitFromFile(id: String): BuiltInUnit =
    requireNotNull(BuiltInUnit.entries.find { it.id == id }) { "Unknown built-in unit: $id" }
