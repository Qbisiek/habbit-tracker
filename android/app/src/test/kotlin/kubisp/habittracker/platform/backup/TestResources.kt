package kubisp.habittracker.platform.backup

/** The bytes of a file in `src/test/resources`, e.g. `/backup/v1/sample.json`. */
fun testResource(path: String): ByteArray =
    checkNotNull(BackupTestApp::class.java.getResourceAsStream(path)) { "No test resource $path" }
        .use { it.readBytes() }
