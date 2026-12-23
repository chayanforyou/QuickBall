package io.github.chayanforyou.quickball.ui.screens.settings.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.chayanforyou.quickball.ui.components.AppSwitch
import io.github.chayanforyou.quickball.ui.components.SWITCH_SCALE

@Composable
fun CompactSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchScale: Float = SWITCH_SCALE
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        AppSwitch(
            checked = checked,
            scale = switchScale,
            onCheckedChange = onCheckedChange
        )
    }
}
