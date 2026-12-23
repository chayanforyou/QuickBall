package io.github.chayanforyou.quickball.ui.screens.shortcut.components

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.quickball.R

enum class ShortcutTab(@StringRes val titleRes: Int) {
    ACTIONS(R.string.actions_title),
    APPS(R.string.apps_title),
    SHORTCUTS(R.string.shortcuts_title)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortcutTabChips(
    selectedTab: ShortcutTab,
    onTabClick: (ShortcutTab) -> Unit
) {
    // Without this every chip takes 48dp of height
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShortcutTab.entries.forEach { tab ->
                FilterChip(
                    selected = tab == selectedTab,
                    onClick = { onTabClick(tab) },
                    label = {
                        Text(
                            text = stringResource(tab.titleRes),
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    },
                    shape = CircleShape,
                    border = null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }
    }
}
