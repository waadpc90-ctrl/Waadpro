package com.example.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.random.Random

data class DiscoveredBleDevice(
    val name: String,
    val address: String,
    val rssi: Int,
    val device: BluetoothDevice
)

enum class BleConnectionStatus {
    DISCONNECTED, SCANNING, CONNECTING, CONNECTED, SIMULATED
}

data class LaserHardwareState(
    val status: BleConnectionStatus = BleConnectionStatus.DISCONNECTED,
    val laserReadingMeters: Double = 0.0,
    val connectedDeviceName: String? = null,
    val simulationEnabled: Boolean = false,
    val discoveredDevices: List<DiscoveredBleDevice> = emptyList(),
    val statusMessage: String? = null
)

class BleLaserManager(private val context: Context) {
    private val appContext = context.applicationContext
    private val bluetoothManager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _state = MutableStateFlow(LaserHardwareState())
    val state: StateFlow<LaserHardwareState> = _state.asStateFlow()

    private var activeGatt: BluetoothGatt? = null
    private var scanCallback: ScanCallback? = null

    private val cccdUuid = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    fun hasBlePermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun startScan() {
        if (!hasBlePermissions()) {
            _state.update { it.copy(statusMessage = "يرجى منح صلاحيات البلوتوث أولاً") }
            return
        }
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _state.update { it.copy(statusMessage = "البلوتوث غير مفعل على هذا الجهاز") }
            return
        }
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _state.update { it.copy(statusMessage = "ماسح BLE غير متوفر") }
            return
        }

        stopScan()
        _state.update {
            it.copy(
                status = if (it.simulationEnabled) BleConnectionStatus.SIMULATED else BleConnectionStatus.SCANNING,
                discoveredDevices = emptyList(),
                statusMessage = "جارٍ البحث عن أجهزة قياس الليزر القريبة..."
            )
        }

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val dev = result.device ?: return
                val devName = try {
                    dev.name ?: result.scanRecord?.deviceName ?: "جهاز BLE (${dev.address.takeLast(5)})"
                } catch (_: SecurityException) {
                    "جهاز BLE"
                }
                val item = DiscoveredBleDevice(
                    name = devName,
                    address = dev.address,
                    rssi = result.rssi,
                    device = dev
                )
                _state.update { current ->
                    val existing = current.discoveredDevices.filterNot { it.address == item.address }
                    current.copy(discoveredDevices = (existing + item).sortedByDescending { it.rssi })
                }
            }

            override fun onScanFailed(errorCode: Int) {
                _state.update {
                    it.copy(
                        status = if (it.simulationEnabled) BleConnectionStatus.SIMULATED else BleConnectionStatus.DISCONNECTED,
                        statusMessage = "تعذر بدء المسح (رمز $errorCode)"
                    )
                }
            }
        }
        scanCallback = callback
        try {
            scanner.startScan(callback)
        } catch (e: SecurityException) {
            Log.w("BleLaser", "BLE scan permission error", e)
            _state.update { it.copy(statusMessage = "صلاحية البحث عن البلوتوث مطلوبة") }
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        val cb = scanCallback ?: return
        scanCallback = null
        try {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(cb)
        } catch (_: Exception) {
        }
        _state.update {
            if (it.status == BleConnectionStatus.SCANNING) {
                it.copy(status = if (it.simulationEnabled) BleConnectionStatus.SIMULATED else BleConnectionStatus.DISCONNECTED)
            } else it
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(target: DiscoveredBleDevice) {
        if (!hasBlePermissions()) {
            _state.update { it.copy(statusMessage = "صلاحية الاتصال بالبلوتوث غير ممنوحة") }
            return
        }
        stopScan()
        disconnectBle()
        _state.update {
            it.copy(
                simulationEnabled = false,
                status = BleConnectionStatus.CONNECTING,
                connectedDeviceName = target.name,
                statusMessage = "جارٍ الاتصال بـ ${target.name}..."
            )
        }

        try {
            val descriptorQueue = ArrayDeque<BluetoothGattDescriptor>()

            fun writeNextDescriptor(gatt: BluetoothGatt) {
                val desc = descriptorQueue.removeFirstOrNull() ?: return
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gatt.writeDescriptor(desc, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    } else {
                        @Suppress("DEPRECATION")
                        desc.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        @Suppress("DEPRECATION")
                        gatt.writeDescriptor(desc)
                    }
                } catch (e: SecurityException) {
                    Log.w("BleLaser", "Descriptor write failed", e)
                }
            }

            activeGatt = target.device.connectGatt(appContext, false, object : BluetoothGattCallback() {
                override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                    if (newState == BluetoothProfile.STATE_CONNECTED) {
                        _state.update {
                            it.copy(
                                status = BleConnectionStatus.CONNECTED,
                                statusMessage = "متصل بـ ${target.name}"
                            )
                        }
                        try {
                            gatt.discoverServices()
                        } catch (_: SecurityException) {
                        }
                    } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                        descriptorQueue.clear()
                        try {
                            gatt.close()
                        } catch (_: Exception) {
                        }
                        if (activeGatt === gatt) {
                            activeGatt = null
                        }
                        _state.update {
                            it.copy(
                                status = if (it.simulationEnabled) BleConnectionStatus.SIMULATED else BleConnectionStatus.DISCONNECTED,
                                connectedDeviceName = null,
                                statusMessage = "تم قطع الاتصال بالجهاز"
                            )
                        }
                    }
                }

                override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                    if (status != BluetoothGatt.GATT_SUCCESS) return
                    descriptorQueue.clear()
                    // Queue all notifiable characteristics sequentially (Android BLE drops concurrent descriptor writes)
                    for (service in gatt.services) {
                        for (ch in service.characteristics) {
                            val props = ch.properties
                            val supportsNotify = (props and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0 ||
                                (props and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0
                            if (supportsNotify) {
                                try {
                                    gatt.setCharacteristicNotification(ch, true)
                                    ch.getDescriptor(cccdUuid)?.let { descriptorQueue.addLast(it) }
                                } catch (e: SecurityException) {
                                    Log.w("BleLaser", "Notify setup failed", e)
                                }
                            }
                        }
                    }
                    writeNextDescriptor(gatt)
                }

                override fun onDescriptorWrite(
                    gatt: BluetoothGatt,
                    descriptor: BluetoothGattDescriptor,
                    status: Int
                ) {
                    writeNextDescriptor(gatt)
                }

                override fun onCharacteristicChanged(
                    gatt: BluetoothGatt,
                    characteristic: BluetoothGattCharacteristic,
                    value: ByteArray
                ) {
                    parseLaserBytes(value)?.let { meters ->
                        _state.update { it.copy(laserReadingMeters = meters) }
                    }
                }

                @Suppress("DEPRECATION")
                override fun onCharacteristicChanged(
                    gatt: BluetoothGatt,
                    characteristic: BluetoothGattCharacteristic
                ) {
                    val value = characteristic.value ?: return
                    parseLaserBytes(value)?.let { meters ->
                        _state.update { it.copy(laserReadingMeters = meters) }
                    }
                }
            })
        } catch (e: SecurityException) {
            _state.update {
                it.copy(
                    status = BleConnectionStatus.DISCONNECTED,
                    statusMessage = "تعذر الاتصال: صلاحية البلوتوث غير متوفرة"
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnectBle() {
        try {
            activeGatt?.disconnect()
            activeGatt?.close()
        } catch (_: Exception) {
        }
        activeGatt = null
        _state.update {
            it.copy(
                status = if (it.simulationEnabled) BleConnectionStatus.SIMULATED else BleConnectionStatus.DISCONNECTED,
                connectedDeviceName = null
            )
        }
    }

    fun setSimulationMode(enabled: Boolean) {
        if (enabled) {
            stopScan()
            disconnectBle()
            _state.update {
                it.copy(
                    simulationEnabled = true,
                    status = BleConnectionStatus.SIMULATED,
                    laserReadingMeters = if (it.laserReadingMeters <= 0.0) 3.450 else it.laserReadingMeters,
                    statusMessage = "وضع محاكاة الليزر مفعل للتجربة"
                )
            }
        } else {
            _state.update {
                it.copy(
                    simulationEnabled = false,
                    status = BleConnectionStatus.DISCONNECTED,
                    statusMessage = "تم إيقاف وضع المحاكاة"
                )
            }
        }
    }

    fun setSimulatedReading(meters: Double) {
        val clamped = meters.coerceIn(0.0, 100.0)
        _state.update { it.copy(laserReadingMeters = clamped) }
    }

    /**
     * Returns current laser reading. If simulation mode is active and current reading is 0,
     * generates a realistic site measurement (2.00m - 6.50m).
     */
    fun captureMeasurement(): Double? {
        val current = _state.value
        return when {
            current.status == BleConnectionStatus.CONNECTED && current.laserReadingMeters > 0.0 ->
                current.laserReadingMeters
            current.simulationEnabled -> {
                val simulated = (Random.nextDouble(1.80, 6.40) * 1000).toInt() / 1000.0
                _state.update { it.copy(laserReadingMeters = simulated) }
                simulated
            }
            current.laserReadingMeters > 0.0 -> current.laserReadingMeters
            else -> null
        }
    }

    private fun parseLaserBytes(bytes: ByteArray): Double? {
        if (bytes.isEmpty()) return null
        // 1. Try ASCII/UTF-8 text formats like "3.452m" or "03.452"
        val asText = bytes.decodeToString().trim()
        val regexMatch = Regex("(\\d+\\.\\d+)").find(asText)
        if (regexMatch != null) {
            val parsed = regexMatch.groupValues[1].toDoubleOrNull()
            if (parsed != null && parsed in 0.01..250.0) return parsed
        }
        // 2. Try 4-byte IEEE-754 little-endian float (used by Leica DISTO & similar BLE meters)
        if (bytes.size == 4) {
            val f = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).float.toDouble()
            if (!f.isNaN() && f in 0.01..250.0) return f
        }
        // 3. Try 2-byte unsigned millimeter integer
        if (bytes.size == 2) {
            val mm = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
            val m = mm / 1000.0
            if (m in 0.01..250.0) return m
        }
        return null
    }

    fun release() {
        stopScan()
        disconnectBle()
    }
}
