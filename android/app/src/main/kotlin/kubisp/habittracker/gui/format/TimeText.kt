package kubisp.habittracker.gui.format

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** [time] as hours and minutes of [locale], in the 24-hour or the 12-hour form of the device setting. */
fun timeText(time: LocalTime, locale: Locale, is24Hour: Boolean): String {
    val pattern = DateFormat.getBestDateTimePattern(locale, if (is24Hour) "Hm" else "hm")
    return DateTimeFormatter.ofPattern(pattern, locale).format(time)
}

/** The 12-hour or 24-hour setting of the device. */
@Composable
fun is24HourFormat(): Boolean = DateFormat.is24HourFormat(LocalContext.current)
