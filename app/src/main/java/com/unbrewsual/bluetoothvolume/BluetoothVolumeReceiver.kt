package com.unbrewsual.bluetoothvolume

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class BluetoothVolumeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        Log.d(TAG, "Received broadcast action: $action")

        val isA2dpConnection = action == BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED &&
                intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1) == BluetoothProfile.STATE_CONNECTED

        val isAclConnection = action == BluetoothDevice.ACTION_ACL_CONNECTED

        if (!isA2dpConnection && !isAclConnection) {
            return
        }

        val device: BluetoothDevice? = getBluetoothDeviceExtra(intent)
        if (device == null) {
            Log.w(TAG, "No BluetoothDevice extra found in intent action: $action")
            return
        }

        // Check runtime permission on API 31+
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "BLUETOOTH_CONNECT permission missing, cannot process connection event")
            return
        }

        val macAddress = try {
            device.address
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException getting device address", e)
            null
        }

        if (macAddress.isNullOrEmpty()) {
            return
        }

        val now = SystemClock.elapsedRealtime()
        val lastTime = lastConnectTimestamp[macAddress] ?: 0L
        if (now - lastTime < DEBOUNCE_MS) {
            Log.d(TAG, "Ignoring duplicate connection event for $macAddress within ${DEBOUNCE_MS}ms")
            return
        }

        lastConnectTimestamp[macAddress] = now

        val nowEpochMs = System.currentTimeMillis()
        val deviceName = getDeviceName(context, device)

        val settings = VolumeSettings(context)
        // Record connection timestamp regardless of enabled or hidden state
        settings.setDeviceLastConnectedAt(macAddress, nowEpochMs)
        Log.d(TAG, "Updated lastConnectedAt timestamp for $deviceName ($macAddress): $nowEpochMs")

        // Notify UI listener so device list resorts if app is open
        onVolumeAppliedListener?.invoke()

        if (settings.getDeviceHidden(macAddress)) {
            Log.d(TAG, "Device $macAddress connected, but device is hidden; ignoring volume automation")
            return
        }

        if (!settings.getDeviceEnabled(macAddress)) {
            Log.d(TAG, "Device $macAddress connected, but volume automation is disabled for it")
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                // Wait ~1,500ms so Android and Bluetooth hardware finish volume sync
                delay(DELAY_BEFORE_APPLY_MS)

                // Re-read settings in case state changed during delay
                val currentSettings = VolumeSettings(context)
                if (!currentSettings.getDeviceHidden(macAddress) && currentSettings.getDeviceEnabled(macAddress)) {
                    val percent = currentSettings.getDeviceVolumePercent(macAddress)

                    VolumeApplier.applyMediaVolume(
                        context = context,
                        deviceName = deviceName,
                        macAddress = macAddress,
                        percent = percent
                    )

                    currentSettings.saveLastAppliedEvent(
                        deviceName = deviceName,
                        macAddress = macAddress,
                        percent = percent
                    )

                    onVolumeAppliedListener?.invoke()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error applying volume during connection handling for $macAddress", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun getDeviceName(context: Context, device: BluetoothDevice): String {
        return try {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                device.name?.takeIf { it.isNotBlank() } ?: "Unknown device"
            } else {
                "Unknown device"
            }
        } catch (e: SecurityException) {
            "Unknown device"
        }
    }

    @Suppress("DEPRECATION")
    private fun getBluetoothDeviceExtra(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    companion object {
        const val TAG = VolumeApplier.TAG
        private const val DEBOUNCE_MS = 5000L
        private const val DELAY_BEFORE_APPLY_MS = 1500L

        private val lastConnectTimestamp = ConcurrentHashMap<String, Long>()

        var onVolumeAppliedListener: (() -> Unit)? = null
    }
}
