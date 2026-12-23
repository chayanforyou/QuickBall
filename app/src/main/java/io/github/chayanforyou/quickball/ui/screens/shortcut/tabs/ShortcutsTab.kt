package io.github.chayanforyou.quickball.ui.screens.shortcut.tabs

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.quickball.R
import io.github.chayanforyou.quickball.domain.models.AppShortcut
import io.github.chayanforyou.quickball.domain.models.QuickBallMenuItem
import io.github.chayanforyou.quickball.domain.models.ShortcutApp
import io.github.chayanforyou.quickball.ui.screens.shortcut.components.ShortcutAppCard
import io.github.chayanforyou.quickball.utils.encodeIcon
import io.github.chayanforyou.quickball.utils.loadShortcutApps
import io.github.chayanforyou.quickball.utils.readCreatedShortcut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ShortcutsTab(
    query: String,
    selectedKeys: Set<String>,
    onSelect: (QuickBallMenuItem) -> Unit
) {
    val context = LocalContext.current

    var expandedPackage by rememberSaveable { mutableStateOf<String?>(null) }

    // App whose creator screen is open
    var creatorPackage by rememberSaveable { mutableStateOf<String?>(null) }

    // Null while loading
    val apps by produceState<List<ShortcutApp>?>(null) {
        value = withContext(Dispatchers.IO) { context.loadShortcutApps() }
    }
    val filteredApps = remember(query, apps) {
        apps?.filter { it.appName.contains(query, ignoreCase = true) }
    }

    fun showNotSupported() {
        Toast.makeText(context, R.string.app_shortcut_not_supported, Toast.LENGTH_SHORT).show()
    }

    val creatorLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        // No data means the user went back
        val data = result.data ?: return@rememberLauncherForActivityResult
        val item = creatorPackage?.let { context.readCreatedShortcut(it, data) }
        if (item != null) onSelect(item) else showNotSupported()
    }

    fun onShortcutClick(app: ShortcutApp, shortcut: AppShortcut) {
        if (shortcut.creator == null) {
            onSelect(
                QuickBallMenuItem.createAppMenuItem(
                    appName = shortcut.title,
                    packageName = app.packageName,
                    shortcutIntent = shortcut.intentUri,
                    shortcutIcon = shortcut.icon?.encodeIcon()
                )
            )
            return
        }

        creatorPackage = app.packageName
        runCatching {
            creatorLauncher.launch(Intent(Intent.ACTION_CREATE_SHORTCUT).setComponent(shortcut.creator))
        }.onFailure { showNotSupported() }
    }

    if (filteredApps == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val listState = rememberLazyListState()

    // Back to the top when the search changes
    LaunchedEffect(query) {
        listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items = filteredApps, key = { it.packageName }) { app ->
            val isExpanded = expandedPackage == app.packageName
            ShortcutAppCard(
                app = app,
                isExpanded = isExpanded,
                selectedKeys = selectedKeys,
                onToggle = { expandedPackage = if (isExpanded) null else app.packageName },
                onShortcutClick = { onShortcutClick(app, it) }
            )
        }
    }
}
