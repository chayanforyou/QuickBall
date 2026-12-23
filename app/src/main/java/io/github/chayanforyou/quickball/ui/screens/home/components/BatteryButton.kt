package io.github.chayanforyou.quickball.ui.screens.home.components

import android.content.Context
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.chayanforyou.quickball.R
import io.github.chayanforyou.quickball.doki.AutoStartPermissionHelper
import io.github.chayanforyou.quickball.doki.DokiHint
import io.github.chayanforyou.quickball.doki.DokiPreference
import io.github.chayanforyou.quickball.utils.PermissionUtils

private const val SHAKE_CYCLE_MS = 2500

@Composable
fun BatteryButton(onClick: () -> Unit) {
    val context = LocalContext.current
    var needsAttention by remember { mutableStateOf(needsAttention(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        needsAttention = needsAttention(context)
    }

    val shake = if (needsAttention) rememberShake() else null

    IconButton(onClick = {
        DokiPreference.setSeen(context, DokiHint.BUTTON)
        needsAttention = false
        onClick()
    }) {
        Box {
            Icon(
                painter = painterResource(R.drawable.ic_skull),
                contentDescription = stringResource(R.string.remove_battery_restriction),
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = shake?.value ?: 0f }
            )
            if (needsAttention) {
                AttentionDot(modifier = Modifier.align(Alignment.TopEnd))
            }
        }
    }
}

private fun needsAttention(context: Context): Boolean {
    return !DokiPreference.isSeen(context, DokiHint.BUTTON) &&
            (PermissionUtils.isBatteryRestricted(context) ||
                    AutoStartPermissionHelper.isAutoStartPermissionAvailable(context))
}

@Composable
private fun rememberShake(): State<Float> {
    val transition = rememberInfiniteTransition(label = "battery")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = SHAKE_CYCLE_MS
                0f at 0
                -12f at 100
                12f at 200
                -10f at 300
                10f at 400
                -6f at 500
                6f at 600
                0f at 700
            }
        ),
        label = "batteryShake"
    )
}
