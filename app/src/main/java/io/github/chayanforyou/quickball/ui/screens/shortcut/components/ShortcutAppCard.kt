package io.github.chayanforyou.quickball.ui.screens.shortcut.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.quickball.domain.models.AppShortcut
import io.github.chayanforyou.quickball.domain.models.ShortcutApp
import io.github.chayanforyou.quickball.ui.components.AppCard

@Composable
fun ShortcutAppCard(
    app: ShortcutApp,
    isExpanded: Boolean,
    selectedKeys: Set<String>,
    onToggle: () -> Unit,
    onShortcutClick: (AppShortcut) -> Unit,
    modifier: Modifier = Modifier
) {
    val arrowRotation by animateFloatAsState(if (isExpanded) 180f else 0f, label = "arrow")

    AppCard(modifier = modifier) {
        IconRow(
            title = app.appName,
            icon = { AppIcon(app.icon, size = 36.dp) },
            modifier = Modifier
                .clickable(onClick = onToggle)
                .semantics {
                    // Let's screen readers announce whether the list is open
                    val toggle = { onToggle(); true }
                    if (isExpanded) collapse(action = toggle) else expand(action = toggle)
                }
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Text(
                    text = app.shortcuts.size.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(arrowRotation)
            )
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                app.shortcuts.forEach { shortcut ->
                    val isEnabled = shortcut.intentUri !in selectedKeys
                    IconRow(
                        title = shortcut.title,
                        icon = { AppIcon(shortcut.icon ?: app.icon, size = 28.dp) },
                        modifier = Modifier
                            .clickable(enabled = isEnabled) { onShortcutClick(shortcut) }
                            .padding(start = 24.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                        enabled = isEnabled
                    )
                }
            }
        }
    }
}
