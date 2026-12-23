package io.github.chayanforyou.quickball.shizuku

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.PowerManager
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.core.content.getSystemService
import androidx.core.location.LocationManagerCompat
import androidx.core.net.ConnectivityManagerCompat
import io.github.chayanforyou.quickball.utils.isNightMode

@SuppressLint("NewApi", "MissingPermission")
enum class ShizukuSwitch(
    val title: String,
    private val onCommand: String,
    private val offCommand: String,
    val isOn: (Context) -> Boolean
) {
    WIFI(
        title = "Wi-Fi",
        onCommand = "svc wifi enable",
        offCommand = "svc wifi disable",
        isOn = { it.applicationContext.getSystemService<WifiManager>()?.isWifiEnabled == true }
    ),
    BLUETOOTH(
        title = "Bluetooth",
        onCommand = "svc bluetooth enable",
        offCommand = "svc bluetooth disable",
        isOn = { it.getSystemService<BluetoothManager>()?.adapter?.isEnabled == true }
    ),
    MOBILE_DATA(
        title = "Mobile data",
        onCommand = "svc data enable",
        offCommand = "svc data disable",
        isOn = { it.getSystemService<TelephonyManager>()?.isDataEnabled == true }
    ),
    AIRPLANE_MODE(
        title = "Airplane mode",
        onCommand = "cmd connectivity airplane-mode enable",
        offCommand = "cmd connectivity airplane-mode disable",
        isOn = { it.isGlobalSettingOn(Settings.Global.AIRPLANE_MODE_ON) }
    ),
    USB_DEBUGGING(
        title = "USB debugging",
        onCommand = "settings put global adb_enabled 1",
        offCommand = "settings put global adb_enabled 0",
        isOn = { it.isGlobalSettingOn(Settings.Global.ADB_ENABLED) }
    ),
    LOCATION(
        title = "Location",
        onCommand = "cmd location set-location-enabled true",
        offCommand = "cmd location set-location-enabled false",
        isOn = { it.getSystemService<LocationManager>()?.let(LocationManagerCompat::isLocationEnabled) == true }
    ),
    DARK_MODE(
        title = "Dark mode",
        onCommand = "cmd uimode night yes",
        offCommand = "cmd uimode night no",
        isOn = { it.isNightMode }
    ),
    BATTERY_SAVER(
        title = "Battery saver",
        onCommand = "cmd power set-mode 1",
        offCommand = "cmd power set-mode 0",
        isOn = { it.getSystemService<PowerManager>()?.isPowerSaveMode == true }
    ),
    DATA_SAVER(
        title = "Data saver",
        onCommand = "cmd netpolicy set restrict-background true",
        offCommand = "cmd netpolicy set restrict-background false",
        isOn = { context ->
            val manager = context.getSystemService<ConnectivityManager>()
            manager != null && ConnectivityManagerCompat.getRestrictBackgroundStatus(manager) !=
                    ConnectivityManagerCompat.RESTRICT_BACKGROUND_STATUS_DISABLED
        }
    ),
    NFC(
        title = "NFC",
        onCommand = "svc nfc enable",
        offCommand = "svc nfc disable",
        isOn = { NfcAdapter.getDefaultAdapter(it)?.isEnabled == true }
    );

    fun command(enable: Boolean) = if (enable) onCommand else offCommand
}

private fun Context.isGlobalSettingOn(name: String) = Settings.Global.getInt(contentResolver, name, 0) == 1
