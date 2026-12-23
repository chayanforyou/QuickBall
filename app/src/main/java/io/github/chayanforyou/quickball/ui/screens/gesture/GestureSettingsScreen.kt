package io.github.chayanforyou.quickball.ui.screens.gesture

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.chayanforyou.quickball.R
import io.github.chayanforyou.quickball.domain.models.HapticIntensity
import io.github.chayanforyou.quickball.domain.models.PillGesture
import io.github.chayanforyou.quickball.ui.components.AppCard
import io.github.chayanforyou.quickball.ui.components.AppTopBar
import io.github.chayanforyou.quickball.ui.components.SettingsCard
import io.github.chayanforyou.quickball.ui.components.SettingsHeader
import io.github.chayanforyou.quickball.ui.screens.settings.components.CompactSwitchRow
import io.github.chayanforyou.quickball.ui.screens.settings.components.GestureActionBottomSheet
import io.github.chayanforyou.quickball.ui.screens.settings.components.GestureSettingRow
import io.github.chayanforyou.quickball.ui.screens.settings.components.SegmentedSelector
import io.github.chayanforyou.quickball.ui.viewmodels.QuickBallViewModel
import io.github.chayanforyou.quickball.utils.performHapticFeedback

@Composable
fun GestureSettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuickBallViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val isGestureEnabled = uiState.isGestureEnabled
    val isHapticFeedbackEnabled = uiState.isHapticFeedbackEnabled
    val hapticIntensity = uiState.hapticIntensity

    val actionNames = mapOf(
        PillGesture.SINGLE_TAP to uiState.singleTapAction,
        PillGesture.DOUBLE_TAP to uiState.doubleTapAction,
        PillGesture.TRIPLE_TAP to uiState.tripleTapAction,
        PillGesture.LONG_PRESS to uiState.longPressAction,
        PillGesture.SWIPE_UP to uiState.swipeUpAction,
        PillGesture.SWIPE_DOWN to uiState.swipeDownAction
    )

    var activeGestureBottomSheet by remember { mutableStateOf<PillGesture?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.gestures_haptics_title),
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsHeader(title = stringResource(R.string.gesture_header_title), topPadding = 0.dp)

            // Gesture Requirement Notice Card
            AppCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.gesture_requirement_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            }

            SettingsCard {
                CompactSwitchRow(
                    title = stringResource(R.string.enable_gestures_title),
                    checked = isGestureEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setGestureEnabled(enabled)
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PillGesture.entries.forEach { gesture ->
                    GestureSettingRow(
                        title = stringResource(gesture.titleRes),
                        actionName = actionNames.getValue(gesture),
                        enabled = isGestureEnabled,
                        onClick = { activeGestureBottomSheet = gesture }
                    )
                }
            }

            SettingsHeader(title = stringResource(R.string.haptics_header_title))

            SettingsCard {
                CompactSwitchRow(
                    title = stringResource(R.string.vibration_feedback_title),
                    checked = isHapticFeedbackEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setHapticFeedbackEnabled(enabled)
                        if (enabled) context.performHapticFeedback()
                    }
                )

                SegmentedSelector(
                    items = HapticIntensity.entries,
                    selectedItem = HapticIntensity.entries.find { it.name == hapticIntensity },
                    itemTitle = { stringResource(it.titleRes) },
                    enabled = isHapticFeedbackEnabled,
                    onItemSelected = { intensity ->
                        viewModel.setHapticIntensity(intensity.name)
                        context.performHapticFeedback()
                    }
                )
            }
        }
    }

    activeGestureBottomSheet?.let { gesture ->
        val onSelect = when (gesture) {
            PillGesture.SINGLE_TAP -> viewModel::setSingleTapAction
            PillGesture.DOUBLE_TAP -> viewModel::setDoubleTapAction
            PillGesture.TRIPLE_TAP -> viewModel::setTripleTapAction
            PillGesture.LONG_PRESS -> viewModel::setLongPressAction
            PillGesture.SWIPE_UP -> viewModel::setSwipeUpAction
            PillGesture.SWIPE_DOWN -> viewModel::setSwipeDownAction
        }

        GestureActionBottomSheet(
            title = stringResource(gesture.titleRes),
            currentActionName = actionNames.getValue(gesture),
            onActionSelected = { onSelect(it.name) },
            onDismissRequest = { activeGestureBottomSheet = null }
        )
    }
}
