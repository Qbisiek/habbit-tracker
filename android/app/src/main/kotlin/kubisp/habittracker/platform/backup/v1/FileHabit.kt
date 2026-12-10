package kubisp.habittracker.platform.backup.v1

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// The names in the file are fixed by @SerialName, so renaming a Kotlin class or constant does not change the format.

@Serializable
internal data class FileHabit(
    val id: String,
    val name: String,
    val direction: FileDirection,
    val measurement: FileMeasurement,
    val createdAt: String,
    val archivedOn: String?
)

@Serializable
internal enum class FileDirection {
    @SerialName("build")
    BUILD,

    @SerialName("quit")
    QUIT
}

@Serializable
internal sealed interface FileMeasurement {
    @Serializable
    @SerialName("binary")
    data object Binary : FileMeasurement

    @Serializable
    @SerialName("numeric")
    data class Numeric(val unit: FileNumericUnit, val plusStepSetByUser: String?) : FileMeasurement

    @Serializable
    @SerialName("duration")
    data object Duration : FileMeasurement
}

@Serializable
internal sealed interface FileNumericUnit {
    /** [id] is the business identifier of the unit (`BuiltInUnit.id`). */
    @Serializable
    @SerialName("builtIn")
    data class BuiltIn(val id: String) : FileNumericUnit

    @Serializable
    @SerialName("custom")
    data class Custom(val label: String) : FileNumericUnit
}
