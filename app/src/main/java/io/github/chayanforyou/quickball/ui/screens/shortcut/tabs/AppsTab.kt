package io.github.chayanforyou.quickball.ui.screens.shortcut.tabs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.quickball.domain.models.InstalledApp
import io.github.chayanforyou.quickball.domain.models.QuickBallMenuItem
import io.github.chayanforyou.quickball.ui.components.AppCard
import io.github.chayanforyou.quickball.ui.screens.shortcut.components.AppIcon
import io.github.chayanforyou.quickball.ui.screens.shortcut.components.IconRow
import io.github.chayanforyou.quickball.utils.loadInstalledApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppsTab(
    query: String,
    selectedKeys: Set<String>,
    onSelect: (QuickBallMenuItem) -> Unit
) {
    val context = LocalContext.current

    // Null while loading
    val apps by produceState<List<InstalledApp>?>(null) {
        value = withContext(Dispatchers.IO) { context.loadInstalledApps() }
    }
    val filteredApps = remember(query, apps) {
        apps?.filter { it.appName.contains(query, ignoreCase = true) }
    }

    if (filteredApps == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    AppCard(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(filteredApps) { app ->
                val isEnabled = app.packageName !in selectedKeys
                IconRow(
                    title = app.appName,
                    icon = { AppIcon(app.icon, size = 36.dp) },
                    modifier = Modifier
                        .clickable(enabled = isEnabled) {
                            onSelect(QuickBallMenuItem.createAppMenuItem(app.appName, app.packageName))
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    enabled = isEnabled
                )
            }
        }
    }
}
