package kubisp.habittracker.domain.fake

/** What the fake storage throws when a test makes it fail; Domain must not depend on the type of a storage failure. */
class StorageFailure : RuntimeException("The fake storage failed")
