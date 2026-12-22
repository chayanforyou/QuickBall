package io.github.chayanforyou.quickball.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import io.github.chayanforyou.quickball.utils.readDocument
import io.github.chayanforyou.quickball.utils.writeDocument
import kotlinx.coroutines.launch

/**
 * Lets the user save text to a file through the system file picker.
 *
 * @param content Creates the text once a location was picked
 * @param onResult Receives whether the file was saved. Not called if the user cancels
 * @return Function that opens the picker with a suggested file name
 */
@Composable
fun rememberDocumentSaver(
    content: () -> String,
    onResult: (Boolean) -> Unit
): (fileName: String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) scope.launch { onResult(context.writeDocument(uri, content())) }
    }
    return { fileName -> launcher.launch(fileName) }
}

/**
 * Lets the user open a text file through the system file picker.
 *
 * @param extension Expected file extension, including the dot
 * @param onResult Receives the text, or null if it cannot be read. Not called if the user cancels
 * @return Function that opens the picker
 */
@Composable
fun rememberDocumentOpener(
    extension: String,
    onResult: (String?) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch { onResult(context.readDocument(uri, extension)) }
    }
    return { launcher.launch(arrayOf("*/*")) }
}
