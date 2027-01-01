package com.example.game.input

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface

/**
 * Optional tilt steering controller using accelerometer with DisplayManager screen rotation remapping.
 * Requires zero runtime permissions and cleanly unregisters on pause.
 */
class TiltSteeringController(
    context: Context,
    private val onTiltDelta: (deltaNx: Float, deltaNy: Float) -> Unit,
) : SensorEventListener {

    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val displayManager = appContext.getSystemService(DisplayManager::class.java)
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var active = false
    private var neutralX = 0f
    private var neutralY = 0f
    private var calibrated = false
    private var sensitivity = 1.45f

    val isAvailable: Boolean get() = accelerometer != null

    fun setSensitivity(value: Float) {
        sensitivity = value.coerceIn(0.7f, 2.2f)
    }

    fun start() {
        if (active || accelerometer == null || sensorManager == null) return
        calibrated = false
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        active = true
    }

    fun stop() {
        if (!active) return
        sensorManager?.unregisterListener(this)
        active = false
        calibrated = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val rawX = event.values[0]
        val rawY = event.values[1]

        // Remap device axes into landscape display coordinates
        val screenRoll: Float
        val screenPitch: Float
        when (rotation) {
            Surface.ROTATION_90 -> {
                screenRoll = rawY
                screenPitch = -rawX
            }
            Surface.ROTATION_270 -> {
                screenRoll = -rawY
                screenPitch = rawX
            }
            Surface.ROTATION_180 -> {
                screenRoll = -rawX
                screenPitch = -rawY
            }
            else -> {
                screenRoll = rawX
                screenPitch = rawY
            }
        }

        if (!calibrated) {
            neutralX = screenRoll
            neutralY = screenPitch
            calibrated = true
            return
        }

        val dx = (screenRoll - neutralX)
        val dy = (screenPitch - neutralY)
        val deadzone = 0.35f
        val adjX = if (kotlin.math.abs(dx) < deadzone) 0f else (dx - kotlin.math.sign(dx) * deadzone)
        val adjY = if (kotlin.math.abs(dy) < deadzone) 0f else (dy - kotlin.math.sign(dy) * deadzone)
        if (adjX != 0f || adjY != 0f) {
            onTiltDelta((adjX * 0.0042f * sensitivity).coerceIn(-0.045f, 0.045f), (adjY * 0.0038f * sensitivity).coerceIn(-0.035f, 0.035f))
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
