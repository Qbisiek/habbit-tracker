package kubisp.habittracker.persistence.goal

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kubisp.habittracker.persistence.habit.HabitRow

/**
 * The stored goal (Decision 35, `docs/DESIGN.md` section 4.3); its last day and status are computed, not stored.
 * [addedOrder] is the order of addition, the last tie-break of BHV-DAY-R2. [target] is the plain text of the number
 * that [targetType] gives a meaning: days, an exact decimal or seconds. [periodCount] is N of a goal for N periods,
 * null for a goal that repeats. [isArchivedWithHabit] is false while [archivedOn] is null.
 */
@Entity(
    tableName = "goal",
    foreignKeys = [
        ForeignKey(
            entity = HabitRow::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["id"], unique = true), Index(value = ["habit_id"])]
)
data class GoalRow(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "added_order")
    val addedOrder: Long,
    val id: String,
    @ColumnInfo(name = "habit_id")
    val habitId: String,
    @ColumnInfo(name = "target_type")
    val targetType: String,
    val target: String,
    @ColumnInfo(name = "period_length")
    val periodLength: String,
    @ColumnInfo(name = "first_day")
    val firstDay: String,
    @ColumnInfo(name = "period_count")
    val periodCount: Int?,
    @ColumnInfo(name = "archived_on")
    val archivedOn: String?,
    @ColumnInfo(name = "archived_with_habit")
    val isArchivedWithHabit: Boolean,
    @ColumnInfo(name = "created_on")
    val createdOn: String
)
