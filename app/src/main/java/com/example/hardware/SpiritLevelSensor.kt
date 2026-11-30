package com.example.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.atan2
import kotlin.math.sqrt

data class LevelReading(
    val pitchDegrees: Float = 0f,
    val rollDegrees: Float = 0f,
    val sensorAvailable: Boolean = true
) {
    val isLevel: Boolean get() = kotlin.math.abs(pitchDegrees) < 0.8f && kotlin.math.abs(rollDegrees) < 0.8f
}

class SpiritLevelSensor(context: Context) {
    private val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun observeLevel(): Flow<LevelReading> = callbackFlow {
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensor == null) {
            trySend(LevelReading(0f, 0f, sensorAvailable = false))
            awaitClose {}
            return@callbackFlow
        }

        var smoothPitch = 0f
        var smoothRoll = 0f
        val alpha = 0.22f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]
                val pitchRad = atan2(ay.toDouble(), sqrt((ax * ax + az * az).toDouble()))
                val rollRad = atan2(-ax.toDouble(), sqrt((ay * ay + az * az).toDouble()))
                val rawPitch = Math.toDegrees(pitchRad).toFloat()
                val rawRoll = Math.toDegrees(rollRad).toFloat()

                smoothPitch += alpha * (rawPitch - smoothPitch)
                smoothRoll += alpha * (rawRoll - smoothRoll)

                trySend(
                    LevelReading(
                        pitchDegrees = smoothPitch,
                        rollDegrees = smoothRoll,
                        sensorAvailable = true
                    )
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose { sensorManager.unregisterListener(listener) }
    }
}
