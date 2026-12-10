package kubisp.habittracker.domain.backup

import kubisp.habittracker.domain.entry.Entry
import kubisp.habittracker.domain.goal.Goal
import kubisp.habittracker.domain.habit.Habit
import kubisp.habittracker.domain.timer.RunningTimer

/**
 * Habits with their goals, entries and running timers, linked by their identities (Decision 91): the export snapshot
 * (Decision 95) and the content of a backup file. Each list is in the order of addition (`docs/DESIGN.md`
 * section 4.6): the export writes in this order and an import adds in it. Domain has no separate export model
 * (`docs/DESIGN.md` section 7).
 */
data class DataSnapshot(
    val habits: List<Habit>,
    val goals: List<Goal>,
    val entries: List<Entry>,
    val runningTimers: List<RunningTimer>
)
