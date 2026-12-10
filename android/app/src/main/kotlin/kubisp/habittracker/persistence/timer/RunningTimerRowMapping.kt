package kubisp.habittracker.persistence.timer

import java.time.Instant
import java.util.UUID
import kubisp.habittracker.domain.habit.HabitId
import kubisp.habittracker.domain.timer.RunningTimer
import kubisp.habittracker.persistence.NOT_YET_ADDED

fun RunningTimer.toRow(addedOrder: Long = NOT_YET_ADDED): RunningTimerRow =
    RunningTimerRow(addedOrder = addedOrder, habitId = habitId.value.toString(), start = start.toString())

fun RunningTimerRow.toDomain(): RunningTimer =
    RunningTimer(habitId = HabitId(UUID.fromString(habitId)), start = Instant.parse(start))
