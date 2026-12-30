package com.unbrewsual.bluetoothvolume

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DeviceSettings(
    val macAddress: String,
    val enabled: Boolean = false,
    val volumePercent: Int = 50,
    val hidden: Boolean = false,
    val lastConnectedAt: Long = 0L
)

data class LastAppliedEvent(
    val deviceName: String,
    val macAddress: String,
    val volumePercent: Int,
    val timestampFormatted: String
) {
    fun toStatusString(): String {
        return "$deviceName → $volumePercent% at $timestampFormatted"
    }
}

class VolumeSettings(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getDeviceEnabled(macAddress: String): Boolean {
        return prefs.getBoolean(KEY_ENABLED_PREFIX + macAddress, false)
    }

    fun setDeviceEnabled(macAddress: String, enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED_PREFIX + macAddress, enabled).apply()
    }

    fun getDeviceVolumePercent(macAddress: String): Int {
        return prefs.getInt(KEY_VOLUME_PREFIX + macAddress, 50)
    }

    fun setDeviceVolumePercent(macAddress: String, percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        prefs.edit().putInt(KEY_VOLUME_PREFIX + macAddress, clamped).apply()
    }

    fun getDeviceHidden(macAddress: String): Boolean {
        return prefs.getBoolean(KEY_HIDDEN_PREFIX + macAddress, false)
    }

    fun setDeviceHidden(macAddress: String, hidden: Boolean) {
        if (hidden) {
            prefs.edit()
                .putBoolean(KEY_HIDDEN_PREFIX + macAddress, true)
                .putBoolean(KEY_ENABLED_PREFIX + macAddress, false)
                .apply()
        } else {
            prefs.edit()
                .putBoolean(KEY_HIDDEN_PREFIX + macAddress, false)
                .putBoolean(KEY_ENABLED_PREFIX + macAddress, false)
                .apply()
        }
    }

    fun getDeviceLastConnectedAt(macAddress: String): Long {
        return prefs.getLong(KEY_LAST_CONNECTED_PREFIX + macAddress, 0L)
    }

    fun setDeviceLastConnectedAt(macAddress: String, timestamp: Long) {
        prefs.edit().putLong(KEY_LAST_CONNECTED_PREFIX + macAddress, timestamp).apply()
    }

    fun getDeviceSettings(macAddress: String): DeviceSettings {
        return DeviceSettings(
            macAddress = macAddress,
            enabled = getDeviceEnabled(macAddress),
            volumePercent = getDeviceVolumePercent(macAddress),
            hidden = getDeviceHidden(macAddress),
            lastConnectedAt = getDeviceLastConnectedAt(macAddress)
        )
    }

    fun saveLastAppliedEvent(deviceName: String, macAddress: String, percent: Int) {
        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
        val formattedTime = timeFormat.format(Date())
        prefs.edit()
            .putString(KEY_LAST_DEVICE_NAME, deviceName)
            .putString(KEY_LAST_MAC_ADDRESS, macAddress)
            .putInt(KEY_LAST_VOLUME_PERCENT, percent)
            .putString(KEY_LAST_TIMESTAMP, formattedTime)
            .apply()
    }

    fun getLastAppliedEvent(): LastAppliedEvent? {
        val name = prefs.getString(KEY_LAST_DEVICE_NAME, null) ?: return null
        val mac = prefs.getString(KEY_LAST_MAC_ADDRESS, "") ?: ""
        val percent = prefs.getInt(KEY_LAST_VOLUME_PERCENT, 50)
        val time = prefs.getString(KEY_LAST_TIMESTAMP, "") ?: ""
        return LastAppliedEvent(
            deviceName = name,
            macAddress = mac,
            volumePercent = percent,
            timestampFormatted = time
        )
    }

    companion object {
        private const val PREFS_NAME = "bluetooth_volume_prefs"
        private const val KEY_ENABLED_PREFIX = "enabled_"
        private const val KEY_VOLUME_PREFIX = "vol_"
        private const val KEY_HIDDEN_PREFIX = "hidden_"
        private const val KEY_LAST_CONNECTED_PREFIX = "last_connected_"

        private const val KEY_LAST_DEVICE_NAME = "last_device_name"
        private const val KEY_LAST_MAC_ADDRESS = "last_mac_address"
        private const val KEY_LAST_VOLUME_PERCENT = "last_volume_percent"
        private const val KEY_LAST_TIMESTAMP = "last_timestamp"
    }
}
