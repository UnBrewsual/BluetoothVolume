package com.unbrewsual.bluetoothvolume

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothVolumeScreen(
    permissionGranted: Boolean,
    bluetoothOn: Boolean,
    adapterAvailable: Boolean,
    pairedDevices: List<PairedDeviceInfo>,
    lastAppliedEvent: LastAppliedEvent?,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onApplyNow: (PairedDeviceInfo, Int) -> Unit,
    onToggleDevice: (String, Boolean) -> Unit,
    onSliderChange: (String, Int) -> Unit,
    onHideDevice: (PairedDeviceInfo) -> Unit,
    onUnhideDevice: (PairedDeviceInfo) -> Unit,
    getDeviceEnabled: (String) -> Boolean,
    getDeviceVolumePercent: (String) -> Int
) {
    var showHidden by remember { mutableStateOf(false) }

    val hiddenDevices = pairedDevices.filter { it.isHidden }
    val visibleDevices = pairedDevices.filter { !it.isHidden }
    val hiddenCount = hiddenDevices.size
    val isNormal = permissionGranted && bluetoothOn && adapterAvailable

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Bluetooth Volume",
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    Button(
                        onClick = onRefresh,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Refresh")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // Status Display: Small muted line if normal, or warning card if issue
            if (isNormal) {
                val lastEventText = lastAppliedEvent?.let {
                    "Last applied: ${it.deviceName} → ${it.volumePercent}% at ${it.timestampFormatted}"
                } ?: "Last applied: None"

                Text(
                    text = lastEventText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                WarningStatusCard(
                    permissionGranted = permissionGranted,
                    bluetoothOn = bluetoothOn,
                    adapterAvailable = adapterAvailable,
                    lastAppliedEvent = lastAppliedEvent
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Show hidden toggle (only when permission is granted and BT is on and there are paired devices)
            if (permissionGranted && bluetoothOn && pairedDevices.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Show hidden ($hiddenCount)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = showHidden,
                        onCheckedChange = { showHidden = it }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Main Content Area
            when {
                !adapterAvailable -> {
                    InfoMessageCard(
                        title = "Bluetooth Unsupported",
                        message = "This device does not have a Bluetooth adapter available."
                    )
                }
                !permissionGranted -> {
                    PermissionRequestCard(onRequestPermission = onRequestPermission)
                }
                !bluetoothOn -> {
                    InfoMessageCard(
                        title = "Bluetooth is Turned Off",
                        message = "Please turn on Bluetooth to detect and manage volume for paired devices.",
                        actionButton = {
                            Button(onClick = onRefresh) {
                                Text("Refresh")
                            }
                        }
                    )
                }
                pairedDevices.isEmpty() -> {
                    InfoMessageCard(
                        title = "No Paired Devices",
                        message = "No paired Bluetooth devices were found on this phone. Pair a Bluetooth audio device in system settings and tap Refresh."
                    )
                }
                !showHidden && visibleDevices.isEmpty() && hiddenCount > 0 -> {
                    InfoMessageCard(
                        title = "All Paired Devices Hidden",
                        message = "All paired devices are hidden."
                    )
                }
                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Visible Devices Section
                        items(
                            items = visibleDevices,
                            key = { it.address }
                        ) { device ->
                            PairedDeviceItem(
                                device = device,
                                initialEnabled = getDeviceEnabled(device.address),
                                initialVolumePercent = getDeviceVolumePercent(device.address),
                                onToggleDevice = { enabled ->
                                    onToggleDevice(device.address, enabled)
                                },
                                onSliderChange = { percent ->
                                    onSliderChange(device.address, percent)
                                },
                                onApplyNow = { percent ->
                                    onApplyNow(device, percent)
                                },
                                onHide = {
                                    onHideDevice(device)
                                }
                            )
                        }

                        // Hidden Devices Section (when showHidden is true)
                        if (showHidden && hiddenDevices.isNotEmpty()) {
                            item(key = "hidden_header") {
                                Text(
                                    text = "Hidden Devices",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                )
                            }

                            items(
                                items = hiddenDevices,
                                key = { "hidden_${it.address}" }
                            ) { device ->
                                HiddenDeviceItem(
                                    device = device,
                                    onUnhide = {
                                        onUnhideDevice(device)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WarningStatusCard(
    permissionGranted: Boolean,
    bluetoothOn: Boolean,
    adapterAvailable: Boolean,
    lastAppliedEvent: LastAppliedEvent?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            val warningText = when {
                !adapterAvailable -> "Bluetooth is unavailable on this device."
                !permissionGranted -> "Bluetooth permission is off. The app can't see your devices."
                !bluetoothOn -> "Bluetooth is off. Turn it on for volume automation to work."
                else -> ""
            }

            if (warningText.isNotEmpty()) {
                Text(
                    text = warningText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            val lastEventText = lastAppliedEvent?.let {
                "Last applied: ${it.deviceName} → ${it.volumePercent}% at ${it.timestampFormatted}"
            } ?: "Last applied: None"

            Text(
                text = lastEventText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
fun PermissionRequestCard(
    onRequestPermission: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Bluetooth Permission Required",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Bluetooth permission is required to list paired devices and detect audio device connections.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onRequestPermission) {
                Text("Grant Bluetooth Permission")
            }
        }
    }
}

@Composable
fun InfoMessageCard(
    title: String,
    message: String,
    actionButton: (@Composable () -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            if (actionButton != null) {
                Spacer(modifier = Modifier.height(12.dp))
                actionButton()
            }
        }
    }
}

@Composable
fun PairedDeviceItem(
    device: PairedDeviceInfo,
    initialEnabled: Boolean,
    initialVolumePercent: Int,
    onToggleDevice: (Boolean) -> Unit,
    onSliderChange: (Int) -> Unit,
    onApplyNow: (Int) -> Unit,
    onHide: () -> Unit
) {
    var enabled by remember(device.address, initialEnabled) { mutableStateOf(initialEnabled) }
    var sliderPercent by remember(device.address, initialVolumePercent) { mutableIntStateOf(initialVolumePercent) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Device Name & Connection Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = device.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                ConnectionBadge(isConnected = device.isConnected)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Enable Switch Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Enable volume automation",
                    style = MaterialTheme.typography.bodyMedium
                )
                Switch(
                    checked = enabled,
                    onCheckedChange = { newValue ->
                        enabled = newValue
                        onToggleDevice(newValue)
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Volume Slider & Percentage Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Volume",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.width(60.dp)
                )

                Slider(
                    value = sliderPercent.toFloat(),
                    onValueChange = { newFloatVal ->
                        val newInt = newFloatVal.toInt()
                        sliderPercent = newInt
                        onSliderChange(newInt)
                    },
                    valueRange = 0f..100f,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = "$sliderPercent%",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(48.dp),
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Action Buttons Row: Hide & Apply Now
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onHide
                ) {
                    Text("Hide")
                }

                Button(
                    onClick = { onApplyNow(sliderPercent) },
                    enabled = device.isConnected
                ) {
                    Text("Apply now")
                }
            }
        }
    }
}

@Composable
fun HiddenDeviceItem(
    device: PairedDeviceInfo,
    onUnhide: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = device.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                ConnectionBadge(isConnected = device.isConnected)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onUnhide
                ) {
                    Text("Unhide")
                }
            }
        }
    }
}

@Composable
fun ConnectionBadge(isConnected: Boolean) {
    val bgColor = if (isConnected) Color(0xFF4CAF50) else Color(0xFF9E9E9E)
    val label = if (isConnected) "Connected" else "Not connected"

    Surface(
        color = bgColor,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
