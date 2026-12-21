package kubisp.habittracker.domain.backup

/**
 * The validated content of an import file (`docs/DESIGN.md` section 7, step 3). Presentation keeps it until the user
 * chooses the import mode; only Domain creates it, after the file has passed all checks (BHV-IMPORT-R1, R4).
 */
class ImportCandidate internal constructor(internal val data: DataSnapshot)
