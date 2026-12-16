package com.flipanddown.app.sensor

import android.content.Context
import android.hardware.*
import com.flipanddown.app.domain.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*

class FlipDetector(context: Context, level: Int) {
    private val manager = context.getSystemService(SensorManager::class.java)
    private val sensor =
        manager.getDefaultSensor(Sensor.TYPE_GRAVITY, true)
            ?: manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER, true)
            ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val samples = callbackFlow {
        val gate = OrientationGate(level)
        var z: Float? = null
        val listener =
            object : SensorEventListener {
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

                override fun onSensorChanged(event: SensorEvent) {
                    val raw = event.values[2]
                    val a = DetectionConfig.alpha
                    val value =
                        if (event.sensor.type == Sensor.TYPE_GRAVITY) raw
                        else a * (z ?: raw) + (1 - a) * raw
                    z = value
                    trySend(value to gate.sample(value, event.timestamp / 1000000))
                }
            }
        if (
            sensor == null ||
                !manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        )
            close()
        awaitClose { manager.unregisterListener(listener) }
    }
        .conflate()
    val orientation = samples.map { it.second }.distinctUntilChanged()
}
