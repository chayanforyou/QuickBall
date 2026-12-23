package io.github.chayanforyou.quickball.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.chayanforyou.quickball.domain.AppDefaults
import io.github.chayanforyou.quickball.domain.AppPreference
import io.github.chayanforyou.quickball.domain.models.BackupConfig
import io.github.chayanforyou.quickball.domain.models.HapticIntensity
import io.github.chayanforyou.quickball.domain.models.MenuAction
import io.github.chayanforyou.quickball.domain.models.MenuConnectorStyle
import io.github.chayanforyou.quickball.domain.models.MenuStyle
import io.github.chayanforyou.quickball.domain.models.QuickBallMenuItem
import io.github.chayanforyou.quickball.domain.models.QuickBallTheme
import io.github.chayanforyou.quickball.domain.models.ThemeConfig
import io.github.chayanforyou.quickball.domain.models.ThemeConfig.Companion.parseColor
import io.github.chayanforyou.quickball.domain.models.ThemeConfig.Companion.toHex
import io.github.chayanforyou.quickball.utils.resolveShortcutIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class QuickBallUiState(
    val isQuickBallEnabled: Boolean = true,
    val lockBallPosition: Boolean = false,
    val showOnLockScreen: Boolean = false,
    val hideOnLandscape: Boolean = false,
    val stickToEdge: Boolean = true,
    val isShizukuEnabled: Boolean = false,
    val ballSize: Float = AppDefaults.BALL_SIZE,
    val ballColor: Int = AppDefaults.BALL_COLOR,
    val ballIconColor: Int = AppDefaults.BALL_ICON_COLOR,
    val menuStyle: String = AppDefaults.MENU_STYLE,
    val isDialPeekEnabled: Boolean = AppDefaults.DIAL_PEEK_ENABLED,
    val menuColor: Int = AppDefaults.MENU_COLOR,
    val menuIconColor: Int = AppDefaults.MENU_ICON_COLOR,
    val isBallBorderEnabled: Boolean = AppDefaults.BALL_BORDER_ENABLED,
    val ballBorderColor: Int = AppDefaults.BALL_BORDER_COLOR,
    val ballBorderWidth: Float = AppDefaults.BALL_BORDER_WIDTH,
    val isMenuBorderEnabled: Boolean = AppDefaults.MENU_BORDER_ENABLED,
    val menuBorderColor: Int = AppDefaults.MENU_BORDER_COLOR,
    val menuBorderWidth: Float = AppDefaults.MENU_BORDER_WIDTH,
    val menuConnectorColor: Int = AppDefaults.MENU_CONNECTOR_COLOR,
    val menuConnectorStyle: String = AppDefaults.MENU_CONNECTOR_STYLE,
    val menuConnectorWidth: Float = AppDefaults.MENU_CONNECTOR_WIDTH,
    val menuSize: Float = AppDefaults.MENU_SIZE,
    val menuIconSize: Float = AppDefaults.MENU_ICON_SIZE,
    val menuRadius: Float = AppDefaults.MENU_RADIUS,
    val toastBgColor: Int = AppDefaults.TOAST_BG_COLOR,
    val toastFgColor: Int = AppDefaults.TOAST_FG_COLOR,
    val pillColor: Int = AppDefaults.PILL_COLOR,
    val pillHeight: Float = AppDefaults.PILL_HEIGHT,
    val pillThickness: Float = AppDefaults.PILL_THICKNESS,
    val pillTouchWidth: Float = AppDefaults.PILL_TOUCH_WIDTH,
    val isGestureEnabled: Boolean = AppDefaults.GESTURE_ENABLED,
    val singleTapAction: String = AppDefaults.SINGLE_TAP_ACTION,
    val doubleTapAction: String = AppDefaults.DOUBLE_TAP_ACTION,
    val tripleTapAction: String = AppDefaults.TRIPLE_TAP_ACTION,
    val longPressAction: String = AppDefaults.LONG_PRESS_ACTION,
    val swipeUpAction: String = AppDefaults.SWIPE_UP_ACTION,
    val swipeDownAction: String = AppDefaults.SWIPE_DOWN_ACTION,
    val isHapticFeedbackEnabled: Boolean = AppDefaults.HAPTIC_FEEDBACK_ENABLED,
    val hapticIntensity: String = AppDefaults.HAPTIC_INTENSITY,
    val isAccessibilityGranted: Boolean = false,
    val selectedMenuItems: List<QuickBallMenuItem> = emptyList(),
    val autoHideApps: Set<String> = emptySet()
)

class QuickBallViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreference.getInstance(application)

    private val _uiState = MutableStateFlow(
        QuickBallUiState(
            isQuickBallEnabled = prefs.isQuickBallEnabled,
            lockBallPosition = prefs.isLockBallPositionEnabled,
            showOnLockScreen = prefs.isShowOnLockScreenEnabled,
            hideOnLandscape = prefs.isHideOnLandscapeEnabled,
            stickToEdge = prefs.isStickToEdgeEnabled,
            isShizukuEnabled = prefs.isShizukuEnabled,
            ballSize = prefs.ballSize,
            ballColor = prefs.ballColor,
            ballIconColor = prefs.ballIconColor,
            menuStyle = prefs.menuStyle,
            isDialPeekEnabled = prefs.isDialPeekEnabled,
            menuColor = prefs.menuColor,
            menuIconColor = prefs.menuIconColor,
            isBallBorderEnabled = prefs.isBallBorderEnabled,
            ballBorderColor = prefs.ballBorderColor,
            ballBorderWidth = prefs.ballBorderWidth,
            isMenuBorderEnabled = prefs.isMenuBorderEnabled,
            menuBorderColor = prefs.menuBorderColor,
            menuBorderWidth = prefs.menuBorderWidth,
            menuConnectorColor = prefs.menuConnectorColor,
            menuConnectorStyle = prefs.menuConnectorStyle,
            menuConnectorWidth = prefs.menuConnectorWidth,
            menuSize = prefs.menuSize,
            menuIconSize = prefs.menuIconSize,
            menuRadius = prefs.menuRadius,
            toastBgColor = prefs.toastBgColor,
            toastFgColor = prefs.toastFgColor,
            pillColor = prefs.pillColor,
            pillHeight = prefs.pillHeight,
            pillThickness = prefs.pillThickness,
            pillTouchWidth = prefs.pillTouchWidth,
            isGestureEnabled = prefs.isGestureEnabled,
            singleTapAction = prefs.singleTapAction,
            doubleTapAction = prefs.doubleTapAction,
            tripleTapAction = prefs.tripleTapAction,
            longPressAction = prefs.longPressAction,
            swipeUpAction = prefs.swipeUpAction,
            swipeDownAction = prefs.swipeDownAction,
            isHapticFeedbackEnabled = prefs.isHapticFeedbackEnabled,
            hapticIntensity = prefs.hapticIntensity,
            selectedMenuItems = prefs.selectedMenuItems,
            autoHideApps = prefs.autoHideApps
        )
    )
    val uiState: StateFlow<QuickBallUiState> = _uiState.asStateFlow()

    private val _isOnboardingCompleted = MutableStateFlow(prefs.isOnboardingCompleted)
    val isOnboardingCompleted: StateFlow<Boolean> = _isOnboardingCompleted.asStateFlow()

    private val _targetIndex = MutableStateFlow(0)
    val targetIndex: StateFlow<Int> = _targetIndex.asStateFlow()

    fun setTargetIndex(index: Int) {
        _targetIndex.value = index
    }

    fun refreshPermissionsState(isAccessibilityGranted: Boolean) {
        _uiState.update {
            it.copy(
                isAccessibilityGranted = isAccessibilityGranted,
                isQuickBallEnabled = prefs.isQuickBallEnabled
            )
        }
    }

    fun setOnboardingCompleted(completed: Boolean = true) {
        prefs.isOnboardingCompleted = completed
        _isOnboardingCompleted.value = completed
    }

    fun setQuickBallEnabled(enabled: Boolean) {
        prefs.isQuickBallEnabled = enabled
        _uiState.update { it.copy(isQuickBallEnabled = enabled) }
    }

    fun setLockBallPosition(enabled: Boolean) {
        prefs.isLockBallPositionEnabled = enabled
        _uiState.update { it.copy(lockBallPosition = enabled) }
    }

    fun setShowOnLockScreen(enabled: Boolean) {
        prefs.isShowOnLockScreenEnabled = enabled
        _uiState.update { it.copy(showOnLockScreen = enabled) }
    }

    fun setHideOnLandscape(enabled: Boolean) {
        prefs.isHideOnLandscapeEnabled = enabled
        _uiState.update { it.copy(hideOnLandscape = enabled) }
    }

    fun setShizukuEnabled(enabled: Boolean) {
        prefs.isShizukuEnabled = enabled
        _uiState.update { it.copy(isShizukuEnabled = enabled) }
    }

    fun setStickToEdge(enabled: Boolean) {
        prefs.isStickToEdgeEnabled = enabled
        _uiState.update { it.copy(stickToEdge = enabled) }
    }

    fun setBallSize(size: Float) {
        prefs.ballSize = size
        _uiState.update { it.copy(ballSize = size) }
    }

    fun setBallColor(color: Int) {
        prefs.ballColor = color
        _uiState.update { it.copy(ballColor = color) }
    }

    fun setBallIconColor(color: Int) {
        prefs.ballIconColor = color
        _uiState.update { it.copy(ballIconColor = color) }
    }

    fun setMenuColor(color: Int) {
        prefs.menuColor = color
        _uiState.update { it.copy(menuColor = color) }
    }

    fun setMenuIconColor(color: Int) {
        prefs.menuIconColor = color
        _uiState.update { it.copy(menuIconColor = color) }
    }

    fun setBallBorderEnabled(enabled: Boolean) {
        prefs.isBallBorderEnabled = enabled
        _uiState.update { it.copy(isBallBorderEnabled = enabled) }
    }

    fun setBallBorderColor(color: Int) {
        prefs.ballBorderColor = color
        _uiState.update { it.copy(ballBorderColor = color) }
    }

    fun setBallBorderWidth(width: Float) {
        // Snap to half dp so slider float drift is not stored
        val snapped = (width * 2).roundToInt() / 2f
        prefs.ballBorderWidth = snapped
        _uiState.update { it.copy(ballBorderWidth = snapped) }
    }

    fun setMenuBorderEnabled(enabled: Boolean) {
        prefs.isMenuBorderEnabled = enabled
        _uiState.update { it.copy(isMenuBorderEnabled = enabled) }
    }

    fun setMenuBorderColor(color: Int) {
        prefs.menuBorderColor = color
        _uiState.update { it.copy(menuBorderColor = color) }
    }

    fun setMenuBorderWidth(width: Float) {
        // Snap to half dp so slider float drift is not stored
        val snapped = (width * 2).roundToInt() / 2f
        prefs.menuBorderWidth = snapped
        _uiState.update { it.copy(menuBorderWidth = snapped) }
    }

    fun setMenuConnectorColor(color: Int) {
        prefs.menuConnectorColor = color
        _uiState.update { it.copy(menuConnectorColor = color) }
    }

    fun applyTheme(theme: QuickBallTheme) {
        setBallColor(theme.ballColor)
        setBallIconColor(theme.ballIconColor)
        setBallBorderColor(theme.ballBorderColor)
        setBallBorderEnabled(theme.isBorderEnabled)
        setMenuColor(theme.menuColor)
        setMenuIconColor(theme.menuIconColor)
        setMenuBorderColor(theme.menuBorderColor)
        setMenuBorderEnabled(theme.isBorderEnabled)
        setMenuConnectorColor(theme.connectorColor)
        setPillColor(theme.pillColor)
        setToastBgColor(theme.toastBgColor)
        setToastFgColor(theme.toastFgColor)
    }

    fun exportThemeConfig(): String = currentThemeConfig().toJson()

    private fun currentThemeConfig(): ThemeConfig {
        val state = _uiState.value
        return ThemeConfig(
            ball = ThemeConfig.Ball(
                color = state.ballColor.toHex(),
                iconColor = state.ballIconColor.toHex(),
                size = state.ballSize,
                border = ThemeConfig.Border(
                    enabled = state.isBallBorderEnabled,
                    color = state.ballBorderColor.toHex(),
                    width = state.ballBorderWidth
                )
            ),
            menu = ThemeConfig.Menu(
                style = state.menuStyle,
                dialPeek = state.isDialPeekEnabled,
                color = state.menuColor.toHex(),
                iconColor = state.menuIconColor.toHex(),
                size = state.menuSize,
                iconSize = state.menuIconSize,
                radius = state.menuRadius,
                border = ThemeConfig.Border(
                    enabled = state.isMenuBorderEnabled,
                    color = state.menuBorderColor.toHex(),
                    width = state.menuBorderWidth
                )
            ),
            connector = ThemeConfig.Connector(
                style = state.menuConnectorStyle,
                color = state.menuConnectorColor.toHex(),
                width = state.menuConnectorWidth
            ),
            pill = ThemeConfig.Pill(
                color = state.pillColor.toHex(),
                height = state.pillHeight,
                thickness = state.pillThickness,
                touchWidth = state.pillTouchWidth
            ),
            toast = ThemeConfig.Toast(
                backgroundColor = state.toastBgColor.toHex(),
                textColor = state.toastFgColor.toHex()
            )
        )
    }

    fun importThemeConfig(json: String): Boolean {
        applyThemeConfig(ThemeConfig.fromJson(json) ?: return false)
        return true
    }

    private fun applyThemeConfig(config: ThemeConfig) {
        config.ball?.let { ball ->
            parseColor(ball.color)?.let { setBallColor(it) }
            parseColor(ball.iconColor)?.let { setBallIconColor(it) }
            ball.size.fitIn(AppDefaults.BALL_SIZE_MIN, AppDefaults.BALL_SIZE_MAX)?.let { setBallSize(it) }
            ball.border?.let { border ->
                border.enabled?.let { setBallBorderEnabled(it) }
                parseColor(border.color)?.let { setBallBorderColor(it) }
                border.width.fitIn(AppDefaults.BORDER_WIDTH_MIN, AppDefaults.BORDER_WIDTH_MAX)?.let { setBallBorderWidth(it) }
            }
        }

        config.menu?.let { menu ->
            menu.style
                ?.takeIf { style -> MenuStyle.entries.any { it.name == style } }
                ?.let { setMenuStyle(it) }
            menu.dialPeek?.let { setDialPeekEnabled(it) }
            parseColor(menu.color)?.let { setMenuColor(it) }
            parseColor(menu.iconColor)?.let { setMenuIconColor(it) }
            menu.size.fitIn(AppDefaults.MENU_SIZE_MIN, AppDefaults.MENU_SIZE_MAX)?.let { setMenuSize(it) }
            menu.iconSize.fitIn(AppDefaults.MENU_ICON_SIZE_MIN, AppDefaults.MENU_ICON_SIZE_MAX)?.let { setMenuIconSize(it) }
            menu.radius.fitIn(AppDefaults.MENU_RADIUS_MIN, AppDefaults.MENU_RADIUS_MAX)?.let { setMenuRadius(it) }
            menu.border?.let { border ->
                border.enabled?.let { setMenuBorderEnabled(it) }
                parseColor(border.color)?.let { setMenuBorderColor(it) }
                border.width.fitIn(AppDefaults.BORDER_WIDTH_MIN, AppDefaults.BORDER_WIDTH_MAX)?.let { setMenuBorderWidth(it) }
            }
        }

        config.connector?.let { connector ->
            connector.style
                ?.takeIf { style -> MenuConnectorStyle.entries.any { it.name == style } }
                ?.let { setMenuConnectorStyle(it) }
            parseColor(connector.color)?.let { setMenuConnectorColor(it) }
            connector.width.fitIn(AppDefaults.MENU_CONNECTOR_WIDTH_MIN, AppDefaults.MENU_CONNECTOR_WIDTH_MAX)
                ?.let { setMenuConnectorWidth(it) }
        }

        config.pill?.let { pill ->
            parseColor(pill.color)?.let { setPillColor(it) }
            pill.height.fitIn(AppDefaults.PILL_HEIGHT_MIN, AppDefaults.PILL_HEIGHT_MAX)?.let { setPillHeight(it) }
            pill.thickness.fitIn(AppDefaults.PILL_THICKNESS_MIN, AppDefaults.PILL_THICKNESS_MAX)?.let { setPillThickness(it) }
            pill.touchWidth.fitIn(AppDefaults.PILL_TOUCH_WIDTH_MIN, AppDefaults.PILL_TOUCH_WIDTH_MAX)?.let { setPillTouchWidth(it) }
        }

        config.toast?.let { toast ->
            parseColor(toast.backgroundColor)?.let { setToastBgColor(it) }
            parseColor(toast.textColor)?.let { setToastFgColor(it) }
        }
    }

    fun createBackup(language: String): String {
        val state = _uiState.value
        return BackupConfig(
            format = BackupConfig.FORMAT,
            version = BackupConfig.VERSION,
            language = language,
            theme = currentThemeConfig(),
            shortcuts = prefs.selectedMenuItems.map {
                BackupConfig.Shortcut(it.action.name, it.packageName, it.appTitle, it.shortcutIntent, it.shortcutIcon)
            },
            gestures = BackupConfig.Gestures(
                enabled = state.isGestureEnabled,
                singleTap = state.singleTapAction,
                doubleTap = state.doubleTapAction,
                tripleTap = state.tripleTapAction,
                longPress = state.longPressAction,
                swipeUp = state.swipeUpAction,
                swipeDown = state.swipeDownAction
            ),
            haptics = BackupConfig.Haptics(
                enabled = state.isHapticFeedbackEnabled,
                intensity = state.hapticIntensity
            ),
            behavior = BackupConfig.Behavior(
                stickToEdge = state.stickToEdge,
                lockBallPosition = state.lockBallPosition,
                showOnLockScreen = state.showOnLockScreen,
                hideOnLandscape = state.hideOnLandscape,
                autoHideApps = state.autoHideApps.sorted()
            ),
            position = BackupConfig.Position(
                portrait = BackupConfig.Edge(prefs.portraitIsOnRight, prefs.portraitYFraction),
                landscape = BackupConfig.Edge(prefs.landscapeIsOnRight, prefs.landscapeYFraction)
            )
        ).toJson()
    }

    /**
     * Replaces the current settings with those in [config].
     *
     * @return How many app shortcuts were skipped because the app is not installed
     */
    fun restoreBackup(config: BackupConfig): Int {
        config.theme?.let { applyThemeConfig(it) }

        config.gestures?.let { gestures ->
            gestures.enabled?.let { setGestureEnabled(it) }
            gestures.singleTap.validGestureAction()?.let { setSingleTapAction(it) }
            gestures.doubleTap.validGestureAction()?.let { setDoubleTapAction(it) }
            gestures.tripleTap.validGestureAction()?.let { setTripleTapAction(it) }
            gestures.longPress.validGestureAction()?.let { setLongPressAction(it) }
            gestures.swipeUp.validGestureAction()?.let { setSwipeUpAction(it) }
            gestures.swipeDown.validGestureAction()?.let { setSwipeDownAction(it) }
        }

        config.haptics?.let { haptics ->
            haptics.enabled?.let { setHapticFeedbackEnabled(it) }
            haptics.intensity
                ?.takeIf { intensity -> HapticIntensity.entries.any { it.name == intensity } }
                ?.let { setHapticIntensity(it) }
        }

        config.behavior?.let { behavior ->
            behavior.stickToEdge?.let { setStickToEdge(it) }
            behavior.lockBallPosition?.let { setLockBallPosition(it) }
            behavior.showOnLockScreen?.let { setShowOnLockScreen(it) }
            behavior.hideOnLandscape?.let { setHideOnLandscape(it) }
            behavior.autoHideApps?.let { setAutoHideApps(it.filterNotNull().toSet()) }
        }

        config.position?.let { position ->
            position.portrait?.let { edge ->
                prefs.savePortraitPosition(
                    isOnRight = edge.onRight ?: prefs.portraitIsOnRight,
                    yFraction = edge.yFraction.fitIn(0f, 1f) ?: prefs.portraitYFraction
                )
            }
            position.landscape?.let { edge ->
                prefs.saveLandscapePosition(
                    isOnRight = edge.onRight ?: prefs.landscapeIsOnRight,
                    yFraction = edge.yFraction.fitIn(0f, 1f) ?: prefs.landscapeYFraction
                )
            }
        }

        return config.menuItems()?.let { restoreMenuItems(it) } ?: 0
    }

    private fun restoreMenuItems(items: List<QuickBallMenuItem>): Int {
        val app = getApplication<Application>()
        val available = items.distinctBy { it.key }.filter {
            when {
                it.shortcutIntent != null -> app.resolveShortcutIntent(it.shortcutIntent) != null
                it.packageName != null -> app.packageManager.getLaunchIntentForPackage(it.packageName) != null
                else -> true
            }
        }
        // The menu needs a minimum number of items, so fill the gaps with default ones
        val fillers = (prefs.getDefaultSelectedItems() - available.toSet())
            .take((AppDefaults.MENU_ITEMS_MIN - available.size).coerceAtLeast(0))

        updateMenuItems((available + fillers).take(AppDefaults.MENU_ITEMS_MAX))
        return items.size - available.size
    }

    fun setMenuStyle(style: String) {
        prefs.menuStyle = style
        _uiState.update { it.copy(menuStyle = style) }
    }

    fun setDialPeekEnabled(enabled: Boolean) {
        prefs.isDialPeekEnabled = enabled
        _uiState.update { it.copy(isDialPeekEnabled = enabled) }
    }

    fun setMenuConnectorStyle(style: String) {
        prefs.menuConnectorStyle = style
        _uiState.update { it.copy(menuConnectorStyle = style) }
    }

    fun setMenuConnectorWidth(width: Float) {
        // Snap to one decimal so slider float drift is not stored
        val snapped = (width * 10).roundToInt() / 10f
        prefs.menuConnectorWidth = snapped
        _uiState.update { it.copy(menuConnectorWidth = snapped) }
    }

    fun setMenuSize(size: Float) {
        prefs.menuSize = size
        _uiState.update { it.copy(menuSize = size) }
    }

    fun setMenuIconSize(size: Float) {
        prefs.menuIconSize = size
        _uiState.update { it.copy(menuIconSize = size) }
    }

    fun setMenuRadius(radius: Float) {
        prefs.menuRadius = radius
        _uiState.update { it.copy(menuRadius = radius) }
    }

    fun setToastBgColor(color: Int) {
        prefs.toastBgColor = color
        _uiState.update { it.copy(toastBgColor = color) }
    }

    fun setToastFgColor(color: Int) {
        prefs.toastFgColor = color
        _uiState.update { it.copy(toastFgColor = color) }
    }

    fun setPillColor(color: Int) {
        prefs.pillColor = color
        _uiState.update { it.copy(pillColor = color) }
    }

    fun setPillHeight(height: Float) {
        prefs.pillHeight = height
        _uiState.update { it.copy(pillHeight = height) }
    }

    fun setPillThickness(thickness: Float) {
        prefs.pillThickness = thickness
        _uiState.update { it.copy(pillThickness = thickness) }
    }

    fun setPillTouchWidth(width: Float) {
        prefs.pillTouchWidth = width
        _uiState.update { it.copy(pillTouchWidth = width) }
    }

    fun setGestureEnabled(enabled: Boolean) {
        prefs.isGestureEnabled = enabled
        _uiState.update { it.copy(isGestureEnabled = enabled) }
    }

    fun setSingleTapAction(action: String) {
        prefs.singleTapAction = action
        _uiState.update { it.copy(singleTapAction = action) }
    }

    fun setDoubleTapAction(action: String) {
        prefs.doubleTapAction = action
        _uiState.update { it.copy(doubleTapAction = action) }
    }

    fun setTripleTapAction(action: String) {
        prefs.tripleTapAction = action
        _uiState.update { it.copy(tripleTapAction = action) }
    }

    fun setLongPressAction(action: String) {
        prefs.longPressAction = action
        _uiState.update { it.copy(longPressAction = action) }
    }

    fun setSwipeUpAction(action: String) {
        prefs.swipeUpAction = action
        _uiState.update { it.copy(swipeUpAction = action) }
    }

    fun setSwipeDownAction(action: String) {
        prefs.swipeDownAction = action
        _uiState.update { it.copy(swipeDownAction = action) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        prefs.isHapticFeedbackEnabled = enabled
        _uiState.update { it.copy(isHapticFeedbackEnabled = enabled) }
    }

    fun setHapticIntensity(intensity: String) {
        prefs.hapticIntensity = intensity
        _uiState.update { it.copy(hapticIntensity = intensity) }
    }

    fun resetBallSize() {
        setBallSize(AppDefaults.BALL_SIZE)
    }

    fun resetBallColor() {
        setBallColor(AppDefaults.BALL_COLOR)
    }

    fun resetBallIconColor() {
        setBallIconColor(AppDefaults.BALL_ICON_COLOR)
    }

    fun resetMenuColor() {
        setMenuColor(AppDefaults.MENU_COLOR)
    }

    fun resetMenuIconColor() {
        setMenuIconColor(AppDefaults.MENU_ICON_COLOR)
    }

    fun resetBallBorderColor() {
        setBallBorderColor(AppDefaults.BALL_BORDER_COLOR)
    }

    fun resetBallBorderWidth() {
        setBallBorderWidth(AppDefaults.BALL_BORDER_WIDTH)
    }

    fun resetMenuBorderColor() {
        setMenuBorderColor(AppDefaults.MENU_BORDER_COLOR)
    }

    fun resetMenuBorderWidth() {
        setMenuBorderWidth(AppDefaults.MENU_BORDER_WIDTH)
    }

    fun resetMenuConnectorColor() {
        setMenuConnectorColor(AppDefaults.MENU_CONNECTOR_COLOR)
    }

    fun resetMenuStyle() {
        setMenuStyle(AppDefaults.MENU_STYLE)
    }

    fun resetMenuConnectorStyle() {
        setMenuConnectorStyle(AppDefaults.MENU_CONNECTOR_STYLE)
    }

    fun resetMenuConnectorWidth() {
        setMenuConnectorWidth(AppDefaults.MENU_CONNECTOR_WIDTH)
    }

    fun resetMenuSize() {
        setMenuSize(AppDefaults.MENU_SIZE)
    }

    fun resetMenuIconSize() {
        setMenuIconSize(AppDefaults.MENU_ICON_SIZE)
    }

    fun resetMenuRadius() {
        setMenuRadius(AppDefaults.MENU_RADIUS)
    }

    fun resetToastBgColor() {
        setToastBgColor(AppDefaults.TOAST_BG_COLOR)
    }

    fun resetToastFgColor() {
        setToastFgColor(AppDefaults.TOAST_FG_COLOR)
    }

    fun resetPillColor() {
        setPillColor(AppDefaults.PILL_COLOR)
    }

    fun resetPillHeight() {
        setPillHeight(AppDefaults.PILL_HEIGHT)
    }

    fun resetPillThickness() {
        setPillThickness(AppDefaults.PILL_THICKNESS)
    }

    fun resetPillTouchWidth() {
        setPillTouchWidth(AppDefaults.PILL_TOUCH_WIDTH)
    }

    fun selectMenuItem(index: Int, menuItem: QuickBallMenuItem) {
        val currentItems = _uiState.value.selectedMenuItems.toMutableList()
        if (currentItems.any { it.key == menuItem.key }) return
        when {
            index in currentItems.indices -> currentItems[index] = menuItem
            // Target index past the last item appends a new one
            index == currentItems.size && index < AppDefaults.MENU_ITEMS_MAX -> currentItems.add(menuItem)
            else -> return
        }
        prefs.selectedMenuItems = currentItems
        _uiState.update { it.copy(selectedMenuItems = currentItems) }
    }

    fun removeMenuItem(index: Int) {
        val currentItems = _uiState.value.selectedMenuItems.toMutableList()
        if (index !in currentItems.indices || currentItems.size <= AppDefaults.MENU_ITEMS_MIN) return

        currentItems.removeAt(index)
        prefs.selectedMenuItems = currentItems
        _uiState.update { it.copy(selectedMenuItems = currentItems) }
    }

    fun updateMenuItems(newItems: List<QuickBallMenuItem>) {
        prefs.selectedMenuItems = newItems
        _uiState.update { it.copy(selectedMenuItems = newItems) }
    }

    fun setAutoHideApps(apps: Set<String>) {
        prefs.autoHideApps = apps
        _uiState.update { it.copy(autoHideApps = apps) }
    }

    fun toggleAutoHideApp(packageName: String) {
        val currentSet = _uiState.value.autoHideApps.toMutableSet()
        if (currentSet.contains(packageName)) {
            currentSet.remove(packageName)
        } else {
            currentSet.add(packageName)
        }
        setAutoHideApps(currentSet)
    }
}

private fun String?.validGestureAction(): String? {
    return MenuAction.fromName(this)?.takeIf { it != MenuAction.LAUNCH_APP }?.name
}

private fun Float?.fitIn(min: Float, max: Float): Float? {
    return this?.takeIf { it.isFinite() }?.coerceIn(min, max)
}
