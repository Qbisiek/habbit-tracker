package kubisp.habittracker.domain.backup

import java.util.UUID
import kubisp.habittracker.domain.entry.Entry
import kubisp.habittracker.domain.entry.EntryId
import kubisp.habittracker.domain.goal.GoalId
import kubisp.habittracker.domain.habit.HabitId

/**
 * *Add to existing* (Decision 91, `docs/DESIGN.md` section 4.6): every habit, goal and entry gets a new identity and
 * the references follow, so importing a file twice creates distinct habits (BHV-IMPORT-14). Everything else, also the
 * creation days of the file, stays (BHV-IMPORT-11).
 */
internal fun DataSnapshot.withNewIdentities(): DataSnapshot {
    val newHabitIds = habits.associate { it.id to HabitId(UUID.randomUUID()) }
    return DataSnapshot(
        habits = habits.map { it.copy(id = newHabitIds.getValue(it.id)) },
        goals = goals.map { it.copy(id = GoalId(UUID.randomUUID()), habitId = newHabitIds.getValue(it.habitId)) },
        entries = entries.map { it.withNewIdentity(habitId = newHabitIds.getValue(it.habitId)) },
        runningTimers = runningTimers.map { it.copy(habitId = newHabitIds.getValue(it.habitId)) }
    )
}

private fun Entry.withNewIdentity(habitId: HabitId): Entry {
    val id = EntryId(UUID.randomUUID())
    return when (this) {
        is Entry.Binary -> copy(id = id, habitId = habitId)
        is Entry.Numeric -> copy(id = id, habitId = habitId)
        is Entry.Duration -> copy(id = id, habitId = habitId)
    }
}
