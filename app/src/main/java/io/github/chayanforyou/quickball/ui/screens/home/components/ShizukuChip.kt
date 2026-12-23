package io.github.chayanforyou.quickball.ui.screens.home.components

import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.chayanforyou.quickball.R
import io.github.chayanforyou.quickball.shizuku.ShizukuShell
import rikka.shizuku.Shizuku

private const val PERMISSION_REQUEST_CODE = 1

private val RunningColor = Color(0xFF34A853)
private val StoppedColor = Color(0xFFF29900)

@Composable
fun ShizukuChip(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val state = rememberShizukuState(
        onPermissionResult = { granted ->
            if (granted) {
                onEnabledChange(true)
            } else {
                Toast.makeText(context, R.string.shizuku_denied, Toast.LENGTH_LONG).show()
            }
        }
    )
    var isInstalled by remember { mutableStateOf(ShizukuShell.isInstalled(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { isInstalled = ShizukuShell.isInstalled(context) }

    // A rooted phone can run it without the app
    val isMissing = state == ShizukuShell.State.NOT_RUNNING && !isInstalled

    val titleRes = when {
        !enabled || isMissing -> R.string.shizuku_use
        state == ShizukuShell.State.READY -> R.string.shizuku_running
        state == ShizukuShell.State.NO_PERMISSION -> R.string.shizuku_allow
        else -> R.string.shizuku_not_running
    }

    // Without this the chip takes 48dp of height
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Surface(
            onClick = {
                when {
                    isMissing -> runCatching { uriHandler.openUri(ShizukuShell.DOWNLOAD_URL) }
                    state == ShizukuShell.State.NO_PERMISSION -> Shizuku.requestPermission(PERMISSION_REQUEST_CODE)
                    else -> onEnabledChange(!enabled)
                }
            },
            modifier = modifier,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (enabled && !isMissing) {
                    val dotColor = if (state == ShizukuShell.State.READY) RunningColor else StoppedColor
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(dotColor, CircleShape)
                    )
                }
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun rememberShizukuState(onPermissionResult: (Boolean) -> Unit): ShizukuShell.State {
    var state by remember { mutableStateOf(ShizukuShell.state) }
    val currentOnPermissionResult by rememberUpdatedState(onPermissionResult)

    // The permission can change in the Shizuku app
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { state = ShizukuShell.state }

    DisposableEffect(Unit) {
        val onReceived = Shizuku.OnBinderReceivedListener { state = ShizukuShell.state }
        val onDead = Shizuku.OnBinderDeadListener { state = ShizukuShell.State.NOT_RUNNING }
        val onPermission = Shizuku.OnRequestPermissionResultListener { _, result ->
            state = ShizukuShell.state
            currentOnPermissionResult(result == PackageManager.PERMISSION_GRANTED)
        }
        Shizuku.addBinderReceivedListenerSticky(onReceived)
        Shizuku.addBinderDeadListener(onDead)
        Shizuku.addRequestPermissionResultListener(onPermission)

        onDispose {
            Shizuku.removeBinderReceivedListener(onReceived)
            Shizuku.removeBinderDeadListener(onDead)
            Shizuku.removeRequestPermissionResultListener(onPermission)
        }
    }
    return state
}
