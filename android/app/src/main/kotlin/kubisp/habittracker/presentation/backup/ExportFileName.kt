package kubisp.habittracker.presentation.backup

import kubisp.habittracker.domain.port.Clock

/**
 * The name the system save dialog suggests for an export (`docs/UX.md` section 7, Decision 88), e.g.
 * `habit-tracker-2026-11-11.json`, with today's date in the time zone of the device.
 */
fun suggestedExportFileName(clock: Clock): String {
    val today = clock.now().atZone(clock.timeZone()).toLocalDate()
    return "habit-tracker-$today.json"
}
