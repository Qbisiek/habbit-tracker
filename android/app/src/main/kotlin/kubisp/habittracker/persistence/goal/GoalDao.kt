package kubisp.habittracker.persistence.goal

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface GoalDao {
    @Query("SELECT * FROM goal ORDER BY added_order")
    suspend fun all(): List<GoalRow>

    @Insert
    suspend fun insertAll(rows: List<GoalRow>)
}
