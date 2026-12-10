package kubisp.habittracker.platform.backup

import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupHeaderTest {
    private fun headerOf(text: String): FileHeader = readFileHeader(StringReader(text))

    @Test
    fun `the format version is read from the first two fields`() {
        val header = headerOf("""{"app":"kubisp.habittracker.backup","formatVersion":12}""")

        assertEquals(FileHeader.Found(formatVersion = 12), header)
    }

    @Test
    fun `BHV-IMPORT-9a a header cut off within its version number is broken`() {
        val header = headerOf("""{"app":"kubisp.habittracker.backup","formatVersion":12""")

        assertEquals(FileHeader.Broken, header)
    }

    @Test
    fun `BHV-IMPORT-9a a header cut off after its marker is broken`() {
        val headers = listOf(
            """{"app":"kubisp.habittracker.backup"""",
            """{"app":"kubisp.habittracker.backup","formatVer"""
        ).map(::headerOf)

        assertEquals(listOf(FileHeader.Broken, FileHeader.Broken), headers)
    }

    @Test
    fun `a version that is not a whole number is broken`() {
        val headers = listOf("-1", "\"1\"", "1.5", "null", "9999999999").map { version ->
            headerOf("""{"app":"kubisp.habittracker.backup","formatVersion":$version}""")
        }

        assertEquals(List(5) { FileHeader.Broken }, headers)
    }

    @Test
    fun `a file without the whole marker of this app has no header`() {
        val headers = listOf(
            """{"app":"kubisp.habittracker.backup.other","formatVersion":1}""",
            """{"app":"kubisp\/habittracker.backup","formatVersion":1}""",
            """{"app":"kubisp.habit""",
            """{"formatVersion":1,"app":"kubisp.habittracker.backup"}""",
            ""
        ).map(::headerOf)

        assertEquals(List(5) { FileHeader.Missing }, headers)
    }
}
