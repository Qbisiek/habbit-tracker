package kubisp.habittracker.domain.backup

import java.time.Instant

/** The content of a backup file: the exported data with the export date, shown in the import summary (BHV-IMPORT-R2). */
data class BackupContent(val exportedAt: Instant, val data: DataSnapshot)
