package kubisp.habittracker.persistence.entry

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kubisp.habittracker.persistence.habit.HabitRow

/**
 * The stored entry of every shape (Decision 35, `docs/DESIGN.md` section 4.4) in one table, so [addedOrder] is one
 * order of addition of all entries, the last tie-break of BHV-ENTRY-R6b. [type] says the shape and which columns
 * are set:
 * - Binary: [date];
 * - Numeric: [value], and [date] and [time] as its wall-clock date and time;
 * - Duration: [startSecond] (epoch second of its start instant) and [lengthSeconds].
 *
 * Dates and times are ISO text: ISO dates compare as text in calendar order, so the date range of a read is a text
 * comparison. The span of a Duration entry is compared in epoch seconds.
 */
@Entity(
    tableName = "entry",
    foreignKeys = [
        ForeignKey(
            entity = HabitRow::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["id"], unique = true), Index(value = ["habit_id", "date"])]
)
data class EntryRow(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "added_order")
    val addedOrder: Long,
    val id: String,
    @ColumnInfo(name = "habit_id")
    val habitId: String,
    val type: String,
    val date: String? = null,
    val time: String? = null,
    val value: String? = null,
    @ColumnInfo(name = "start_second")
    val startSecond: Long? = null,
    @ColumnInfo(name = "length_seconds")
    val lengthSeconds: Long? = null
)
