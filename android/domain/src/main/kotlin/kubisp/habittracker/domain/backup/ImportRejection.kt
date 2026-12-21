package kubisp.habittracker.domain.backup

/** The reasons of UI-DIALOG-IMPORT-REJECTED (BHV-IMPORT-R1). */
enum class ImportRejection {
    /** BHV-IMPORT-9, BHV-IMPORT-9b. */
    NOT_A_BACKUP,

    /** A file cut off or unreadable (BHV-IMPORT-9a), or content that breaks a rule of the app (BHV-IMPORT-R4). */
    DAMAGED,

    /** BHV-IMPORT-9: the content of a newer format cannot be mapped, so it is not read (Decision 96). */
    NEWER_VERSION
}
