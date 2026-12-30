package com.unbrewsual.bluetoothvolume

import android.Manifest
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.unbrewsual.bluetoothvolume.ui.theme.BluetoothVolumeTheme

class MainActivity : ComponentActivity() {

    private lateinit var volumeSettings: VolumeSettings

    private var permissionGranted by mutableStateOf(false)
    private var bluetoothOn by mutableStateOf(false)
    private var adapterAvailable by mutableStateOf(false)
    private var pairedDevices by mutableStateOf<List<PairedDeviceInfo>>(emptyList())
    private var lastAppliedEvent by mutableStateOf<LastAppliedEvent?>(null)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        permissionGranted = isGranted
        refreshState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        volumeSettings = VolumeSettings(this)

        // Set up listener for automatic volume events from receiver
        BluetoothVolumeReceiver.onVolumeAppliedListener = {
            runOnUiThread {
                lastAppliedEvent = volumeSettings.getLastAppliedEvent()
                refreshState()
            }
        }

        setContent {
            BluetoothVolumeTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    BluetoothVolumeScreen(
                        permissionGranted = permissionGranted,
                        bluetoothOn = bluetoothOn,
                        adapterAvailable = adapterAvailable,
                        pairedDevices = pairedDevices,
                        lastAppliedEvent = lastAppliedEvent,
                        onRequestPermission = {
                            requestPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        },
                        onRefresh = {
                            refreshState()
                        },
                        onApplyNow = { device, percent ->
                            VolumeApplier.applyMediaVolume(
                                context = this@MainActivity,
                                deviceName = device.name,
                                macAddress = device.address,
                                percent = percent
                            )
                            volumeSettings.saveLastAppliedEvent(
                                deviceName = device.name,
                                macAddress = device.address,
                                percent = percent
                            )
                            refreshState()
                        },
                        onToggleDevice = { macAddress, enabled ->
                            volumeSettings.setDeviceEnabled(macAddress, enabled)
                        },
                        onSliderChange = { macAddress, percent ->
                            volumeSettings.setDeviceVolumePercent(macAddress, percent)
                        },
                        onHideDevice = { device ->
                            volumeSettings.setDeviceHidden(device.address, true)
                            val success = volumeSettings.getDeviceHidden(device.address) == true
                            Log.d(
                                VolumeApplier.TAG,
                                "Hide tapped: deviceName='${device.name}', macAddress='${device.address}', hidden=true, persistenceSucceeded=$success"
                            )
                            refreshState()
                        },
                        onUnhideDevice = { device ->
                            volumeSettings.setDeviceHidden(device.address, false)
                            val success = volumeSettings.getDeviceHidden(device.address) == false
                            Log.d(
                                VolumeApplier.TAG,
                                "Unhide tapped: deviceName='${device.name}', macAddress='${device.address}', hidden=false, persistenceSucceeded=$success"
                            )
                            refreshState()
                        },
                        getDeviceEnabled = { macAddress ->
                            volumeSettings.getDeviceEnabled(macAddress)
                        },
                        getDeviceVolumePercent = { macAddress ->
                            volumeSettings.getDeviceVolumePercent(macAddress)
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    override fun onDestroy() {
        super.onDestroy()
        BluetoothVolumeReceiver.onVolumeAppliedListener = null
    }

    private fun refreshState() {
        permissionGranted = BluetoothDeviceHelper.isPermissionGranted(this)
        val adapter = BluetoothDeviceHelper.getBluetoothAdapter(this)
        adapterAvailable = adapter != null
        bluetoothOn = adapter?.isEnabled == true
        lastAppliedEvent = volumeSettings.getLastAppliedEvent()

        if (permissionGranted && bluetoothOn) {
            pairedDevices = BluetoothDeviceHelper.getPairedDevices(this, volumeSettings)
        } else {
            pairedDevices = emptyList()
        }
    }
}
