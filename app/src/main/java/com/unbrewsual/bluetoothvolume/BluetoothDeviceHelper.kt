package com.unbrewsual.bluetoothvolume

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat

data class PairedDeviceInfo(
    val name: String,
    val address: String,
    val isConnected: Boolean,
    val isHidden: Boolean = false,
    val lastConnectedAt: Long = 0L
)

object BluetoothDeviceHelper {

    val pairedDeviceComparator = Comparator<PairedDeviceInfo> { a, b ->
        // Tier 1: Currently connected devices first
        if (a.isConnected != b.isConnected) {
            return@Comparator if (a.isConnected) -1 else 1
        }

        // Tier 2 & 3: Devices with recorded connection time (> 0) before devices with no recorded connection (= 0),
        // ordered from newest to oldest (descending)
        if (a.lastConnectedAt > 0 && b.lastConnectedAt == 0L) {
            return@Comparator -1
        }
        if (a.lastConnectedAt == 0L && b.lastConnectedAt > 0) {
            return@Comparator 1
        }
        if (a.lastConnectedAt > 0 && b.lastConnectedAt > 0 && a.lastConnectedAt != b.lastConnectedAt) {
            return@Comparator b.lastConnectedAt.compareTo(a.lastConnectedAt)
        }

        // Tier 4: Alphabetical device name tie-breaker (case-insensitive)
        a.name.compareTo(b.name, ignoreCase = true)
    }

    fun getBluetoothAdapter(context: Context): BluetoothAdapter? {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return bluetoothManager?.adapter ?: BluetoothAdapter.getDefaultAdapter()
    }

    fun isPermissionGranted(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(context: Context, volumeSettings: VolumeSettings? = null): List<PairedDeviceInfo> {
        val adapter = getBluetoothAdapter(context) ?: return emptyList()
        if (!isPermissionGranted(context)) return emptyList()
        if (!adapter.isEnabled) return emptyList()

        val bondedDevices: Set<BluetoothDevice> = try {
            adapter.bondedDevices ?: emptySet()
        } catch (e: SecurityException) {
            Log.e(VolumeApplier.TAG, "SecurityException fetching bonded devices", e)
            emptySet()
        }

        val settings = volumeSettings ?: VolumeSettings(context)

        return bondedDevices.map { device ->
            val name = try {
                device.name?.takeIf { it.isNotBlank() } ?: "Unknown device"
            } catch (e: SecurityException) {
                "Unknown device"
            }

            val address = try {
                device.address ?: ""
            } catch (e: SecurityException) {
                ""
            }

            val connected = isDeviceConnected(device)
            val hidden = settings.getDeviceHidden(address)
            val lastConnected = settings.getDeviceLastConnectedAt(address)

            PairedDeviceInfo(
                name = name,
                address = address,
                isConnected = connected,
                isHidden = hidden,
                lastConnectedAt = lastConnected
            )
        }.filter { it.address.isNotBlank() }
         .sortedWith(pairedDeviceComparator)
    }

    @SuppressLint("MissingPermission")
    private fun isDeviceConnected(device: BluetoothDevice): Boolean {
        return try {
            val method = device.javaClass.getMethod("isConnected")
            (method.invoke(device) as? Boolean) ?: false
        } catch (e: Exception) {
            false
        }
    }
}
