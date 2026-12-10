package kubisp.habittracker.persistence.timer

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kubisp.habittracker.persistence.habit.HabitRow

/**
 * The stored running timer (Decision 18), identified by its habit: at most one per habit. [start] is the ISO text of
 * the exact start instant, to the nanosecond: it is cut to the second only in the entry made when the timer stops
 * (BHV-TIMER-R2). [addedOrder] is the order of addition, the order of the export.
 */
@Entity(
    tableName = "running_timer",
    foreignKeys = [
        ForeignKey(
            entity = HabitRow::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habit_id"], unique = true)]
)
data class RunningTimerRow(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "added_order")
    val addedOrder: Long,
    @ColumnInfo(name = "habit_id")
    val habitId: String,
    val start: String
)
