package kubisp.habittracker.domain.backup

import java.time.Instant
import kubisp.habittracker.domain.habit.Habit

/**
 * What the user sees of a valid file before choosing the import mode (BHV-IMPORT-R2, UI-IMPORT-SUMMARY).
 * [sameNameHabitCount] is the number of habits in the file whose name equals the name of a habit in the app.
 */
data class ImportSummary(val exportedAt: Instant, val habitCount: Int, val entryCount: Int, val sameNameHabitCount: Int)

internal fun importSummaryOf(exportedAt: Instant, data: DataSnapshot, existingHabits: List<Habit>): ImportSummary {
    val existingNames = existingHabits.map { comparableName(it.name) }.toSet()
    return ImportSummary(
        exportedAt = exportedAt,
        habitCount = data.habits.size,
        entryCount = data.entries.size,
        sameNameHabitCount = data.habits.count { comparableName(it.name) in existingNames }
    )
}

// BHV-IMPORT-R2: names are compared ignoring case and spaces at the ends.
private fun comparableName(name: String): String = name.trim().lowercase()
