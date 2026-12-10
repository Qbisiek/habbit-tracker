package kubisp.habittracker.platform.backup

import android.content.ContentResolver
import android.net.Uri
import androidx.core.net.toUri
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kubisp.habittracker.domain.backup.BackupFileId

/** The files of the system save and open dialogs: the identifier is the string of the document's content URI. */
class DocumentStreams(private val contentResolver: ContentResolver) : BackupFileStreams {
    override fun openForReading(file: BackupFileId): InputStream = open(file) {
        contentResolver.openInputStream(it)
    }

    // "wt" (write and truncate): "w" may or may not truncate, depending on the provider, and could leave old bytes
    // after the end of a shorter file (`openOutputStream` in
    // https://developer.android.com/reference/android/content/ContentResolver).
    override fun openForWriting(file: BackupFileId): OutputStream = open(file) {
        contentResolver.openOutputStream(it, "wt")
    }

    // A revoked permission to the document is a SecurityException; for the port it is one more file that cannot be
    // opened.
    private fun <T : Any> open(file: BackupFileId, openUri: (Uri) -> T?): T {
        val uri = file.value.toUri()
        try {
            return openUri(uri) ?: throw FileNotFoundException("The provider returned no stream for $uri")
        } catch (e: SecurityException) {
            throw IOException("No access to $uri", e)
        }
    }
}
