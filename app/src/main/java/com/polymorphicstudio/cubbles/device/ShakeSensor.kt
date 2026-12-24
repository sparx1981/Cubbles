package com.polymorphicstudio.cubbles.device

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import kotlin.math.sqrt

/** Decides, from raw readings, when a shake has started and when it has finished. */
class ShakeDetector {
    /** 0 needs a hard shake, 1 reacts to a gentle one. */
    var sensitivity = 0.5f

    private val gravity = FloatArray(3)
    private var ready = false
    private var energy = 0f
    private var quietMs = 0L
    private var lastMs = 0L

    var shaking = false
        private set
    val push = FloatArray(3)

    enum class Change { NONE, STARTED, STOPPED }

    fun reset() {
        ready = false; shaking = false; energy = 0f; quietMs = 0; push.fill(0f)
    }

    fun read(x: Float, y: Float, z: Float, timeMs: Long): Change {
        val dt = if (ready) (timeMs - lastMs).coerceIn(1, 100) else 20
        lastMs = timeMs
        val v = floatArrayOf(x, y, z)
        if (!ready) { v.copyInto(gravity); ready = true }
        // A slow average is gravity; what is left over is the hand moving the phone.
        val keep = 0.9f
        for (i in 0..2) {
            gravity[i] = gravity[i] * keep + v[i] * (1 - keep)
            push[i] = v[i] - gravity[i]
        }
        val size = sqrt(push[0] * push[0] + push[1] * push[1] + push[2] * push[2])
        val threshold = 15f - 10f * sensitivity
        // Time spent moving hard, so that one bump on a table does not count.
        energy = if (size > threshold) energy + dt else (energy - dt * 0.6f).coerceAtLeast(0f)
        if (!shaking) {
            if (energy > 160) { shaking = true; quietMs = 0; return Change.STARTED }
            return Change.NONE
        }
        quietMs = if (size > threshold * 0.6f) 0 else quietMs + dt
        if (quietMs > 380) { shaking = false; energy = 0f; return Change.STOPPED }
        return Change.NONE
    }
}

class ShakeSensor(context: Context, private val rotation: () -> Int, private val onReading: (ShakeDetector.Change, FloatArray) -> Unit) :
    SensorEventListener {
    private val manager = context.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val detector = ShakeDetector()
    val available = sensor != null

    fun start() {
        detector.reset()
        sensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    fun stop() {
        manager?.unregisterListener(this)
        detector.reset()
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        // Sensor axes belong to the device; turn them to match the way the screen is showing.
        val (sx, sy) = when (rotation()) {
            Surface.ROTATION_90 -> -y to x
            Surface.ROTATION_180 -> -x to -y
            Surface.ROTATION_270 -> y to -x
            else -> x to y
        }
        val change = detector.read(sx, sy, event.values[2], event.timestamp / 1_000_000)
        if (detector.shaking || change != ShakeDetector.Change.NONE) onReading(change, detector.push)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
