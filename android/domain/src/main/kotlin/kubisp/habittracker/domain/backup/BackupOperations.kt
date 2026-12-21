package kubisp.habittracker.domain.backup

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first
import kubisp.habittracker.domain.operation.DomainLock
import kubisp.habittracker.domain.port.BackupFile
import kubisp.habittracker.domain.port.Clock
import kubisp.habittracker.domain.port.DataOperations
import kubisp.habittracker.domain.port.Habits
import kubisp.habittracker.domain.undo.CurrentUndoOffer

/**
 * Export and import (`docs/DESIGN.md` sections 3 and 7, Decisions 49, 78, 88, 94 to 96). The notification sync after
 * an import and its one-time message come in M8 (T8.4).
 */
class BackupOperations(
    private val lock: DomainLock,
    private val habits: Habits,
    private val dataOperations: DataOperations,
    private val backupFile: BackupFile,
    private val clock: Clock,
    private val currentUndoOffer: CurrentUndoOffer
) {
    /**
     * Writes all data to [file] (BHV-EXPORT-R1, Decision 95). It writes nothing to the storage, so it does not take
     * the Domain lock: the snapshot is one consistent read by itself.
     */
    suspend fun export(file: BackupFileId): ExportResult = exportTo(file)

    /**
     * Checks [file] in the order of `docs/DESIGN.md` section 7: the header, the format version, the content, the rules
     * of the app (BHV-IMPORT-R1, R4). Changes no data, so it does not take the Domain lock. A failure of the storage
     * while reading the existing habits for the summary is thrown, like in every read of a screen: it is not a reason
     * of UI-DIALOG-IMPORT-REJECTED, so it is not turned into one.
     */
    suspend fun readImportFile(file: BackupFileId): ImportFileResult {
        val formatVersion = when (val header = backupFile.readHeader(file)) {
            is BackupHeaderResult.Header -> header.formatVersion
            BackupHeaderResult.NotABackup -> return rejected(ImportRejection.NOT_A_BACKUP)
            BackupHeaderResult.Damaged -> return rejected(ImportRejection.DAMAGED)
        }
        when (formatVersionSupport(formatVersion)) {
            FormatVersionSupport.Supported -> Unit
            FormatVersionSupport.Newer -> return rejected(ImportRejection.NEWER_VERSION)
            FormatVersionSupport.NotAVersion -> return rejected(ImportRejection.DAMAGED)
        }
        val content = when (val read = backupFile.readContent(file)) {
            is BackupContentResult.Content -> read.content
            BackupContentResult.Damaged -> return rejected(ImportRejection.DAMAGED)
        }
        if (importFileProblems(content.data).isNotEmpty()) return rejected(ImportRejection.DAMAGED)
        val summary = importSummaryOf(content.exportedAt, content.data, existingHabits = habits.habits().first())
        return ImportFileResult.Valid(summary, ImportCandidate(content.data))
    }

    /** *Replace all* (BHV-IMPORT-R2, R3): the data of the file with their identities replace all data. */
    suspend fun importReplacingAll(candidate: ImportCandidate): ImportResult = lock.withLock { replaceAll(candidate) }

    /**
     * *Add to existing* (BHV-IMPORT-R2, R3): the data of the file with new identities are added; nothing existing
     * changes, so the undo offer stays (`docs/DESIGN.md` section 5.7).
     */
    suspend fun importAddingToExisting(candidate: ImportCandidate): ImportResult = lock.withLock {
        val written = isWritten { dataOperations.importAddingToExisting(candidate.data.withNewIdentities()) }
        if (written) ImportResult.Imported else ImportResult.Failed
    }

    /**
     * "Export and replace" (Decision 88): the *Replace all* import runs only after the backup was written, under one
     * Domain lock, so no other write can fall between the backup and the replacement and be lost.
     */
    suspend fun exportAndReplace(file: BackupFileId, candidate: ImportCandidate): ExportAndReplaceResult =
        lock.withLock {
            when (exportTo(file)) {
                ExportResult.Failed -> return@withLock ExportAndReplaceResult.NotExported
                ExportResult.Exported -> Unit
            }
            when (replaceAll(candidate)) {
                ImportResult.Imported -> ExportAndReplaceResult.Replaced
                ImportResult.Failed -> ExportAndReplaceResult.ImportFailed
            }
        }

    private suspend fun exportTo(file: BackupFileId): ExportResult {
        val snapshot = readSnapshot() ?: return ExportResult.Failed
        return when (backupFile.write(file, BackupContent(exportedAt = clock.now(), data = snapshot))) {
            BackupWriteResult.Written -> ExportResult.Exported
            BackupWriteResult.Failed -> ExportResult.Failed
        }
    }

    // `docs/DESIGN.md` section 5.7: *Replace all* replaces all data, so every undo offer is withdrawn.
    private suspend fun replaceAll(candidate: ImportCandidate): ImportResult {
        if (!isWritten { dataOperations.importReplacingAll(candidate.data) }) return ImportResult.Failed
        currentUndoOffer.withdraw()
        return ImportResult.Imported
    }

    private suspend fun readSnapshot(): DataSnapshot? = try {
        dataOperations.readExportSnapshot()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    // A failure of the storage is thrown by the Data operations port and leaves the data unchanged (BHV-IMPORT-R3).
    // Every exception counts, so a programmer error in Persistence also becomes "failed"; the data are rolled back.
    private suspend fun isWritten(write: suspend () -> Unit): Boolean = try {
        write()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    private fun rejected(reason: ImportRejection) = ImportFileResult.Rejected(reason)
}
