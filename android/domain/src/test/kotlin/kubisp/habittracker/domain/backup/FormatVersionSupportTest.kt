package kubisp.habittracker.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatVersionSupportTest {
    @Test
    fun `BHV-IMPORT-R1 the current format version is supported`() {
        val support = formatVersionSupport(CURRENT_FORMAT_VERSION)

        assertEquals(FormatVersionSupport.Supported, support)
    }

    @Test
    fun `BHV-EXPORT-R1 the first format version stays supported`() {
        val support = formatVersionSupport(1)

        assertEquals(FormatVersionSupport.Supported, support)
    }

    @Test
    fun `BHV-IMPORT-R1 a file from a newer version of the app is not supported`() {
        val support = formatVersionSupport(CURRENT_FORMAT_VERSION + 1)

        assertEquals(FormatVersionSupport.Newer, support)
    }

    @Test
    fun `BHV-IMPORT-R1 a version below the first one is not a version`() {
        val zero = formatVersionSupport(0)
        val negative = formatVersionSupport(-1)

        assertEquals(FormatVersionSupport.NotAVersion, zero)
        assertEquals(FormatVersionSupport.NotAVersion, negative)
    }
}
