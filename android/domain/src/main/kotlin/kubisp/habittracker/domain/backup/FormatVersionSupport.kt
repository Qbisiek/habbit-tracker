package kubisp.habittracker.domain.backup

/**
 * The format version of the backup files this app writes. Domain owns it and decides which versions it can import
 * (Decisions 30 and 49, `docs/DESIGN.md` section 7); the Backup file adapter writes it in the header.
 */
const val CURRENT_FORMAT_VERSION: Int = 1

/** Whether a backup file with a given format version can be imported (BHV-IMPORT-R1). */
internal sealed interface FormatVersionSupport {
    /** This version or an earlier one (BHV-EXPORT-R1, BHV-EXPORT-2). */
    data object Supported : FormatVersionSupport

    /** A file from a newer version of the app: its content is not read (Decision 96). */
    data object Newer : FormatVersionSupport

    /** Below the first version: no app writes it, so the file counts as damaged. */
    data object NotAVersion : FormatVersionSupport
}

private const val FIRST_FORMAT_VERSION = 1

internal fun formatVersionSupport(version: Int): FormatVersionSupport = when {
    version < FIRST_FORMAT_VERSION -> FormatVersionSupport.NotAVersion
    version > CURRENT_FORMAT_VERSION -> FormatVersionSupport.Newer
    else -> FormatVersionSupport.Supported
}
