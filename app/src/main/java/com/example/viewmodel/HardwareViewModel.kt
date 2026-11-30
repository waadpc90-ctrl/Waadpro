package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.SettingsRepository
import com.example.hardware.BleLaserManager
import com.example.hardware.DiscoveredBleDevice
import com.example.hardware.FeedbackSoundEngine
import com.example.hardware.LaserHardwareState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HardwareViewModel(
    private val settingsRepository: SettingsRepository,
    val bleLaserManager: BleLaserManager,
    val feedbackEngine: FeedbackSoundEngine
) : ViewModel() {

    constructor(context: Context) : this(
        SettingsRepository(context.applicationContext),
        BleLaserManager(context.applicationContext),
        FeedbackSoundEngine(context.applicationContext)
    )

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AppSettings()
    )

    val laserState: StateFlow<LaserHardwareState> = bleLaserManager.state

    fun toggleSunMode() {
        viewModelScope.launch { settingsRepository.toggleSunMode(!settings.value.sunMode) }
    }

    fun toggleAudio() {
        viewModelScope.launch { settingsRepository.toggleAudio(!settings.value.audioEnabled) }
    }

    fun setCurrency(currency: String) {
        viewModelScope.launch { settingsRepository.setCurrency(currency) }
    }

    fun setWastePercent(percent: Int) {
        viewModelScope.launch { settingsRepository.setWastePercent(percent) }
    }

    fun startBleScan() = bleLaserManager.startScan()
    fun stopBleScan() = bleLaserManager.stopScan()
    fun connectBleDevice(device: DiscoveredBleDevice) = bleLaserManager.connectToDevice(device)
    fun disconnectBle() = bleLaserManager.disconnectBle()
    fun setSimulationMode(enabled: Boolean) = bleLaserManager.setSimulationMode(enabled)
    fun setSimulatedReading(meters: Double) = bleLaserManager.setSimulatedReading(meters)

    fun snipeLaserMeasurement(): Double? {
        val value = bleLaserManager.captureMeasurement()
        if (value != null) {
            feedbackEngine.playSnipeBeep(settings.value.audioEnabled)
        }
        return value
    }

    override fun onCleared() {
        super.onCleared()
        bleLaserManager.release()
        feedbackEngine.release()
    }
}
