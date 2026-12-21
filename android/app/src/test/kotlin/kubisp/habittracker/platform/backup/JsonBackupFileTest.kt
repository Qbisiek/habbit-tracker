package kubisp.habittracker.platform.backup

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kubisp.habittracker.domain.backup.BackupContent
import kubisp.habittracker.domain.backup.BackupContentResult
import kubisp.habittracker.domain.backup.BackupFileId
import kubisp.habittracker.domain.backup.BackupHeaderResult
import kubisp.habittracker.domain.backup.BackupWriteResult
import kubisp.habittracker.domain.backup.CURRENT_FORMAT_VERSION
import kubisp.habittracker.domain.backup.DataSnapshot
import kubisp.habittracker.domain.fake.aBinaryEntry
import kubisp.habittracker.domain.fake.aDurationEntry
import kubisp.habittracker.domain.fake.aGoal
import kubisp.habittracker.domain.fake.aHabit
import kubisp.habittracker.domain.fake.aNumericEntry
import kubisp.habittracker.domain.fake.aNumericMeasurement
import kubisp.habittracker.domain.fake.decimal
import kubisp.habittracker.domain.goal.GoalArchiving
import kubisp.habittracker.domain.goal.GoalMode
import kubisp.habittracker.domain.goal.GoalTarget
import kubisp.habittracker.domain.goal.PeriodLength
import kubisp.habittracker.domain.habit.BuiltInUnit
import kubisp.habittracker.domain.habit.Direction
import kubisp.habittracker.domain.habit.HabitId
import kubisp.habittracker.domain.habit.Measurement
import kubisp.habittracker.domain.habit.NumericUnit
import kubisp.habittracker.domain.timer.RunningTimer
import kubisp.habittracker.platform.backup.v1.BackupFileV1
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonBackupFileTest {
    private val files = InMemoryBackupFiles()
    private val file = BackupFileId("content://documents/backup.json")
    private val content = contentOfAllKinds()

    private fun TestScope.backupFile() = JsonBackupFile(files, StandardTestDispatcher(testScheduler))

    private fun fileText(): String = checkNotNull(files[file]).decodeToString()

    private fun putFile(text: String) {
        files[file] = text.encodeToByteArray()
    }

    private suspend fun JsonBackupFile.writeFullContent(): String {
        write(file, content)
        return fileText()
    }

    @Test
    fun `a written backup is read back with the same content`() = runTest {
        val backupFile = backupFile()
        backupFile.write(file, content)

        val result = backupFile.readContent(file)

        assertEquals(BackupContentResult.Content(content), result)
    }

    @Test
    fun `a written backup reports success and starts with its header`() = runTest {
        val backupFile = backupFile()

        val result = backupFile.write(file, content)

        assertEquals(BackupWriteResult.Written, result)
        assertTrue(fileText().startsWith("""{"app":"kubisp.habittracker.backup","formatVersion":1,"""))
    }

    @Test
    fun `the header of a written backup has format version 1`() = runTest {
        val backupFile = backupFile()
        backupFile.write(file, content)

        val result = backupFile.readHeader(file)

        assertEquals(BackupHeaderResult.Header(formatVersion = 1), result)
    }

    @Test
    fun `the backup files are written in the file model of the current format version of Domain`() {
        assertEquals(CURRENT_FORMAT_VERSION, BackupFileV1.FORMAT_VERSION)
    }

    @Test
    fun `a header with whitespace around its fields is read`() = runTest {
        putFile("{\n  \"app\" : \"kubisp.habittracker.backup\",\r\n\t\"formatVersion\": 1 ,\n  \"exportedAt\": ")

        val result = backupFile().readHeader(file)

        assertEquals(BackupHeaderResult.Header(formatVersion = 1), result)
    }

    @Test
    fun `BHV-IMPORT-9b a photo is not a backup`() = runTest {
        files[file] =
            byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()) + ByteArray(4096) { it.toByte() }

        val result = backupFile().readHeader(file)

        assertEquals(BackupHeaderResult.NotABackup, result)
    }

    @Test
    fun `BHV-IMPORT-9 a JSON file of another app is not a backup`() = runTest {
        val otherFiles = listOf(
            """{"name":"Run","formatVersion":1}""",
            """{"app":"other.app","formatVersion":1,"habits":[]}""",
            """{"formatVersion":1,"app":"kubisp.habittracker.backup"}""",
            """[{"app":"kubisp.habittracker.backup","formatVersion":1}]""",
            ""
        )

        val results = otherFiles.map { text ->
            putFile(text)
            backupFile().readHeader(file)
        }

        assertEquals(otherFiles.map { BackupHeaderResult.NotABackup }, results)
    }

    @Test
    fun `BHV-IMPORT-9 the header of a newer version is read without its content`() = runTest {
        putFile("""{"app":"kubisp.habittracker.backup","formatVersion":2,"data":{"newShape":""")

        val result = backupFile().readHeader(file)

        assertEquals(BackupHeaderResult.Header(formatVersion = 2), result)
    }

    @Test
    fun `BHV-IMPORT-9a a backup cut off after its header has its header but a damaged content`() = runTest {
        putFile("""{"app":"kubisp.habittracker.backup","formatVersion":1,""")
        val backupFile = backupFile()

        val header = backupFile.readHeader(file)
        val content = backupFile.readContent(file)

        assertEquals(BackupHeaderResult.Header(formatVersion = 1), header)
        assertEquals(BackupContentResult.Damaged, content)
    }

    @Test
    fun `BHV-IMPORT-9a a backup cut off within its header is damaged`() = runTest {
        putFile("""{"app":"kubisp.habittracker.backup","formatVers""")

        val result = backupFile().readHeader(file)

        assertEquals(BackupHeaderResult.Damaged, result)
    }

    @Test
    fun `BHV-IMPORT-9a a backup cut off in its content is damaged`() = runTest {
        val backupFile = backupFile()
        val text = backupFile.writeFullContent()
        putFile(text.substring(0, text.length - 1))

        val result = backupFile.readContent(file)

        assertEquals(BackupContentResult.Damaged, result)
    }

    @Test
    fun `BHV-IMPORT-9a a duration entry starting at a fraction of a second is damaged`() = runTest {
        val backupFile = backupFile()
        val text = backupFile.writeFullContent()
        putFile(text.replace("\"start\":\"$DURATION_ENTRY_START\"", "\"start\":\"2026-11-10T11:00:00.500Z\""))

        val result = backupFile.readContent(file)

        assertEquals(BackupContentResult.Damaged, result)
    }

    @Test
    fun `BHV-IMPORT-9a values that cannot be mapped are damaged`() = runTest {
        val backupFile = backupFile()
        val text = backupFile.writeFullContent()
        val damages = listOf(
            "\"id\":\"km\"" to "\"id\":\"miles\"",
            "\"id\":\"$WATER_ID\"" to "\"id\":\"not-a-uuid\"",
            "\"firstDay\":\"2026-11-02\"" to "\"firstDay\":\"2026-11-31\"",
            "\"value\":\"2.500\"" to "\"value\":\"two\"",
            "\"periodLength\":\"week\"" to "\"periodLength\":\"fortnight\"",
            "\"type\":\"duration\"" to "\"type\":\"stopwatch\"",
            "\"lengthSeconds\":1800" to "\"lengthSeconds\":1800.5",
            "\"exportedAt\":\"$EXPORTED_AT\"" to "\"exportedAt\":null"
        )

        val results = damages.map { (original, damaged) ->
            check(original in text) { "The written backup has no $original" }
            putFile(text.replace(original, damaged))
            backupFile.readContent(file)
        }

        assertEquals(damages.map { BackupContentResult.Damaged }, results)
    }

    @Test
    fun `the content of a format version the app cannot map is damaged`() = runTest {
        val backupFile = backupFile()
        val text = backupFile.writeFullContent()
        putFile(text.replace("\"formatVersion\":1,", "\"formatVersion\":2,"))

        val result = backupFile.readContent(file)

        assertEquals(BackupContentResult.Damaged, result)
    }

    @Test
    fun `a file that cannot be opened is damaged`() = runTest {
        val backupFile = backupFile()
        backupFile.write(file, content)
        files.failsToOpen = true

        val header = backupFile.readHeader(file)
        val content = backupFile.readContent(file)

        assertEquals(BackupHeaderResult.Damaged, header)
        assertEquals(BackupContentResult.Damaged, content)
    }

    @Test
    fun `BHV-EXPORT-3 a write that fails in the middle of the file is reported as failed`() = runTest {
        files.failsToWriteAfterBytes = 100

        val result = backupFile().write(file, content)

        assertEquals(BackupWriteResult.Failed, result)
    }

    @Test
    fun `BHV-EXPORT-3 a write that fails when the file is closed is reported as failed`() = runTest {
        files.failsToClose = true

        val result = backupFile().write(file, content)

        assertEquals(BackupWriteResult.Failed, result)
    }

    @Test
    fun `BHV-EXPORT-3 a write to a file that cannot be opened is reported as failed`() = runTest {
        files.failsToOpen = true

        val result = backupFile().write(file, content)

        assertEquals(BackupWriteResult.Failed, result)
    }

    private fun contentOfAllKinds(): BackupContent {
        val water = aHabit(
            id = HabitId(UUID.fromString(WATER_ID)),
            name = "Water",
            measurement = aNumericMeasurement(unit = NumericUnit.BuiltIn(BuiltInUnit.LITRES))
        )
        val running = aHabit(
            name = "Running",
            measurement = aNumericMeasurement(NumericUnit.BuiltIn(BuiltInUnit.KILOMETRES), decimal("2.5"))
        )
        val pushUps = aHabit(name = "Pompki", measurement = aNumericMeasurement(NumericUnit.Custom("żółwie serie")))
        val smoking = aHabit(name = "No smoking", direction = Direction.QUIT, measurement = Measurement.Binary)
        val reading = aHabit(
            name = "Czytanie książek",
            measurement = Measurement.Duration,
            createdAt = LocalDateTime.of(2026, 11, 10, 7, 30, 15)
        )
        val guitar = aHabit(name = "Guitar", measurement = Measurement.Duration, archivedOn = LocalDate.of(2026, 11, 9))
        return BackupContent(
            exportedAt = Instant.parse(EXPORTED_AT),
            data = DataSnapshot(
                habits = listOf(water, running, pushUps, smoking, reading, guitar),
                goals = listOf(
                    aGoal(water.id, target = GoalTarget.Numeric(decimal("2.5")), periodLength = PeriodLength.DAY),
                    aGoal(
                        smoking.id,
                        target = GoalTarget.Binary(3),
                        periodLength = PeriodLength.WEEK,
                        firstDay = LocalDate.of(2026, 11, 2)
                    ),
                    aGoal(
                        reading.id,
                        target = GoalTarget.Duration(Duration.ofHours(5)),
                        periodLength = PeriodLength.MONTH,
                        mode = GoalMode.ForPeriods(3)
                    ),
                    aGoal(
                        guitar.id,
                        target = GoalTarget.Duration(Duration.ofMinutes(90)),
                        periodLength = PeriodLength.QUARTER,
                        archiving = GoalArchiving(LocalDate.of(2026, 11, 9), isWithHabit = true)
                    ),
                    aGoal(
                        guitar.id,
                        target = GoalTarget.Duration(Duration.ofMinutes(60)),
                        periodLength = PeriodLength.YEAR,
                        archiving = GoalArchiving(LocalDate.of(2026, 11, 3), isWithHabit = false)
                    )
                ),
                entries = listOf(
                    aNumericEntry(water.id, value = decimal("0.25"), dateTime = LocalDateTime.of(2026, 11, 10, 8, 5)),
                    aNumericEntry(running.id, value = decimal("5.125")),
                    aBinaryEntry(smoking.id, date = LocalDate.of(2026, 11, 10)),
                    aDurationEntry(
                        reading.id,
                        start = Instant.parse(DURATION_ENTRY_START),
                        length = Duration.ofMinutes(30)
                    ),
                    aNumericEntry(water.id, value = decimal("1"), dateTime = LocalDateTime.of(2026, 11, 12, 9, 0))
                ),
                runningTimers = listOf(RunningTimer(reading.id, Instant.parse("2026-11-11T19:45:12.345678Z")))
            )
        )
    }

    private companion object {
        const val WATER_ID = "6f1c2a52-6a3e-4b1e-9d0b-2a7e0c5b9f01"
        const val EXPORTED_AT = "2026-11-11T20:00:00Z"
        const val DURATION_ENTRY_START = "2026-11-10T11:00:00Z"
    }
}
