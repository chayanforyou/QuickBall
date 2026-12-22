package io.github.chayanforyou.quickball.utils

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Write text to a document picked by the user, replacing its content.
 *
 * @return True if the text was saved
 */
suspend fun Context.writeDocument(uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        contentResolver.openOutputStream(uri, "wt")?.use {
            it.write(text.toByteArray())
        } ?: error("No output stream")
    }.isSuccess
}

/**
 * Read text from a document picked by the user.
 *
 * @param extension Expected file extension, including the dot
 * @return The text, or null if it cannot be read or the file has another extension
 */
suspend fun Context.readDocument(uri: Uri, extension: String): String? = withContext(Dispatchers.IO) {
    runCatching {
        if (!fileName(uri).endsWith(extension, ignoreCase = true)) return@runCatching null
        contentResolver.openInputStream(uri)?.use { it.reader().readText() }
    }.getOrNull()
}

private fun Context.fileName(uri: Uri): String {
    return contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    }.orEmpty()
}
