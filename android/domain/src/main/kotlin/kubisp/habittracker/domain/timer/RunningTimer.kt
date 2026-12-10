package kubisp.habittracker.domain.timer

import java.time.Instant
import kubisp.habittracker.domain.habit.HabitId

/**
 * A running timer of a Duration habit that is not archived, identified by its habit (at most one per habit,
 * Decision 18). [start] is the exact instant; it is cut to the second only in the entry made when the timer stops
 * (BHV-TIMER-R2).
 */
data class RunningTimer(val habitId: HabitId, val start: Instant)
