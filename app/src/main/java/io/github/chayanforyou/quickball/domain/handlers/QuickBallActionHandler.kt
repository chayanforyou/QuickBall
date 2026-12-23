package io.github.chayanforyou.quickball.domain.handlers

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.KeyguardManager
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Resources
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import android.view.WindowManager
import androidx.annotation.StringRes
import androidx.core.content.getSystemService
import androidx.core.os.bundleOf
import io.github.chayanforyou.quickball.R
import io.github.chayanforyou.quickball.domain.AppPreference
import io.github.chayanforyou.quickball.domain.models.MenuAction
import io.github.chayanforyou.quickball.domain.models.QuickBallMenuItem
import io.github.chayanforyou.quickball.shizuku.ShizukuShell
import io.github.chayanforyou.quickball.shizuku.ShizukuSwitch
import io.github.chayanforyou.quickball.utils.BrightnessUtils
import io.github.chayanforyou.quickball.utils.LanguageUtils
import io.github.chayanforyou.quickball.utils.PermissionUtils
import io.github.chayanforyou.quickball.utils.ToastUtil
import io.github.chayanforyou.quickball.utils.isNightMode
import io.github.chayanforyou.quickball.utils.performHapticFeedback
import io.github.chayanforyou.quickball.utils.resolveShortcutIntent

class QuickBallActionHandler(
    private val accessibilityService: AccessibilityService,
    private val performStash: (() -> Unit)? = null
) {

    companion object {
        private const val TAG = "QuickBallActionHandler"
        private const val BRIGHTNESS_STEP_PERCENT = 10

        // Not part of the public API, so each needs a public page to fall back to
        private const val ACTION_BATTERY_SAVER_SETTINGS = "android.settings.BATTERY_SAVER_SETTINGS"
        private const val ACTION_DARK_THEME_SETTINGS = "android.settings.DARK_THEME_SETTINGS"
        private const val ACTION_DATA_SAVER_SETTINGS = "android.settings.DATA_SAVER_SETTINGS"
        private const val ACTION_EXTRA_DIM_SETTINGS =
            "android.settings.REDUCE_BRIGHT_COLORS_SETTINGS"

        // An app may not read this setting, so the shell switches it and prints the new value
        private const val EXTRA_DIM_COMMAND =
            "key=reduce_bright_colors_activated; " +
                    $$"[ \"$(settings get secure $key)\" = 1 ] && value=0 || value=1; " +
                    $$"settings put secure $key $value && echo $value"

        private const val EXTRA_HIGHLIGHT_KEY = ":settings:fragment_args_key"
        private const val EXTRA_FRAGMENT_ARGS = ":settings:show_fragment_args"
    }

    private val context: Context = accessibilityService.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private var isTorchOn = false

    private val cameraManager by lazy { context.getSystemService<CameraManager>()!! }
    private val audioManager by lazy { context.getSystemService<AudioManager>()!! }
    private val wifiManager by lazy { context.getSystemService<WifiManager>()!! }

    private val torchCallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                isTorchOn = enabled
            }

            override fun onTorchModeUnavailable(cameraId: String) {
                isTorchOn = false
            }
        }
    } else null

    init {
        initTorch()
    }

    private fun initTorch() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && torchCallback != null) {
            try {
                cameraManager.registerTorchCallback(torchCallback, null)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to register torch callback", e)
            }
        }
    }

    fun cleanup() {
        handler.removeCallbacksAndMessages(null)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && torchCallback != null) {
            try {
                cameraManager.unregisterTorchCallback(torchCallback)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to unregister torch callback", e)
            }
        }
    }

    private inline fun runDelayed(
        delayMillis: Long = 200L,
        crossinline action: () -> Unit
    ) {
        handler.postDelayed({
            try {
                action()
            } catch (e: Exception) {
                Log.e(TAG, "Error running delayed action", e)
            }
        }, delayMillis)
    }

    private fun showToast(message: String, performHaptic: Boolean = false) {
        if (performHaptic) {
            runDelayed { context.performHapticFeedback() }
        }
        ToastUtil.show(accessibilityService, message)
    }

    private fun showLocalizedToast(@StringRes messageRes: Int) {
        showToast(
            LanguageUtils.getLocalizedContext(context).getString(messageRes),
            performHaptic = true
        )
    }

    // Gets the permission through Shizuku if it can, or sends the user to its settings page
    private fun withWriteSettings(action: () -> Unit) {
        if (PermissionUtils.canModifySystemSettings(context)) {
            action()
            return
        }
        withShizuku(
            action = {
                ShizukuShell.run("cmd appops set ${context.packageName} WRITE_SETTINGS allow") {
                    if (PermissionUtils.canModifySystemSettings(context)) action() else requestSystemSettingsPermission()
                }
            },
            regularWay = ::requestSystemSettingsPermission
        )
    }

    private fun requestSystemSettingsPermission() {
        try {
            PermissionUtils.openSystemSettingsPermission(context)
            showToast("Allow 'Modify system settings' permission", performHaptic = true)
        } catch (_: Exception) {
            showToast("Could not request system settings permission")
        }
    }

    fun onMenuAction(menuItem: QuickBallMenuItem) {
        when (menuItem.action) {
            MenuAction.VOLUME_UP -> changeVolume(AudioManager.ADJUST_RAISE)
            MenuAction.VOLUME_DOWN -> changeVolume(AudioManager.ADJUST_LOWER)
            MenuAction.BRIGHTNESS_UP -> withWriteSettings { changeBrightness(increase = true) }
            MenuAction.BRIGHTNESS_DOWN -> withWriteSettings { changeBrightness(increase = false) }
            MenuAction.LOCK_SCREEN -> performLockScreenAction()
            MenuAction.SCREENSHOT -> performScreenshotAction()
            MenuAction.WIFI_TOGGLE -> switchWithShizuku(ShizukuSwitch.WIFI, ::toggleWifi)
            MenuAction.BLUETOOTH_TOGGLE -> switchWithShizuku(ShizukuSwitch.BLUETOOTH, ::toggleBluetooth)
            MenuAction.MOBILE_DATA_TOGGLE -> switchWithShizuku(ShizukuSwitch.MOBILE_DATA, ::toggleMobileData)
            MenuAction.DND_TOGGLE -> toggleDndMode()
            MenuAction.VIBRATE_TOGGLE -> toggleVibrateMode()
            MenuAction.MEDIA_PLAY_PAUSE -> sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            MenuAction.MEDIA_NEXT -> sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT)
            MenuAction.MEDIA_PREVIOUS -> sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            MenuAction.VOLUME_BAR -> showVolume()
            MenuAction.VOLUME_PANEL -> openVolumePanel()
            MenuAction.TORCH_TOGGLE -> toggleTorch()
            MenuAction.AUTO_ROTATE_TOGGLE -> withWriteSettings { toggleAutoRotate() }
            MenuAction.AIRPLANE_MODE_TOGGLE -> toggleAirplaneMode()
            MenuAction.HOME -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            MenuAction.BACK -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            MenuAction.RECENT -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            MenuAction.NOTIFICATION -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            MenuAction.QUICK_SETTINGS -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            MenuAction.POWER_DIALOG -> openPowerDialog()
            MenuAction.LOCATION_TOGGLE -> toggleLocation()
            MenuAction.DARK_MODE_TOGGLE -> toggleDarkMode()
            MenuAction.BATTERY_SAVER_TOGGLE -> toggleBatterySaver()
            MenuAction.DATA_SAVER_TOGGLE -> toggleDataSaver()
            MenuAction.NFC_TOGGLE -> toggleNfc()
            MenuAction.EXTRA_DIM_TOGGLE -> toggleExtraDim()
            MenuAction.RESTART -> restartPhone()
            MenuAction.DEVELOPER_OPTIONS -> openDeveloperOptions()
            MenuAction.USB_DEBUGGING -> toggleUsbDebugging()
            MenuAction.LAUNCH_APP -> launchApp(menuItem)
            MenuAction.OPEN_MENU, MenuAction.NONE -> Unit
        }
    }

    private fun performGlobalAction(action: Int) {
        accessibilityService.performGlobalAction(action)
    }

    // -------------------- Volume Actions --------------------
    private fun changeVolume(direction: Int) {
        try {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_PLAY_SOUND
            )
            showVolumeToast()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to change volume", e)
        }
    }

    private fun showVolumeToast() {
        val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

        ToastUtil.showVolumeToast(
            context = accessibilityService,
            currentVolume = currentVolume,
            maxVolume = maxVolume,
            onVolumeChanged = { newVol ->
                try {
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVol, 0)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to set volume via slider", e)
                }
            }
        )
    }

    // -------------------- Media Controls --------------------
    private fun sendMediaKeyEvent(keyCode: Int) {
        val downEvent = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
        val upEvent = KeyEvent(KeyEvent.ACTION_UP, keyCode)
        audioManager.dispatchMediaKeyEvent(downEvent)
        audioManager.dispatchMediaKeyEvent(upEvent)
    }

    private fun openVolumePanel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            openSettings(Settings.Panel.ACTION_VOLUME)
        } else {
            openSettings(Settings.ACTION_SOUND_SETTINGS)
        }
    }

    private fun showVolume() {
        performStash?.invoke()
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_SAME,
            AudioManager.FLAG_SHOW_UI
        )
    }

    // -------------------- Brightness --------------------
    private fun changeBrightness(increase: Boolean) {
        val current = getCurrentBrightness()
        val currentPercent = (BrightnessUtils.linearToPercent(current) + 5) / 10 * 10
        val delta = if (increase) BRIGHTNESS_STEP_PERCENT else -BRIGHTNESS_STEP_PERCENT
        val newPercent = (currentPercent + delta).coerceIn(0, 100)

        if (setBrightness(BrightnessUtils.percentToLinear(newPercent))) {
            showBrightnessToast(newPercent)
        }
    }

    private fun getCurrentBrightness(): Int {
        return try {
            Settings.System.getInt(
                accessibilityService.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS
            )
        } catch (_: Settings.SettingNotFoundException) {
            BrightnessUtils.MAX_BRIGHTNESS / 2 // Default to middle brightness
        }
    }

    private fun setBrightness(brightness: Int): Boolean {
        return try {
            Settings.System.putInt(
                accessibilityService.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                brightness
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set brightness", e)
            false
        }
    }

    private fun showBrightnessToast(percent: Int) {
        ToastUtil.showBrightnessToast(
            context = accessibilityService,
            percent = percent,
            onBrightnessChanged = { brightness ->
                if (PermissionUtils.canModifySystemSettings(context)) {
                    setBrightness(brightness)
                } else {
                    requestSystemSettingsPermission()
                }
            }
        )
    }

    // -------------------- Do Not Disturb (DND) Mode --------------------
    private fun toggleDndMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            context.getSystemService<NotificationManager>()?.isNotificationPolicyAccessGranted != true
        ) {
            openSettings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            showToast("Grant Do Not Disturb access")
            return
        }

        toggleRingerMode("Do Not Disturb", AudioManager.RINGER_MODE_SILENT)
    }

    // -------------------- Vibration Mode --------------------
    private fun toggleVibrateMode() {
        toggleRingerMode("Vibration mode", AudioManager.RINGER_MODE_VIBRATE)
    }

    private fun toggleRingerMode(title: String, mode: Int) {
        val turnOn = audioManager.ringerMode != mode

        runDelayed {
            try {
                audioManager.ringerMode = if (turnOn) mode else AudioManager.RINGER_MODE_NORMAL
                showSwitchToast(title, turnOn)
            } catch (e: SecurityException) {
                Log.e(TAG, "Failed to toggle $title", e)
            }
        }
    }

    // -------------------- Torch --------------------
    private fun toggleTorch() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            showToast("Torch is not supported on this device.", performHaptic = true)
            return
        }

        try {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return

            val newState = !isTorchOn
            cameraManager.setTorchMode(cameraId, newState)
            showSwitchToast("Torch", newState)
        } catch (e: Exception) {
            Log.e(TAG, "Torch toggle failed", e)
        }
    }

    // -------------------- Shizuku --------------------
    private fun withShizuku(action: () -> Unit, regularWay: () -> Unit) {
        val isEnabled = AppPreference.getInstance(context).isShizukuEnabled
        if (isEnabled && ShizukuShell.state == ShizukuShell.State.READY) action() else regularWay()
    }

    private fun switchWithShizuku(switch: ShizukuSwitch, regularWay: () -> Unit) {
        withShizuku(action = { runSwitch(switch, regularWay) }, regularWay = regularWay)
    }

    // Takes the regular way if the command fails
    private fun runSwitch(switch: ShizukuSwitch, regularWay: () -> Unit) {
        val enable = !switch.isOn(context)
        runDelayed {
            ShizukuShell.run(switch.command(enable)) { output ->
                if (output != null) showSwitchToast(switch.title, enable) else regularWay()
            }
        }
    }

    private fun showSwitchToast(title: String, isOn: Boolean) {
        showToast("$title ${if (isOn) "ON" else "OFF"}")
    }

    private fun toggleUsbDebugging() {
        val openPage = { openDeveloperOptions(highlightKey = "enable_adb") }
        val switch = { runSwitch(ShizukuSwitch.USB_DEBUGGING, openPage) }

        // Nobody should be able to turn it on from the lock screen
        if (context.getSystemService<KeyguardManager>()?.isKeyguardLocked == true) {
            openPage()
            return
        }
        withShizuku(
            action = { if (ShizukuSwitch.USB_DEBUGGING.isOn(context)) confirmUsbDebuggingOff(switch) else switch() },
            regularWay = openPage
        )
    }

    // Shizuku itself may stop with it, and then cannot turn it on again
    private fun confirmUsbDebuggingOff(onConfirm: () -> Unit) {
        showConfirmDialog(
            titleRes = R.string.usb_debugging_off_title,
            messageRes = R.string.usb_debugging_off_message,
            confirmRes = R.string.turn_off,
            onConfirm = onConfirm
        )
    }

    // Only shown with Shizuku, which needs Android 10
    @SuppressLint("InlinedApi")
    private fun showConfirmDialog(
        @StringRes titleRes: Int,
        @StringRes messageRes: Int,
        @StringRes confirmRes: Int,
        onConfirm: () -> Unit
    ) {
        val localized = LanguageUtils.getLocalizedContext(context)
        val theme = if (accessibilityService.isNightMode) {
            android.R.style.Theme_DeviceDefault_Dialog_Alert
        } else {
            android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
        }
        AlertDialog.Builder(accessibilityService, theme)
            .setTitle(localized.getString(titleRes))
            .setMessage(localized.getString(messageRes))
            .setPositiveButton(localized.getString(confirmRes)) { _, _ -> onConfirm() }
            .setNegativeButton(localized.getString(R.string.cancel), null)
            .create()
            .apply { window?.setType(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY) }
            .show()
    }

    // -------------------- Connectivity --------------------
    private fun toggleWifi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            openSettings(Settings.Panel.ACTION_WIFI)
            return
        }
        runDelayed {
            @Suppress("DEPRECATION")
            wifiManager.isWifiEnabled = !wifiManager.isWifiEnabled
        }
    }

    private fun toggleBluetooth() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            openSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
            return
        }
        runDelayed {
            @Suppress("DEPRECATION", "MissingPermission")
            BluetoothAdapter.getDefaultAdapter()?.let { adapter ->
                if (adapter.isEnabled) adapter.disable() else adapter.enable()
            }
        }
    }

    private fun toggleMobileData() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            openSettings(Settings.ACTION_DATA_ROAMING_SETTINGS)
        } else {
            showToast("Mobile data toggle not supported on this device", performHaptic = true)
        }
    }

    // -------------------- Screenshot --------------------
    private fun performScreenshotAction() {
        performStash?.invoke()
        runDelayed {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            } else {
                showToast("Screenshot is not supported on this device.", performHaptic = true)
            }
        }
    }

    // -------------------- Lock Screen --------------------
    private fun performLockScreenAction() {
        runDelayed {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            } else {
                showToast("Lock screen not supported on this device.", performHaptic = true)
            }
        }
    }

    // -------------------- Auto Rotate --------------------
    private fun toggleAutoRotate() {
        val current = Settings.System.getInt(
            accessibilityService.contentResolver,
            Settings.System.ACCELEROMETER_ROTATION, 0
        )
        val newValue = if (current == 1) 0 else 1
        Settings.System.putInt(
            accessibilityService.contentResolver,
            Settings.System.ACCELEROMETER_ROTATION,
            newValue
        )
        showSwitchToast("Auto-rotate", newValue == 1)
    }

    // -------------------- Developer Options --------------------
    private fun openDeveloperOptions(highlightKey: String? = null) {
        // While they are off, the page closes itself without a word
        if (Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
                0
            ) == 0
        ) {
            showLocalizedToast(R.string.developer_options_disabled)
            return
        }
        runDelayed {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    // Not part of the public API: Settings scrolls to this row, or ignores it
                    highlightKey?.let {
                        putExtra(EXTRA_HIGHLIGHT_KEY, it)
                        putExtra(EXTRA_FRAGMENT_ARGS, bundleOf(EXTRA_HIGHLIGHT_KEY to it))
                    }
                }
            )
        }
    }

    // -------------------- Phone Switches --------------------
    // Opens the first page that this phone has
    private fun openSettings(vararg actions: String) {
        runDelayed {
            actions.any { action ->
                try {
                    context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    true
                } catch (_: Exception) {
                    false
                }
            }
        }
    }

    private fun toggleAirplaneMode() {
        switchWithShizuku(ShizukuSwitch.AIRPLANE_MODE) {
            openSettings(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
        }
    }

    private fun toggleLocation() {
        switchWithShizuku(ShizukuSwitch.LOCATION) { openSettings(Settings.ACTION_LOCATION_SOURCE_SETTINGS) }
    }

    private fun toggleDarkMode() {
        switchWithShizuku(ShizukuSwitch.DARK_MODE) {
            openSettings(ACTION_DARK_THEME_SETTINGS, Settings.ACTION_DISPLAY_SETTINGS)
        }
    }

    private fun toggleBatterySaver() {
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val plugType = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        if (plugType != 0) {
            // The system ignores it then
            showLocalizedToast(R.string.battery_saver_charging)
            return
        }
        switchWithShizuku(ShizukuSwitch.BATTERY_SAVER) {
            openSettings(ACTION_BATTERY_SAVER_SETTINGS, Settings.ACTION_SETTINGS)
        }
    }

    private fun toggleDataSaver() {
        switchWithShizuku(ShizukuSwitch.DATA_SAVER) {
            openSettings(ACTION_DATA_SAVER_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
        }
    }

    private fun toggleNfc() {
        if (NfcAdapter.getDefaultAdapter(context) == null) {
            showLocalizedToast(R.string.not_supported_on_device)
            return
        }
        switchWithShizuku(ShizukuSwitch.NFC) { openSettings(Settings.ACTION_NFC_SETTINGS) }
    }

    private fun toggleExtraDim() {
        if (!isExtraDimSupported()) {
            showLocalizedToast(R.string.not_supported_on_device)
            return
        }
        val openPage =
            { openSettings(ACTION_EXTRA_DIM_SETTINGS, Settings.ACTION_ACCESSIBILITY_SETTINGS) }
        withShizuku(
            action = {
                ShizukuShell.run(EXTRA_DIM_COMMAND) { output ->
                    if (output != null) showSwitchToast(
                        "Extra dim",
                        output.trim() == "1"
                    ) else openPage()
                }
            },
            regularWay = openPage
        )
    }

    @SuppressLint("DiscouragedApi")
    private fun isExtraDimSupported(): Boolean {
        val resources = Resources.getSystem()
        val id = resources.getIdentifier("config_reduceBrightColorsAvailable", "bool", "android")
        return id != 0 && resources.getBoolean(id)
    }

    // -------------------- Restart --------------------
    private fun openPowerDialog() {
        performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
    }

    private fun restartPhone() {
        withShizuku(
            action = {
                showConfirmDialog(
                    titleRes = R.string.restart_title,
                    messageRes = R.string.restart_message,
                    confirmRes = R.string.menu_restart,
                    onConfirm = {
                        ShizukuShell.run("svc power reboot") { output ->
                            if (output == null) openPowerDialog()
                        }
                    }
                )
            },
            regularWay = ::openPowerDialog
        )
    }

    // -------------------- App Launch --------------------
    private fun launchApp(menuItem: QuickBallMenuItem) {
        val intent = when {
            menuItem.shortcutIntent != null -> context.resolveShortcutIntent(menuItem.shortcutIntent)
            menuItem.packageName != null -> context.packageManager.getLaunchIntentForPackage(
                menuItem.packageName
            )

            else -> null
        }
        if (intent == null) {
            showToast("App not found or cannot be launched")
            return
        }

        performStash?.invoke()
        runDelayed {
            try {
                accessibilityService.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to launch app: ${menuItem.packageName}", e)
                showToast("App not found or cannot be launched")
            }
        }
    }
}
