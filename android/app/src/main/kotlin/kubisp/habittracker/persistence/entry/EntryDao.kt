package kubisp.habittracker.persistence.entry

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {
    // A Binary or a Numeric entry is on its date (BHV-ENTRY-R2). A Duration entry overlaps the range when its span
    // [start, start + length) does: an entry that ends exactly at the start of the range has 0 s in it, so it is not
    // returned. The other shapes have no start_second, so its comparison is NULL for them, never true.
    @Query(
        """
        SELECT * FROM entry
        WHERE habit_id = :habitId AND (
            date BETWEEN :firstDay AND :lastDay
            OR (start_second < :rangeEndSecond AND start_second + length_seconds > :rangeStartSecond)
        )
        ORDER BY added_order
        """
    )
    fun entriesOverlapping(
        habitId: String,
        firstDay: String,
        lastDay: String,
        rangeStartSecond: Long,
        rangeEndSecond: Long
    ): Flow<List<EntryRow>>

    @Query("SELECT * FROM entry ORDER BY added_order")
    suspend fun all(): List<EntryRow>

    @Query("SELECT added_order FROM entry WHERE id = :id")
    suspend fun addedOrderOf(id: String): Long?

    @Insert
    suspend fun insert(row: EntryRow)

    @Insert
    suspend fun insertAll(rows: List<EntryRow>)

    @Update
    suspend fun update(row: EntryRow)

    @Query("DELETE FROM entry WHERE id = :id")
    suspend fun delete(id: String)
}
