package iq.aau.babylai.android.BabylAI.debug

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/** Calls [onShake] when the device is shaken, at most once per [cooldownMs]. */
class ShakeDetector(
    private val onShake: () -> Unit,
    private val thresholdG: Float = 2.7f,
    private val cooldownMs: Long = 1_000
) : SensorEventListener {

    private var lastShakeAt = 0L

    fun start(sensorManager: SensorManager) {
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
    }

    fun stop(sensorManager: SensorManager) = sensorManager.unregisterListener(this)

    override fun onSensorChanged(event: SensorEvent) {
        val (x, y, z) = event.values.map { it / SensorManager.GRAVITY_EARTH }
        val gForce = sqrt(x * x + y * y + z * z)
        val now = System.currentTimeMillis()
        if (gForce > thresholdG && now - lastShakeAt > cooldownMs) {
            lastShakeAt = now
            onShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
}
