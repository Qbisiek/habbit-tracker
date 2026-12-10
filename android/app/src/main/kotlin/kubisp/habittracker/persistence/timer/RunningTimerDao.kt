package kubisp.habittracker.persistence.timer

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface RunningTimerDao {
    @Query("SELECT * FROM running_timer ORDER BY added_order")
    suspend fun all(): List<RunningTimerRow>

    @Insert
    suspend fun insertAll(rows: List<RunningTimerRow>)
}
