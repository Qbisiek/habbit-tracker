package kubisp.habittracker.platform.backup.v1

import kotlinx.serialization.Serializable

/** [start] is the exact instant, with its fraction of a second (`docs/DESIGN.md` section 4.5). */
@Serializable
internal data class FileRunningTimer(val habitId: String, val start: String)
