package io.github.chayanforyou.quickball.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.chayanforyou.quickball.R
import io.github.chayanforyou.quickball.core.QuickBallService
import io.github.chayanforyou.quickball.domain.AppDefaults
import io.github.chayanforyou.quickball.domain.models.MenuConnectorStyle
import io.github.chayanforyou.quickball.domain.models.MenuStyle
import io.github.chayanforyou.quickball.domain.models.QuickBallTheme
import io.github.chayanforyou.quickball.ui.components.AppCard
import io.github.chayanforyou.quickball.ui.components.AppSwitch
import io.github.chayanforyou.quickball.ui.components.AppTopBar
import io.github.chayanforyou.quickball.ui.components.SettingsCard
import io.github.chayanforyou.quickball.ui.components.SettingsHeader
import io.github.chayanforyou.quickball.ui.components.rememberDocumentOpener
import io.github.chayanforyou.quickball.ui.components.rememberDocumentSaver
import io.github.chayanforyou.quickball.ui.screens.settings.components.BackupRestoreCard
import io.github.chayanforyou.quickball.ui.screens.settings.components.ColorSettingRow
import io.github.chayanforyou.quickball.ui.screens.settings.components.CompactSwitchRow
import io.github.chayanforyou.quickball.ui.screens.settings.components.ConnectorStyleBottomSheet
import io.github.chayanforyou.quickball.ui.screens.settings.components.ConnectorStyleRow
import io.github.chayanforyou.quickball.ui.screens.settings.components.MenuStyleBottomSheet
import io.github.chayanforyou.quickball.ui.screens.settings.components.MenuStyleRow
import io.github.chayanforyou.quickball.ui.screens.settings.components.SliderSettingItem
import io.github.chayanforyou.quickball.ui.screens.settings.components.ThemeBottomSheet
import io.github.chayanforyou.quickball.ui.screens.settings.components.ThemePreviewColors
import io.github.chayanforyou.quickball.ui.screens.settings.components.ThemeRow
import io.github.chayanforyou.quickball.ui.viewmodels.QuickBallViewModel
import io.github.chayanforyou.quickball.utils.controlQuickBallService

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedSettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuickBallViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    fun updateBall() = context.controlQuickBallService(QuickBallService.ACTION_UPDATE_BALL)
    fun updatePill() = context.controlQuickBallService(QuickBallService.ACTION_UPDATE_PILL)

    // Null once any color was changed by hand
    val selectedTheme = QuickBallTheme.matching(
        ballColor = uiState.ballColor,
        ballIconColor = uiState.ballIconColor,
        ballBorderColor = uiState.ballBorderColor,
        menuColor = uiState.menuColor,
        menuIconColor = uiState.menuIconColor,
        menuBorderColor = uiState.menuBorderColor,
        connectorColor = uiState.menuConnectorColor,
        pillColor = uiState.pillColor,
        toastBgColor = uiState.toastBgColor,
        toastFgColor = uiState.toastFgColor
    )
    val currentThemeColors = ThemePreviewColors(
        ballColor = uiState.ballColor,
        ballIconColor = uiState.ballIconColor,
        ballBorderColor = uiState.ballBorderColor.takeIf { uiState.isBallBorderEnabled },
        menuColor = uiState.menuColor,
        menuIconColor = uiState.menuIconColor,
        menuBorderColor = uiState.menuBorderColor.takeIf { uiState.isMenuBorderEnabled },
        connectorColor = uiState.menuConnectorColor
    )

    var showMenuStyleSheet by remember { mutableStateOf(false) }
    var showConnectorStyleSheet by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    val exportTheme = rememberDocumentSaver(
        content = { viewModel.exportThemeConfig() },
        onResult = { saved ->
            val message = if (saved) R.string.theme_exported else R.string.theme_export_failed
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    )

    val importTheme = rememberDocumentOpener(".qbtheme") { json ->
        val imported = json != null && viewModel.importThemeConfig(json)
        if (imported) {
            updateBall()
            updatePill()
        }
        val message = if (imported) R.string.theme_imported else R.string.theme_import_failed
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.advanced_settings_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    Box {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(stringResource(R.string.import_export_theme)) } },
                            state = rememberTooltipState()
                        ) {
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = stringResource(R.string.import_export_theme)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.import_theme)) },
                                leadingIcon = { Icon(Icons.Outlined.FileDownload, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    importTheme()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.export_theme)) },
                                leadingIcon = { Icon(Icons.Outlined.FileUpload, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    exportTheme("quickball.qbtheme")
                                }
                            )
                        }
                    }
                }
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
            AppCard {
                ThemeRow(
                    title = stringResource(R.string.theme_title),
                    selectedTheme = selectedTheme,
                    currentColors = currentThemeColors,
                    connectorStyleName = uiState.menuConnectorStyle,
                    onReset = {
                        viewModel.applyTheme(QuickBallTheme.DEFAULT)
                        updateBall()
                        updatePill()
                    },
                    onClick = { showThemeSheet = true },
                    modifier = Modifier.padding(16.dp)
                )
            }

            SettingsCard {
                MenuStyleRow(
                    title = stringResource(R.string.menu_style_title),
                    selectedStyleName = uiState.menuStyle,
                    onReset = {
                        viewModel.resetMenuStyle()
                        updateBall()
                    },
                    onClick = { showMenuStyleSheet = true }
                )

                if (uiState.menuStyle == MenuStyle.DIAL.name) {
                    CompactSwitchRow(
                        title = stringResource(R.string.dial_peek_title),
                        checked = uiState.isDialPeekEnabled,
                        switchScale = 0.65f,
                        onCheckedChange = { viewModel.setDialPeekEnabled(it) }
                    )
                }
            }

            // Only some menu styles draw connectors
            if (MenuStyle.entries.find { it.name == uiState.menuStyle }?.hasConnectors != false) {
                SettingsHeader(title = stringResource(R.string.connector_section_title))

                SettingsCard {
                    ConnectorStyleRow(
                        title = stringResource(R.string.setting_style_title),
                        selectedStyleName = uiState.menuConnectorStyle,
                        onReset = { viewModel.resetMenuConnectorStyle() },
                        onClick = { showConnectorStyleSheet = true }
                    )

                    ColorSettingRow(
                        title = stringResource(R.string.setting_color_title),
                        color = uiState.menuConnectorColor,
                        onColorChange = viewModel::setMenuConnectorColor,
                        onReset = { viewModel.resetMenuConnectorColor() }
                    )

                    SliderSettingItem(
                        title = stringResource(R.string.setting_width_title),
                        value = uiState.menuConnectorWidth,
                        valueRange = AppDefaults.MENU_CONNECTOR_WIDTH_MIN..AppDefaults.MENU_CONNECTOR_WIDTH_MAX,
                        steps = 19,
                        decimals = 1,
                        enabled = uiState.menuConnectorStyle != MenuConnectorStyle.NONE.name,
                        onValueChange = { viewModel.setMenuConnectorWidth(it) },
                        onReset = { viewModel.resetMenuConnectorWidth() }
                    )
                }
            }

            SettingsHeader(title = stringResource(R.string.ball_header_title))

            SettingsCard {
                ColorSettingRow(
                    title = stringResource(R.string.setting_color_title),
                    color = uiState.ballColor,
                    onColorChange = {
                        viewModel.setBallColor(it)
                        updateBall()
                    },
                    onReset = {
                        viewModel.resetBallColor()
                        updateBall()
                    }
                )

                ColorSettingRow(
                    title = stringResource(R.string.ball_icon_color_title),
                    color = uiState.ballIconColor,
                    onColorChange = {
                        viewModel.setBallIconColor(it)
                        updateBall()
                    },
                    onReset = {
                        viewModel.resetBallIconColor()
                        updateBall()
                    }
                )

                SliderSettingItem(
                    title = stringResource(R.string.ball_size_title),
                    value = uiState.ballSize,
                    valueRange = AppDefaults.BALL_SIZE_MIN..AppDefaults.BALL_SIZE_MAX,
                    steps = 19,
                    onValueChange = { value ->
                        viewModel.setBallSize(value)
                        updateBall()
                    },
                    onReset = {
                        viewModel.resetBallSize()
                        updateBall()
                    }
                )

                SettingsSubHeader(title = stringResource(R.string.border_section_title)) {
                    AppSwitch(
                        checked = uiState.isBallBorderEnabled,
                        scale = 0.65f,
                        onCheckedChange = { enabled ->
                            viewModel.setBallBorderEnabled(enabled)
                            updateBall()
                        }
                    )
                }

                ColorSettingRow(
                    title = stringResource(R.string.setting_color_title),
                    color = uiState.ballBorderColor,
                    enabled = uiState.isBallBorderEnabled,
                    onColorChange = {
                        viewModel.setBallBorderColor(it)
                        updateBall()
                    },
                    onReset = {
                        viewModel.resetBallBorderColor()
                        updateBall()
                    }
                )

                SliderSettingItem(
                    title = stringResource(R.string.setting_width_title),
                    value = uiState.ballBorderWidth,
                    valueRange = AppDefaults.BORDER_WIDTH_MIN..AppDefaults.BORDER_WIDTH_MAX,
                    steps = 5,
                    decimals = 1,
                    enabled = uiState.isBallBorderEnabled,
                    onValueChange = { value ->
                        viewModel.setBallBorderWidth(value)
                        updateBall()
                    },
                    onReset = {
                        viewModel.resetBallBorderWidth()
                        updateBall()
                    }
                )
            }

            SettingsHeader(title = stringResource(R.string.menu_header_title))

            SettingsCard {
                ColorSettingRow(
                    title = stringResource(R.string.setting_color_title),
                    color = uiState.menuColor,
                    onColorChange = viewModel::setMenuColor,
                    onReset = { viewModel.resetMenuColor() }
                )

                ColorSettingRow(
                    title = stringResource(R.string.menu_icon_color_title),
                    color = uiState.menuIconColor,
                    onColorChange = viewModel::setMenuIconColor,
                    onReset = { viewModel.resetMenuIconColor() }
                )

                SliderSettingItem(
                    title = stringResource(R.string.menu_size_title),
                    value = uiState.menuSize,
                    valueRange = AppDefaults.MENU_SIZE_MIN..AppDefaults.MENU_SIZE_MAX,
                    steps = 15,
                    onValueChange = { viewModel.setMenuSize(it) },
                    onReset = { viewModel.resetMenuSize() }
                )

                SliderSettingItem(
                    title = stringResource(R.string.menu_icon_size_title),
                    value = uiState.menuIconSize,
                    valueRange = AppDefaults.MENU_ICON_SIZE_MIN..AppDefaults.MENU_ICON_SIZE_MAX,
                    steps = 19,
                    onValueChange = { viewModel.setMenuIconSize(it) },
                    onReset = { viewModel.resetMenuIconSize() }
                )

                SliderSettingItem(
                    title = stringResource(R.string.menu_radius_title),
                    value = uiState.menuRadius,
                    valueRange = AppDefaults.MENU_RADIUS_MIN..AppDefaults.MENU_RADIUS_MAX,
                    steps = 59,
                    onValueChange = { viewModel.setMenuRadius(it) },
                    onReset = { viewModel.resetMenuRadius() }
                )

                SettingsSubHeader(title = stringResource(R.string.border_section_title)) {
                    AppSwitch(
                        checked = uiState.isMenuBorderEnabled,
                        scale = 0.65f,
                        onCheckedChange = { viewModel.setMenuBorderEnabled(it) }
                    )
                }

                ColorSettingRow(
                    title = stringResource(R.string.setting_color_title),
                    color = uiState.menuBorderColor,
                    enabled = uiState.isMenuBorderEnabled,
                    onColorChange = viewModel::setMenuBorderColor,
                    onReset = { viewModel.resetMenuBorderColor() }
                )

                SliderSettingItem(
                    title = stringResource(R.string.setting_width_title),
                    value = uiState.menuBorderWidth,
                    valueRange = AppDefaults.BORDER_WIDTH_MIN..AppDefaults.BORDER_WIDTH_MAX,
                    steps = 5,
                    decimals = 1,
                    enabled = uiState.isMenuBorderEnabled,
                    onValueChange = { viewModel.setMenuBorderWidth(it) },
                    onReset = { viewModel.resetMenuBorderWidth() }
                )
            }

            SettingsHeader(title = stringResource(R.string.pill_header_title))

            SettingsCard {
                ColorSettingRow(
                    title = stringResource(R.string.setting_color_title),
                    color = uiState.pillColor,
                    onColorChange = {
                        viewModel.setPillColor(it)
                        updatePill()
                    },
                    onReset = {
                        viewModel.resetPillColor()
                        updatePill()
                    }
                )

                SliderSettingItem(
                    title = stringResource(R.string.pill_height_title),
                    value = uiState.pillHeight,
                    valueRange = AppDefaults.PILL_HEIGHT_MIN..AppDefaults.PILL_HEIGHT_MAX,
                    steps = 49,
                    onValueChange = { value ->
                        viewModel.setPillHeight(value)
                        updatePill()
                    },
                    onReset = {
                        viewModel.resetPillHeight()
                        updatePill()
                    }
                )

                SliderSettingItem(
                    title = stringResource(R.string.pill_thickness_title),
                    value = uiState.pillThickness,
                    valueRange = AppDefaults.PILL_THICKNESS_MIN..AppDefaults.PILL_THICKNESS_MAX,
                    steps = 8,
                    onValueChange = { value ->
                        viewModel.setPillThickness(value)
                        updatePill()
                    },
                    onReset = {
                        viewModel.resetPillThickness()
                        updatePill()
                    }
                )

                SliderSettingItem(
                    title = stringResource(R.string.pill_touch_width_title),
                    value = uiState.pillTouchWidth,
                    valueRange = AppDefaults.PILL_TOUCH_WIDTH_MIN..AppDefaults.PILL_TOUCH_WIDTH_MAX,
                    steps = 34,
                    onValueChange = { value ->
                        viewModel.setPillTouchWidth(value)
                        updatePill()
                    },
                    onReset = {
                        viewModel.resetPillTouchWidth()
                        updatePill()
                    }
                )
            }

            SettingsHeader(title = stringResource(R.string.toast_header_title))

            SettingsCard {
                ColorSettingRow(
                    title = stringResource(R.string.toast_bg_color_title),
                    color = uiState.toastBgColor,
                    onColorChange = viewModel::setToastBgColor,
                    onReset = { viewModel.resetToastBgColor() }
                )

                ColorSettingRow(
                    title = stringResource(R.string.toast_fg_color_title),
                    color = uiState.toastFgColor,
                    onColorChange = viewModel::setToastFgColor,
                    onReset = { viewModel.resetToastFgColor() }
                )
            }

            SettingsHeader(title = stringResource(R.string.backup_section_title))

            BackupRestoreCard(
                viewModel = viewModel,
                onRestored = { context.controlQuickBallService(QuickBallService.ACTION_RELOAD) }
            )
        }
    }

    if (showThemeSheet) {
        ThemeBottomSheet(
            title = stringResource(R.string.theme_title),
            selectedTheme = selectedTheme,
            connectorStyleName = uiState.menuConnectorStyle,
            onThemeSelected = { theme ->
                viewModel.applyTheme(theme)
                updateBall()
                updatePill()
            },
            onDismissRequest = { showThemeSheet = false }
        )
    }

    if (showMenuStyleSheet) {
        MenuStyleBottomSheet(
            title = stringResource(R.string.menu_style_title),
            selectedStyleName = uiState.menuStyle,
            onStyleSelected = {
                viewModel.setMenuStyle(it.name)
                updateBall()
            },
            onDismissRequest = { showMenuStyleSheet = false }
        )
    }

    if (showConnectorStyleSheet) {
        ConnectorStyleBottomSheet(
            title = stringResource(R.string.connector_section_title),
            selectedStyleName = uiState.menuConnectorStyle,
            onStyleSelected = { viewModel.setMenuConnectorStyle(it.name) },
            onDismissRequest = { showConnectorStyleSheet = false }
        )
    }
}

@Composable
private fun SettingsSubHeader(
    title: String,
    trailing: (@Composable () -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            trailing?.invoke()
        }
    }
}
