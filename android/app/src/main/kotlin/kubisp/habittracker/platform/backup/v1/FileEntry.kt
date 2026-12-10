package kubisp.habittracker.platform.backup.v1

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface FileEntry {
    @Serializable
    @SerialName("binary")
    data class Binary(val id: String, val habitId: String, val date: String) : FileEntry

    @Serializable
    @SerialName("numeric")
    data class Numeric(val id: String, val habitId: String, val value: String, val dateTime: String) : FileEntry

    @Serializable
    @SerialName("duration")
    data class Duration(val id: String, val habitId: String, val start: String, val lengthSeconds: Long) : FileEntry
}
