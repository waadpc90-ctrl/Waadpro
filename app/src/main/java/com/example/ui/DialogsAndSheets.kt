package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.hardware.BleConnectionStatus
import com.example.hardware.DiscoveredBleDevice
import com.example.hardware.LaserHardwareState
import com.example.ui.components.SegmentedToggleRow
import com.example.ui.theme.DigitalTechnicalStyle
import com.example.ui.theme.LocalWadeColors
import java.util.Locale

@Composable
fun NewProjectDialog(
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_project_title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text(stringResource(R.string.new_project_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_project_name_input")
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name.trim())
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("new_project_save_button")
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
fun SettingsDialog(
    settings: AppSettings,
    userEmail: String?,
    onCurrencyChange: (String) -> Unit,
    onWasteChange: (Int) -> Unit,
    onExportJsonClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    onExportApkClick: () -> Unit = {},
    onSignOutClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val wade = LocalWadeColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (!userEmail.isNullOrBlank()) {
                    Text(
                        text = "الحساب المتصل: $userEmail",
                        style = MaterialTheme.typography.labelSmall,
                        color = wade.cyberBlue
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("العملة الافتراضية", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                    SegmentedToggleRow(
                        options = listOf("دينار (IQD)", "دولار ($)"),
                        selectedIndex = if (settings.currency == "USD") 1 else 0,
                        onSelect = { onCurrencyChange(if (it == 1) "USD" else "IQD") }
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("نسبة التلف (Waste)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                        Text("${settings.wastePercent}%", style = DigitalTechnicalStyle, color = wade.cyberBlue)
                    }
                    Slider(
                        value = settings.wastePercent.toFloat(),
                        onValueChange = { onWasteChange(it.toInt()) },
                        valueRange = 0f..20f,
                        steps = 19,
                        colors = SliderDefaults.colors(
                            thumbColor = wade.cyberBlue,
                            activeTrackColor = wade.cyberBlue
                        ),
                        modifier = Modifier.testTag("settings_waste_slider")
                    )
                }

                HorizontalDivider(color = wade.glassBorder)

                Button(
                    onClick = onExportApkClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = wade.dataYellow, contentColor = Color(0xFF0B111E)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_export_apk")
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("استخراج وحفظ ملف WadePro.apk")
                }

                OutlinedButton(
                    onClick = onExportJsonClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_export_json")
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("نسخ احتياطي للمشاريع (JSON)")
                }

                OutlinedButton(
                    onClick = onImportJsonClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_import_json")
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("استرجاع البيانات من ملف")
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSignOutClick()
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, wade.errorRed.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = wade.errorRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_sign_out")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_sign_out))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        }
    )
}

@Composable
fun BleLaserDialog(
    laserState: LaserHardwareState,
    hasBlePermissions: Boolean,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnectDevice: (DiscoveredBleDevice) -> Unit,
    onDisconnect: () -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onSetSimulatedReading: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    val wade = LocalWadeColors.current
    val blePerms = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            onStartScan()
        }
    }

    AlertDialog(
        onDismissRequest = {
            onStopScan()
            onDismiss()
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Bluetooth, contentDescription = null, tint = wade.cyberBlue)
                Spacer(Modifier.width(8.dp))
                Text("جهاز الليزر (BLE)")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Status Pill
                val statusLabel = when (laserState.status) {
                    BleConnectionStatus.CONNECTED -> "متصل بـ ${laserState.connectedDeviceName ?: "جهاز ليزر"}"
                    BleConnectionStatus.SCANNING -> "جارٍ البحث عن أجهزة BLE..."
                    BleConnectionStatus.CONNECTING -> "جارٍ الاتصال..."
                    BleConnectionStatus.SIMULATED -> "وضع محاكاة الليزر (تجريبي)"
                    BleConnectionStatus.DISCONNECTED -> "غير متصل"
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, wade.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(statusLabel, style = MaterialTheme.typography.labelMedium, color = wade.cyberBlue)
                        laserState.statusMessage?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }

                // Real BLE Scan / Disconnect Button
                if (laserState.status == BleConnectionStatus.CONNECTED) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ble_disconnect_button")
                    ) { Text("قطع الاتصال بالجهاز") }
                } else {
                    Button(
                        onClick = {
                            if (hasBlePermissions) {
                                if (laserState.status == BleConnectionStatus.SCANNING) onStopScan() else onStartScan()
                            } else {
                                permLauncher.launch(blePerms)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = wade.cyberBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ble_scan_button")
                    ) {
                        Icon(Icons.Default.BluetoothSearching, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (laserState.status == BleConnectionStatus.SCANNING) "إيقاف البحث" else "البحث عن جهاز ليزر حقيقي")
                    }
                }

                if (laserState.discoveredDevices.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 150.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(laserState.discoveredDevices, key = { it.address }) { dev ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onConnectDevice(dev) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dev.name, style = MaterialTheme.typography.bodySmall)
                                        Text(dev.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                    }
                                    Text("${dev.rssi} dBm", style = MaterialTheme.typography.labelSmall, color = wade.neonCyan)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = wade.glassBorder)

                // Optional Simulation Mode Toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = wade.simOrange.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, wade.simOrange.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Science, contentDescription = null, tint = wade.simOrange, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("وضع محاكي الليزر للتجربة", style = MaterialTheme.typography.labelLarge, color = wade.simOrange)
                                    Text("لتجربة أزرار الالتقاط بدون جهاز فعلي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                            Switch(
                                checked = laserState.simulationEnabled,
                                onCheckedChange = onToggleSimulation,
                                modifier = Modifier.testTag("ble_sim_toggle")
                            )
                        }

                        if (laserState.simulationEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("قراءة المحاكي:", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    "${String.format(Locale.US, "%.3f", laserState.laserReadingMeters)} m",
                                    style = DigitalTechnicalStyle,
                                    color = wade.simOrange
                                )
                            }
                            Slider(
                                value = laserState.laserReadingMeters.toFloat().coerceIn(0f, 20f),
                                onValueChange = { onSetSimulatedReading(it.toDouble()) },
                                valueRange = 0.2f..20f,
                                colors = SliderDefaults.colors(
                                    thumbColor = wade.simOrange,
                                    activeTrackColor = wade.simOrange
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onStopScan()
                    onDismiss()
                }
            ) { Text(stringResource(R.string.action_close)) }
        }
    )
}
