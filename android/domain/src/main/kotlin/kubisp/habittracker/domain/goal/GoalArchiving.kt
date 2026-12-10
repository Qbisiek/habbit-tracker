package kubisp.habittracker.domain.goal

import java.time.LocalDate

/**
 * The archiving of a goal (`docs/DESIGN.md` section 4.3): the day it was archived by a change, by switching it off or
 * with its habit. [isWithHabit] marks the archiving by the archiving of its habit; it decides the restore
 * (BHV-HABIT-R3).
 */
data class GoalArchiving(val day: LocalDate, val isWithHabit: Boolean)
