package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

class ShakeDetector(
  context: Context,
  private val onShakeBurst: () -> Unit,
  private val onShakeRollTrigger: () -> Unit,
) : SensorEventListener {

  private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

  private var isRegistered = false
  private var lastEventTimeMs = 0L
  private var shakeStartMs = 0L
  private var lastBurstMs = 0L
  private var shakeCount = 0

  fun start() {
    if (isRegistered || accelerometer == null) return
    sensorManager?.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
    isRegistered = true
  }

  fun stop() {
    if (!isRegistered) return
    sensorManager?.unregisterListener(this)
    isRegistered = false
  }

  override fun onSensorChanged(event: SensorEvent?) {
    if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
    val now = System.currentTimeMillis()
    if (now - lastEventTimeMs < 40L) return
    lastEventTimeMs = now

    val x = event.values[0] / SensorManager.GRAVITY_EARTH
    val y = event.values[1] / SensorManager.GRAVITY_EARTH
    val z = event.values[2] / SensorManager.GRAVITY_EARTH
    val gForce = sqrt(x * x + y * y + z * z)

    if (gForce > 1.75f) {
      if (now - lastBurstMs > 500L) {
        shakeCount = 0
        shakeStartMs = now
      }
      shakeCount++
      lastBurstMs = now
      onShakeBurst()

      if (shakeCount >= 3 && (now - shakeStartMs) >= 180L) {
        shakeCount = 0
        shakeStartMs = 0L
        onShakeRollTrigger()
      }
    } else if (shakeCount > 0 && now - lastBurstMs > 420L) {
      if (shakeCount >= 2) {
        onShakeRollTrigger()
      }
      shakeCount = 0
    }
  }

  override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
