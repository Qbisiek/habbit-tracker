package kubisp.habittracker.platform.backup

import java.io.Reader

/**
 * The header of every format version (`docs/DESIGN.md` section 7): a backup file is a JSON object whose first two
 * fields are [APP_FIELD] with [APP_MARKER] and [FORMAT_VERSION_FIELD] with a whole number.
 */
internal const val APP_FIELD = "app"
internal const val APP_MARKER = "kubisp.habittracker.backup"
internal const val FORMAT_VERSION_FIELD = "formatVersion"

/** The start of a file as far as [readFileHeader] reads it. */
internal sealed interface FileHeader {
    data class Found(val formatVersion: Int) : FileHeader

    /** The marker of this app is there, but the version after it is missing or broken: a damaged backup. */
    data object Broken : FileHeader

    /** The file does not start with the marker of this app. */
    data object Missing : FileHeader
}

/**
 * Reads the header as a stream, only up to the end of the format version, so a backup cut off later still has its
 * header (Decision 96) and a file of another kind is rejected after its first characters.
 */
internal fun readFileHeader(reader: Reader): FileHeader = HeaderScanner(reader).header()

private class HeaderScanner(private val reader: Reader) {
    private var current: Int = reader.read()

    fun header(): FileHeader {
        val hasMarker = consume('{') && readString() == APP_FIELD && consume(':') && readString() == APP_MARKER
        if (!hasMarker) return FileHeader.Missing
        val hasVersionField = consume(',') && readString() == FORMAT_VERSION_FIELD && consume(':')
        val formatVersion = if (hasVersionField) readWholeNumber() else null
        return formatVersion?.let(FileHeader::Found) ?: FileHeader.Broken
    }

    private fun consume(expected: Char): Boolean {
        skipWhitespace()
        if (current != expected.code) return false
        advance()
        return true
    }

    // The header written by this app has no escapes; a longer string than the marker cannot be part of it.
    private fun readString(): String? {
        if (!consume('"')) return null
        val text = StringBuilder()
        while (current != '"'.code) {
            if (current == END_OF_FILE || current == '\\'.code || text.length > APP_MARKER.length) return null
            text.append(current.toChar())
            advance()
        }
        advance()
        return text.toString()
    }

    // The number must be followed by the end of its field: at the end of the file it may be cut off (12 written, 1
    // read), and before a '.' or an 'e' it is not a whole number.
    private fun readWholeNumber(): Int? {
        skipWhitespace()
        val digits = StringBuilder()
        while (current.toChar() in '0'..'9' && digits.length <= MAX_DIGITS) {
            digits.append(current.toChar())
            advance()
        }
        skipWhitespace()
        val endsField = current == ','.code || current == '}'.code
        return if (endsField && digits.length <= MAX_DIGITS) digits.toString().toIntOrNull() else null
    }

    private fun skipWhitespace() {
        while (current.toChar() in JSON_WHITESPACE) advance()
    }

    private fun advance() {
        current = reader.read()
    }

    private companion object {
        const val END_OF_FILE = -1
        const val MAX_DIGITS = 9
        const val JSON_WHITESPACE = " \t\n\r"
    }
}
