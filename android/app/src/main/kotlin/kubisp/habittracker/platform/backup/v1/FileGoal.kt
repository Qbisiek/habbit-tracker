package kubisp.habittracker.platform.backup.v1

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class FileGoal(
    val id: String,
    val habitId: String,
    val target: FileGoalTarget,
    val periodLength: FilePeriodLength,
    val firstDay: String,
    val mode: FileGoalMode,
    val archiving: FileGoalArchiving?,
    val createdOn: String
)

@Serializable
internal sealed interface FileGoalTarget {
    @Serializable
    @SerialName("binary")
    data class Binary(val days: Int) : FileGoalTarget

    @Serializable
    @SerialName("numeric")
    data class Numeric(val value: String) : FileGoalTarget

    @Serializable
    @SerialName("duration")
    data class Duration(val lengthSeconds: Long) : FileGoalTarget
}

@Serializable
internal enum class FilePeriodLength {
    @SerialName("day")
    DAY,

    @SerialName("week")
    WEEK,

    @SerialName("month")
    MONTH,

    @SerialName("quarter")
    QUARTER,

    @SerialName("year")
    YEAR
}

@Serializable
internal sealed interface FileGoalMode {
    @Serializable
    @SerialName("repeat")
    data object Repeat : FileGoalMode

    @Serializable
    @SerialName("forPeriods")
    data class ForPeriods(val count: Int) : FileGoalMode
}

@Serializable
internal data class FileGoalArchiving(val day: String, val isWithHabit: Boolean)
