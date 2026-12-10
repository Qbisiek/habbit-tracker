package kubisp.habittracker.domain.goal

import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalTargetTest {
    @Test
    fun `a Duration target of whole seconds keeps its length`() {
        val length = Duration.ofMinutes(90)

        val target = GoalTarget.Duration(length)

        assertEquals(length, target.length)
    }

    @Test
    fun `a Duration target that is not whole seconds is a programmer error`() {
        val length = Duration.ofMillis(90_001)

        val error = runCatching { GoalTarget.Duration(length) }.exceptionOrNull()

        assertTrue("$error", error is IllegalArgumentException)
    }
}
