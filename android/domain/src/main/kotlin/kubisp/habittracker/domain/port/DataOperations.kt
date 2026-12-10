package kubisp.habittracker.domain.port

import kubisp.habittracker.domain.backup.DataSnapshot
import kubisp.habittracker.domain.habit.Habit

/**
 * Composite writes named after business actions, each all-or-nothing (Decision 59), and the export snapshot. Domain
 * computes the resulting entities; a method only writes them. A failure of the storage is thrown and leaves the data
 * as they were before the call (BHV-IMPORT-R3). The full list is in `docs/DESIGN.md` section 3 (Ports); the others
 * come with the tasks that need them.
 */
interface DataOperations {
    /** A habit with a new identity is added at the end of the order of addition; otherwise the stored one is replaced. */
    suspend fun saveHabit(habit: Habit)

    /** All data in one consistent read (Decision 95), each list in the order of addition. */
    suspend fun readExportSnapshot(): DataSnapshot

    /**
     * *Replace all* (Decision 78): deletes all data and adds [content] with its identities (Decision 91), in the order
     * of its lists.
     */
    suspend fun importReplacingAll(content: DataSnapshot)

    /**
     * *Add to existing* (Decision 78): adds [content] after the stored data, in the order of its lists, and changes
     * nothing that is stored. Domain gives the content new identities first (Decision 91); an identity that is already
     * stored fails the whole import.
     */
    suspend fun importAddingToExisting(content: DataSnapshot)
}
