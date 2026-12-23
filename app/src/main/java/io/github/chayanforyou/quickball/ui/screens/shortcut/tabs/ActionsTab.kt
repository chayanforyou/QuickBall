package io.github.chayanforyou.quickball.ui.screens.shortcut.tabs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.quickball.domain.models.QuickBallMenuItem
import io.github.chayanforyou.quickball.ui.components.AppCard
import io.github.chayanforyou.quickball.ui.screens.shortcut.components.IconRow

@Composable
fun ActionsTab(
    query: String,
    selectedKeys: Set<String>,
    onSelect: (QuickBallMenuItem) -> Unit
) {
    val context = LocalContext.current
    val filteredItems = QuickBallMenuItem.getAllMenuItems().filter {
        it.getTitle(context).contains(query, ignoreCase = true)
    }

    AppCard(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            filteredItems.forEach { item ->
                val isEnabled = item.key !in selectedKeys
                IconRow(
                    title = item.getTitle(context),
                    icon = {
                        Icon(
                            painter = painterResource(item.iconRes),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    modifier = Modifier
                        .clickable(enabled = isEnabled) { onSelect(item) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    enabled = isEnabled
                )
            }
        }
    }
}
