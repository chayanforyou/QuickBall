package io.github.chayanforyou.quickball.ui.screens.shortcut

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.chayanforyou.quickball.domain.models.QuickBallMenuItem
import io.github.chayanforyou.quickball.ui.components.BackButton
import io.github.chayanforyou.quickball.ui.screens.shortcut.components.SearchField
import io.github.chayanforyou.quickball.ui.screens.shortcut.components.ShortcutTab
import io.github.chayanforyou.quickball.ui.screens.shortcut.components.ShortcutTabChips
import io.github.chayanforyou.quickball.ui.screens.shortcut.tabs.ActionsTab
import io.github.chayanforyou.quickball.ui.screens.shortcut.tabs.AppsTab
import io.github.chayanforyou.quickball.ui.screens.shortcut.tabs.ShortcutsTab
import io.github.chayanforyou.quickball.ui.viewmodels.QuickBallViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectShortcutScreen(
    targetIndex: Int,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuickBallViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedKeys = uiState.selectedMenuItems.map { it.key }.toSet()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    val query = searchQuery.trim()

    val pagerState = rememberPagerState { ShortcutTab.entries.size }
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    // Close the search keyboard when the tab changes
    LaunchedEffect(pagerState.currentPage) {
        focusManager.clearFocus()
    }

    fun select(item: QuickBallMenuItem) {
        viewModel.selectMenuItem(targetIndex, item)
        onNavigateBack()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    SearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                navigationIcon = { BackButton(onClick = onNavigateBack) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ShortcutTabChips(
                selectedTab = ShortcutTab.entries[pagerState.targetPage],
                onTabClick = { coroutineScope.launch { pagerState.animateScrollToPage(it.ordinal) } }
            )

            // Keep every tab alive so the lists load once
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                beyondViewportPageCount = ShortcutTab.entries.lastIndex
            ) { page ->
                when (ShortcutTab.entries[page]) {
                    ShortcutTab.ACTIONS -> ActionsTab(query, selectedKeys, ::select)
                    ShortcutTab.APPS -> AppsTab(query, selectedKeys, ::select)
                    ShortcutTab.SHORTCUTS -> ShortcutsTab(query, selectedKeys, ::select)
                }
            }
        }
    }
}
