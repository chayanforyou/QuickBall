package io.github.chayanforyou.quickball.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.chayanforyou.quickball.ui.MainActivity
import io.github.chayanforyou.quickball.utils.PermissionUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private const val CHECK_INTERVAL_MS = 500L

@Composable
fun rememberAccessibilityRequest(): () -> Unit = rememberPermissionRequest(
    openSettings = PermissionUtils::openAccessibilitySettings,
    isGranted = PermissionUtils::isAccessibilityServiceEnabled
)

@Composable
fun rememberSystemSettingsRequest(): () -> Unit = rememberPermissionRequest(
    openSettings = PermissionUtils::openSystemSettingsPermission,
    isGranted = PermissionUtils::canModifySystemSettings
)

// Opens the settings page and comes back to the app as soon as the permission is granted
@Composable
private fun rememberPermissionRequest(
    openSettings: (Context) -> Unit,
    isGranted: (Context) -> Boolean
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var waiting by remember { mutableStateOf<Job?>(null) }

    // The user may also come back without granting it
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        waiting?.cancel()
    }

    return {
        openSettings(context)
        waiting?.cancel()
        waiting = scope.launch {
            do delay(CHECK_INTERVAL_MS.milliseconds) while (!isGranted(context))
            context.returnToApp()
        }
    }
}

// Closes the settings page, which was opened on top of the app
private fun Context.returnToApp() {
    startActivity(
        Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    )
}
