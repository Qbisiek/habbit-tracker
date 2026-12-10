package kubisp.habittracker.domain.entry

import java.time.Duration
import java.time.Instant
import kubisp.habittracker.domain.fake.aDurationEntry
import kubisp.habittracker.domain.fake.aHabit
import org.junit.Assert.assertTrue
import org.junit.Test

class DurationEntryTest {
    private val habitId = aHabit().id

    @Test
    fun `a Duration entry with a start not cut to the second is a programmer error`() {
        val start = Instant.parse("2026-11-10T11:00:00.500Z")

        val error = runCatching { aDurationEntry(habitId, start = start) }.exceptionOrNull()

        assertTrue("$error", error is IllegalArgumentException)
    }

    @Test
    fun `a Duration entry with a length that is not whole seconds is a programmer error`() {
        val length = Duration.ofMillis(1_500)

        val error = runCatching { aDurationEntry(habitId, length = length) }.exceptionOrNull()

        assertTrue("$error", error is IllegalArgumentException)
    }
}
