package com.example.glint.util

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.sqrt

class ShakeDetector(
    private val sensorType: Int,
    private val onShake: () -> Unit
) : SensorEventListener {
    private var lastShakeTimestamp: Long = 0
    private var firstHitTimestamp: Long = 0
    private var hitCount: Int = 0

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        val magnitude = sqrt(x * x + y * y + z * z)
        val triggerValue = when (sensorType) {
            Sensor.TYPE_LINEAR_ACCELERATION -> magnitude
            else -> abs(magnitude - SensorManager.GRAVITY_EARTH)
        }

        val threshold = when (sensorType) {
            Sensor.TYPE_LINEAR_ACCELERATION -> SHAKE_THRESHOLD_LINEAR_MS2
            else -> SHAKE_THRESHOLD_ACCEL_NET_MS2
        }

        if (triggerValue <= threshold) return

        val now = System.currentTimeMillis()
        if (now - lastShakeTimestamp < SHAKE_COOLDOWN_MS) return

        if (firstHitTimestamp == 0L || now - firstHitTimestamp > SHAKE_HIT_WINDOW_MS) {
            firstHitTimestamp = now
            hitCount = 1
            return
        }

        hitCount++
        if (hitCount >= REQUIRED_HITS) {
            lastShakeTimestamp = now
            firstHitTimestamp = 0L
            hitCount = 0
            onShake()
        }
    }

    companion object {
        private const val SHAKE_THRESHOLD_ACCEL_NET_MS2 = 5.5f
        private const val SHAKE_THRESHOLD_LINEAR_MS2 = 2.2f
        private const val REQUIRED_HITS = 2
        private const val SHAKE_HIT_WINDOW_MS = 700L
        private const val SHAKE_COOLDOWN_MS = 1100L
    }
}
